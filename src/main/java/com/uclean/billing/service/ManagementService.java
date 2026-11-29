package com.uclean.billing.service;

import com.uclean.billing.db.Database;
import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.util.*;

/** Read and maintenance operations for the local single-user UCLEAN application. */
public class ManagementService {
    public record Customer(long id, String name, String mobile, String address, int invoiceCount) {}
    public record Invoice(long id, String billNo, String customer, String mobile, LocalDate billDate,
                          LocalDate deliveryDate, BigDecimal total, BigDecimal advance,
                          BigDecimal balance, String status) {}
    public record Dashboard(long billsToday, BigDecimal salesToday, BigDecimal receivedToday,
                            BigDecimal outstanding, long pendingOrders, long deliveredOrders) {}

    public List<Customer> customers(String search) throws SQLException {
        String q = search == null ? "" : search.trim();
        String sql = "SELECT c.customer_id,c.name,c.mobile,COALESCE(c.address,''),COUNT(i.invoice_id) " +
                "FROM customers c LEFT JOIN invoices i ON i.customer_id=c.customer_id " +
                "WHERE c.name LIKE ? OR c.mobile LIKE ? GROUP BY c.customer_id ORDER BY c.name COLLATE NOCASE";
        List<Customer> out = new ArrayList<>();
        try (Connection c=Database.getConnection(); PreparedStatement p=c.prepareStatement(sql)) {
            p.setString(1,"%"+q+"%"); p.setString(2,"%"+q+"%");
            try(ResultSet r=p.executeQuery()){while(r.next())out.add(new Customer(r.getLong(1),r.getString(2),r.getString(3),r.getString(4),r.getInt(5)));}
        }
        return out;
    }

    public List<Invoice> invoices(String search, LocalDate from, LocalDate to) throws SQLException {
        String q=search==null?"":search.trim();
        String sql="SELECT i.invoice_id,i.bill_no,c.name,c.mobile,i.bill_date,i.delivery_date,"+
                "(i.subtotal-i.discount_amount),i.advance_paid,i.balance_amount,i.order_status " +
                "FROM invoices i JOIN customers c ON c.customer_id=i.customer_id " +
                "WHERE (i.bill_no LIKE ? OR c.name LIKE ? OR c.mobile LIKE ?) " +
                "AND (? IS NULL OR i.bill_date>=?) AND (? IS NULL OR i.bill_date<=?) " +
                "ORDER BY i.invoice_id DESC";
        List<Invoice> out=new ArrayList<>();
        try(Connection c=Database.getConnection();PreparedStatement p=c.prepareStatement(sql)){
            p.setString(1,"%"+q+"%");p.setString(2,"%"+q+"%");p.setString(3,"%"+q+"%");
            p.setString(4,from==null?null:from.toString());p.setString(5,from==null?null:from.toString());
            p.setString(6,to==null?null:to.toString());p.setString(7,to==null?null:to.toString());
            try(ResultSet r=p.executeQuery()){while(r.next())out.add(new Invoice(r.getLong(1),r.getString(2),r.getString(3),r.getString(4),
                    LocalDate.parse(r.getString(5)),r.getString(6)==null?null:LocalDate.parse(r.getString(6)),
                    r.getBigDecimal(7),r.getBigDecimal(8),r.getBigDecimal(9),r.getString(10)));}
        } return out;
    }

    public void updateStatus(long invoiceId, String status) throws SQLException {
        Set<String> allowed=Set.of("Order Received","Processing","Washing Completed","Ironing Completed","Ready for Delivery","Delivered","Cancelled");
        if(!allowed.contains(status))throw new IllegalArgumentException("Invalid order status.");
        try(Connection c=Database.getConnection()){
            c.setAutoCommit(false);
            try(PreparedStatement p=c.prepareStatement("UPDATE invoices SET order_status=? WHERE invoice_id=?")){
                p.setString(1,status);p.setLong(2,invoiceId);if(p.executeUpdate()!=1)throw new SQLException("Invoice not found.");
            }
            try(PreparedStatement p=c.prepareStatement("INSERT INTO order_status_history(invoice_id,status,changed_at) VALUES(?,?,CURRENT_TIMESTAMP)")){
                p.setLong(1,invoiceId);p.setString(2,status);p.executeUpdate();
            }
            c.commit();
        }
    }



