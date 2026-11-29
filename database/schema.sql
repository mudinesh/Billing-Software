PRAGMA foreign_keys = ON;
CREATE TABLE IF NOT EXISTS customers (
 customer_id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL,
 mobile TEXT NOT NULL UNIQUE, address TEXT, created_at TEXT DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE IF NOT EXISTS invoices (
 invoice_id INTEGER PRIMARY KEY AUTOINCREMENT, bill_no TEXT NOT NULL UNIQUE,
 customer_id INTEGER NOT NULL, bill_date TEXT NOT NULL, delivery_date TEXT,
 subtotal NUMERIC NOT NULL, discount_percent NUMERIC NOT NULL DEFAULT 0,
 discount_amount NUMERIC NOT NULL DEFAULT 0, advance_paid NUMERIC NOT NULL DEFAULT 0,
 balance_amount NUMERIC NOT NULL, payment_mode TEXT, transaction_id TEXT,
 special_instructions TEXT, order_status TEXT NOT NULL DEFAULT 'Order Received',
 created_at TEXT DEFAULT CURRENT_TIMESTAMP,
 FOREIGN KEY(customer_id) REFERENCES customers(customer_id)
);
CREATE TABLE IF NOT EXISTS invoice_items (
 item_id INTEGER PRIMARY KEY AUTOINCREMENT, invoice_id INTEGER NOT NULL,
 service_category TEXT NOT NULL, item_description TEXT NOT NULL,
 quantity NUMERIC NOT NULL, unit TEXT NOT NULL, rate NUMERIC NOT NULL,
 amount NUMERIC NOT NULL, FOREIGN KEY(invoice_id) REFERENCES invoices(invoice_id) ON DELETE CASCADE
);
CREATE TABLE IF NOT EXISTS business_settings (setting_key TEXT PRIMARY KEY, setting_value TEXT);
CREATE INDEX IF NOT EXISTS idx_invoices_bill_date ON invoices(bill_date);
CREATE INDEX IF NOT EXISTS idx_invoices_customer ON invoices(customer_id);
