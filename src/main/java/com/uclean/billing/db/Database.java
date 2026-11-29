package com.uclean.billing.db;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.*;

public final class Database {
    private static final Path DIR = Path.of(System.getProperty("user.home"), "UCleanData", "database");
    private static final String URL = "jdbc:sqlite:" + DIR.resolve("uclean.db");
    private Database() {}

    public static void initialize() {
        try {
            Files.createDirectories(DIR);
            try (Connection c = getConnection(); Statement s = c.createStatement()) {
                s.executeUpdate("CREATE TABLE IF NOT EXISTS customers (customer_id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, mobile TEXT NOT NULL UNIQUE, address TEXT, created_at TEXT DEFAULT CURRENT_TIMESTAMP)");
                s.executeUpdate("CREATE TABLE IF NOT EXISTS invoices (invoice_id INTEGER PRIMARY KEY AUTOINCREMENT, bill_no TEXT NOT NULL UNIQUE, customer_id INTEGER NOT NULL, bill_date TEXT NOT NULL, delivery_date TEXT, subtotal NUMERIC NOT NULL, discount_percent NUMERIC NOT NULL DEFAULT 0, discount_amount NUMERIC NOT NULL DEFAULT 0, advance_paid NUMERIC NOT NULL DEFAULT 0, balance_amount NUMERIC NOT NULL, payment_mode TEXT, transaction_id TEXT, special_instructions TEXT, order_status TEXT NOT NULL DEFAULT 'Order Received', created_at TEXT DEFAULT CURRENT_TIMESTAMP, FOREIGN KEY(customer_id) REFERENCES customers(customer_id))");
                s.executeUpdate("CREATE TABLE IF NOT EXISTS invoice_items (item_id INTEGER PRIMARY KEY AUTOINCREMENT, invoice_id INTEGER NOT NULL, service_category TEXT NOT NULL, item_description TEXT NOT NULL, quantity NUMERIC NOT NULL, unit TEXT NOT NULL, rate NUMERIC NOT NULL, amount NUMERIC NOT NULL, FOREIGN KEY(invoice_id) REFERENCES invoices(invoice_id) ON DELETE CASCADE)");
                s.executeUpdate("CREATE TABLE IF NOT EXISTS business_settings (setting_key TEXT PRIMARY KEY, setting_value TEXT)");
                s.executeUpdate("CREATE TABLE IF NOT EXISTS order_status_history (history_id INTEGER PRIMARY KEY AUTOINCREMENT, invoice_id INTEGER NOT NULL, status TEXT NOT NULL, changed_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP, FOREIGN KEY(invoice_id) REFERENCES invoices(invoice_id) ON DELETE CASCADE)");
                s.executeUpdate("CREATE TABLE IF NOT EXISTS service_rates (rate_id INTEGER PRIMARY KEY AUTOINCREMENT, category TEXT NOT NULL, description TEXT NOT NULL, unit TEXT NOT NULL, rate NUMERIC NOT NULL CHECK(rate>=0), active INTEGER NOT NULL DEFAULT 1, UNIQUE(category,description,unit))");
                s.executeUpdate("CREATE TABLE IF NOT EXISTS payments (payment_id INTEGER PRIMARY KEY AUTOINCREMENT, invoice_id INTEGER NOT NULL, amount NUMERIC NOT NULL CHECK(amount>0), payment_mode TEXT NOT NULL, transaction_id TEXT, paid_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP, FOREIGN KEY(invoice_id) REFERENCES invoices(invoice_id))");
                s.executeUpdate("CREATE TABLE IF NOT EXISTS invoice_audit_log (audit_id INTEGER PRIMARY KEY AUTOINCREMENT, invoice_id INTEGER NOT NULL, action TEXT NOT NULL, reason TEXT, changed_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP, FOREIGN KEY(invoice_id) REFERENCES invoices(invoice_id))");
                s.executeUpdate("CREATE INDEX IF NOT EXISTS idx_invoice_status ON invoices(order_status)");
                seedRates(c);
                s.executeUpdate("CREATE INDEX IF NOT EXISTS idx_invoices_bill_date ON invoices(bill_date)");
                s.executeUpdate("CREATE INDEX IF NOT EXISTS idx_invoices_customer ON invoices(customer_id)");
            }
        } catch (Exception e) { throw new RuntimeException("Database initialization failed: " + e.getMessage(), e); }
    }
    private static void seedRates(Connection c) throws SQLException {
        String[][] defaults = {{"Laundry by KG","Wash & Fold","KG","115"},{"Laundry by KG","Wash & Iron","KG","145"},{"Laundry by KG","Premium Laundry","KG","211"},{"Add-on Service","Moth Proofing","KG","30"},{"Add-on Service","Antiseptic","KG","20"},{"Add-on Service","Stain Removal","Stain","30"},{"Add-on Service","Starch","Piece","25"},{"Add-on Service","Softener","KG","30"},{"Add-on Service","Extra Soiled","KG","20"},{"Add-on Service","Hanger Packing","Piece","25"},{"Add-on Service","Shirt Packing","Piece","25"},{"Add-on Service","Polish","Item","50"},{"Add-on Service","Half Fold Packing","Piece","20"},{"Add-on Service","Button Stitching","Piece","50"},{"Add-on Service","Express Service (8 hrs)","Multiplier","1.5"},{"Add-on Service","Moth Proofing","KG","30"},{"Add-on Service","Alteration Small","Piece","200"},{"Add-on Service","Alteration Medium","Piece","450"},{"Dry Cleaning","Dry Cleaning","Piece","0"},{"Steam Ironing","Steam Ironing","Piece","0"},{"Curtain Cleaning","Curtain Cleaning","Item","0"},{"Carpet Cleaning","Carpet Cleaning","Item","0"},{"Bag Cleaning","Bag Cleaning","Item","0"},{"Shoe Cleaning - Sports Shoes","Sports Shoes","Pair","0"},{"Shoe Cleaning - Leather Shoes","Leather Shoes","Pair","0"},{"Shoe Cleaning - Sneakers","Sneakers","Pair","0"},{"Shoe Cleaning - Others","Others","Pair","0"}};
        try (PreparedStatement p=c.prepareStatement("INSERT OR IGNORE INTO service_rates(category,description,unit,rate) VALUES(?,?,?,?)")) {
            for(String[] row:defaults){p.setString(1,row[0]);p.setString(2,row[1]);p.setString(3,row[2]);p.setBigDecimal(4,new java.math.BigDecimal(row[3]));p.addBatch();} p.executeBatch();
        }
    }
    public static Connection getConnection() throws SQLException {
        Connection c = DriverManager.getConnection(URL);
        try (Statement s = c.createStatement()) { s.execute("PRAGMA foreign_keys=ON"); s.execute("PRAGMA busy_timeout=5000"); }
        return c;
    }
    public static Path getDatabasePath() { return DIR.resolve("uclean.db"); }
}