    public void recordPayment(long invoiceId, BigDecimal amount, String mode, String transactionId) throws SQLException {
        if (amount == null || amount.signum() <= 0) throw new IllegalArgumentException("Payment must be greater than zero.");
        try (Connection c=Database.getConnection()) { c.setAutoCommit(false); try {
            BigDecimal balance;
            try(PreparedStatement q=c.prepareStatement("SELECT balance_amount FROM invoices WHERE invoice_id=?")){q.setLong(1,invoiceId);try(ResultSet r=q.executeQuery()){if(!r.next())throw new SQLException("Invoice not found.");balance=r.getBigDecimal(1);}}
            if(amount.compareTo(balance)>0)throw new IllegalArgumentException("Payment cannot exceed outstanding balance.");
            try(PreparedStatement p=c.prepareStatement("INSERT INTO payments(invoice_id,amount,payment_mode,transaction_id) VALUES(?,?,?,?)")){p.setLong(1,invoiceId);p.setBigDecimal(2,amount);p.setString(3,mode);p.setString(4,transactionId);p.executeUpdate();}
            try(PreparedStatement p=c.prepareStatement("UPDATE invoices SET advance_paid=advance_paid+?,balance_amount=balance_amount-? WHERE invoice_id=?")){p.setBigDecimal(1,amount);p.setBigDecimal(2,amount);p.setLong(3,invoiceId);p.executeUpdate();}
            try(PreparedStatement p=c.prepareStatement("INSERT INTO invoice_audit_log(invoice_id,action,reason) VALUES(?,'PAYMENT_RECORDED',?)")){p.setLong(1,invoiceId);p.setString(2,"Amount: "+amount+", mode: "+mode);p.executeUpdate();}
            c.commit();
        } catch(Exception e){c.rollback();if(e instanceof SQLException se)throw se;if(e instanceof RuntimeException re)throw re;throw new SQLException(e);} }
    }
    public void cancelInvoice(long invoiceId,String reason)throws SQLException {
        if(reason==null||reason.isBlank())throw new IllegalArgumentException("Cancellation reason is required.");
        try(Connection c=Database.getConnection()) {c.setAutoCommit(false);try(PreparedStatement p=c.prepareStatement("UPDATE invoices SET order_status='Cancelled' WHERE invoice_id=?")){p.setLong(1,invoiceId);if(p.executeUpdate()!=1)throw new SQLException("Invoice not found.");}
        try(PreparedStatement p=c.prepareStatement("INSERT INTO invoice_audit_log(invoice_id,action,reason) VALUES(?,'CANCELLED',?)")){p.setLong(1,invoiceId);p.setString(2,reason);p.executeUpdate();}c.commit();}
    }

    public record ServiceRate(long id, String category, String description, String unit, BigDecimal rate, boolean active) {}
    public List<ServiceRate> serviceRates() throws SQLException {
        List<ServiceRate> out=new ArrayList<>();
        try(Connection c=Database.getConnection();Statement s=c.createStatement();ResultSet r=s.executeQuery("SELECT rate_id,category,description,unit,rate,active FROM service_rates ORDER BY category,description")){
            while(r.next())out.add(new ServiceRate(r.getLong(1),r.getString(2),r.getString(3),r.getString(4),r.getBigDecimal(5),r.getInt(6)==1));
        } return out;
    }
    public void saveServiceRate(String category,String description,String unit,BigDecimal rate,boolean active) throws SQLException {
        if(category==null||category.isBlank()||description==null||description.isBlank()||unit==null||unit.isBlank())throw new IllegalArgumentException("Category, description and unit are required.");
        if(rate==null||rate.signum()<0)throw new IllegalArgumentException("Rate cannot be negative.");
        try(Connection c=Database.getConnection();PreparedStatement p=c.prepareStatement("INSERT INTO service_rates(category,description,unit,rate,active) VALUES(?,?,?,?,?) ON CONFLICT(category,description,unit) DO UPDATE SET rate=excluded.rate,active=excluded.active")){
            p.setString(1,category.trim());p.setString(2,description.trim());p.setString(3,unit.trim());p.setBigDecimal(4,rate);p.setInt(5,active?1:0);p.executeUpdate();
        }
    }

    public Dashboard dashboard() throws SQLException {
        String today=LocalDate.now().toString();
        try(Connection c=Database.getConnection();Statement s=c.createStatement()){
            long bills=scalarLong(s,"SELECT COUNT(*) FROM invoices WHERE bill_date='"+today+"'");
            BigDecimal sales=scalarMoney(s,"SELECT COALESCE(SUM(subtotal-discount_amount),0) FROM invoices WHERE bill_date='"+today+"'");
            BigDecimal received=scalarMoney(s,"SELECT COALESCE(SUM(advance_paid),0) FROM invoices WHERE bill_date='"+today+"'");
            BigDecimal outstanding=scalarMoney(s,"SELECT COALESCE(SUM(balance_amount),0) FROM invoices WHERE order_status<>'Cancelled'");
            long pending=scalarLong(s,"SELECT COUNT(*) FROM invoices WHERE order_status NOT IN ('Delivered','Cancelled')");
            long delivered=scalarLong(s,"SELECT COUNT(*) FROM invoices WHERE order_status='Delivered'");
            return new Dashboard(bills,sales,received,outstanding,pending,delivered);
        }
    }
    private long scalarLong(Statement s,String sql)throws SQLException{try(ResultSet r=s.executeQuery(sql)){return r.next()?r.getLong(1):0;}}
    private BigDecimal scalarMoney(Statement s,String sql)throws SQLException{try(ResultSet r=s.executeQuery(sql)){return r.next()?r.getBigDecimal(1):BigDecimal.ZERO;}}
}
