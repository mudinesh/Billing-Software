package com.uclean.billing.service;

import com.uclean.billing.db.Database;
import com.uclean.billing.model.BillLine;
import java.math.*;
import java.sql.*;
import java.time.LocalDate;
import java.util.List;

public class BillingService {
    public record SaveResult(String billNo, long invoiceId) {}

    public SaveResult saveInvoice(String name, String mobile, String address, LocalDate billDate,
            LocalDate deliveryDate, List<BillLine> lines, BigDecimal discountPercent,
            BigDecimal advance, String paymentMode, String transactionId, String instructions) throws SQLException {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Customer name is required.");
        if (mobile == null || !mobile.matches("[0-9]{10,15}")) throw new IllegalArgumentException("Enter a valid mobile number (10–15 digits).");
        if (lines == null || lines.isEmpty()) throw new IllegalArgumentException("Add at least one service item.");
        if (discountPercent.signum() < 0 || discountPercent.compareTo(new BigDecimal("100")) > 0) throw new IllegalArgumentException("Discount must be between 0 and 100%.");
        if (advance.signum() < 0) throw new IllegalArgumentException("Advance cannot be negative.");

        BigDecimal subtotal = lines.stream().map(BillLine::amount).reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, RoundingMode.HALF_UP);
        BigDecimal discount = subtotal.multiply(discountPercent).divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
        BigDecimal balance = subtotal.subtract(discount).subtract(advance).setScale(2, RoundingMode.HALF_UP);
        if (balance.signum() < 0) throw new IllegalArgumentException("Advance cannot exceed the discounted bill total.");

        try (Connection c = Database.getConnection()) {
            c.setAutoCommit(false);
            try {
                long customerId;
                try (PreparedStatement p = c.prepareStatement("INSERT INTO customers(name,mobile,address) VALUES(?,?,?) ON CONFLICT(mobile) DO UPDATE SET name=excluded.name,address=excluded.address")) {
                    p.setString(1, name.trim()); p.setString(2, mobile.trim()); p.setString(3, address == null ? "" : address.trim()); p.executeUpdate();
                }
                try (PreparedStatement p = c.prepareStatement("SELECT customer_id FROM customers WHERE mobile=?")) {
                    p.setString(1, mobile.trim()); try (ResultSet r = p.executeQuery()) { if (!r.next()) throw new SQLException("Customer lookup failed."); customerId = r.getLong(1); }
                }
                int next = 1;
                try (Statement s = c.createStatement(); ResultSet r = s.executeQuery("SELECT MAX(CAST(bill_no AS INTEGER)) FROM invoices")) { if (r.next()) next = r.getInt(1) + 1; }
                String billNo = String.format("%06d", next);
                long invoiceId;
                try (PreparedStatement p = c.prepareStatement("INSERT INTO invoices(bill_no,customer_id,bill_date,delivery_date,subtotal,discount_percent,discount_amount,advance_paid,balance_amount,payment_mode,transaction_id,special_instructions) VALUES(?,?,?,?,?,?,?,?,?,?,?,?)", Statement.RETURN_GENERATED_KEYS)) {
                    p.setString(1,billNo); p.setLong(2,customerId); p.setString(3,billDate.toString());
                    p.setString(4,deliveryDate == null ? null : deliveryDate.toString()); p.setBigDecimal(5,subtotal);
                    p.setBigDecimal(6,discountPercent); p.setBigDecimal(7,discount); p.setBigDecimal(8,advance);
                    p.setBigDecimal(9,balance); p.setString(10,paymentMode); p.setString(11,transactionId); p.setString(12,instructions);
                    p.executeUpdate(); try (ResultSet r = p.getGeneratedKeys()) { if (!r.next()) throw new SQLException("Invoice ID not returned."); invoiceId = r.getLong(1); }
                }
                try (PreparedStatement p = c.prepareStatement("INSERT INTO invoice_items(invoice_id,service_category,item_description,quantity,unit,rate,amount) VALUES(?,?,?,?,?,?,?)")) {
                    for (BillLine line : lines) {
                        p.setLong(1,invoiceId); p.setString(2,line.category()); p.setString(3,line.description());
                        p.setBigDecimal(4,line.quantity()); p.setString(5,line.unit()); p.setBigDecimal(6,line.rate()); p.setBigDecimal(7,line.amount()); p.addBatch();
                    }
                    p.executeBatch();
                }
                c.commit(); return new SaveResult(billNo, invoiceId);
            } catch (Exception e) {
                c.rollback();
                if (e instanceof SQLException se) throw se;
                if (e instanceof RuntimeException re) throw re;
                throw new SQLException(e);
            } finally { c.setAutoCommit(true); }
        }
    }
}