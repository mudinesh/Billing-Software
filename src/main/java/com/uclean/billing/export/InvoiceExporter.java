
package com.uclean.billing.export;

import com.uclean.billing.db.Database;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.common.PDRectangle;

import java.io.*;
import java.nio.file.*;
import java.sql.*;
import java.time.*;
import java.time.format.DateTimeFormatter;

/** Creates a printable A4 UCLEAN invoice using the saved historical item rates. */
public final class InvoiceExporter {

    private InvoiceExporter() {}

    public static Path create(long invoiceId) throws Exception {

        Path dir = Path.of(
                System.getProperty("user.home"),
                "UCleanData",
                "invoices",
                String.valueOf(LocalDate.now().getYear()),
                LocalDate.now().format(DateTimeFormatter.ofPattern("MM"))
        );

        Files.createDirectories(dir);

        String bill = "";

        try (Connection c = Database.getConnection();
             PreparedStatement p = c.prepareStatement(
                     "SELECT bill_no FROM invoices WHERE invoice_id=?")) {

            p.setLong(1, invoiceId);

            try (ResultSet r = p.executeQuery()) {
                if (!r.next()) {
                    throw new SQLException("Invoice not found");
                }
                bill = r.getString(1);
            }
        }

        Path out = dir.resolve("UCLEAN_" + bill + ".pdf");

        try (PDDocument doc = new PDDocument()) {

            PDPage page = new PDPage(PDRectangle.A4);
            doc.addPage(page);

            try (PDPageContentStream s =
                         new PDPageContentStream(doc, page)) {

                float y = 790;

                text(s, 48, y, 22, "UCLEAN");
                text(s, 48, y - 18, 9,
                        "VIKSHARA VENTURES · LAUNDRY & DRY CLEANING EXPERTS");
                text(s, 48, y - 31, 8,
                        "Virugambakkam, West KK Nagar, Chennai - 600092 | Ph: 89390 02026");

                line(s, 48, y - 40, 547, y - 40);
                y -= 66;

                String sql =
                        "SELECT i.bill_no,i.bill_date,i.delivery_date," +
                        "i.subtotal,i.discount_amount,i.advance_paid," +
                        "i.balance_amount,i.payment_mode,i.transaction_id," +
                        "i.special_instructions,c.name,c.mobile,c.address " +
                        "FROM invoices i " +
                        "JOIN customers c ON c.customer_id=i.customer_id " +
                        "WHERE i.invoice_id=?";

                try (Connection c = Database.getConnection();
                     PreparedStatement p = c.prepareStatement(sql)) {

                    p.setLong(1, invoiceId);

                    try (ResultSet r = p.executeQuery()) {

                        if (r.next()) {

                            text(s, 48, y, 11, "Bill No: " + r.getString(1));
                            text(s, 330, y, 10, "Bill Date: " + r.getString(2));

                            y -= 20;

                            text(s, 48, y, 10,
                                    "Customer: " + safe(r.getString(11)));
                            text(s, 330, y, 10,
                                    "Delivery: " + safe(r.getString(3)));

                            y -= 17;

                            text(s, 48, y, 10,
                                    "Mobile: " + safe(r.getString(12)));
                            text(s, 48, y - 15, 9,
                                    "Address: " + safe(r.getString(13)));

                            y -= 45;

                            text(s, 48, y, 9, "SERVICE / ITEM");
                            text(s, 310, y, 9, "QTY");
                            text(s, 375, y, 9, "RATE");
                            text(s, 470, y, 9, "AMOUNT");

                            line(s, 48, y - 7, 547, y - 7);
                            y -= 23;

                            String itemSql =
                                    "SELECT item_description,quantity,unit,rate,amount " +
                                    "FROM invoice_items WHERE invoice_id=?";

                            try (Connection itemConnection = Database.getConnection();
                                 PreparedStatement ip =
                                         itemConnection.prepareStatement(itemSql)) {

                                ip.setLong(1, invoiceId);

                                try (ResultSet ir = ip.executeQuery()) {

                                    while (ir.next() && y > 210) {

                                        text(s, 48, y, 9,
                                                safe(ir.getString(1)));

                                        text(s, 310, y, 9,
                                                ir.getBigDecimal(2)
                                                        .stripTrailingZeros()
                                                        .toPlainString()
                                                        + " " + ir.getString(3));

                                        text(s, 375, y, 9,
                                                "Rs. " + ir.getBigDecimal(4).toPlainString());

                                        text(s, 470, y, 9,
                                                "Rs. " + ir.getBigDecimal(5).toPlainString());

                                        y -= 18;
                                    }
                                }
                            }

                            line(s, 350, y - 5, 547, y - 5);
                            y -= 24;

                            text(s, 370, y, 10,
                                    "Subtotal: Rs. " + r.getBigDecimal(4));
                            y -= 17;

                            text(s, 370, y, 10,
                                    "Discount: Rs. " + r.getBigDecimal(5));
                            y -= 17;

                            text(s, 370, y, 10,
                                    "Advance: Rs. " + r.getBigDecimal(6));
                            y -= 20;

                            text(s, 370, y, 13,
                                    "BALANCE: Rs. " + r.getBigDecimal(7));
                            y -= 35;

                            text(s, 48, y, 9,
                                    "Payment: " + safe(r.getString(8))
                                    + "   Transaction: " + safe(r.getString(9)));

                            y -= 25;

                            text(s, 48, y, 9,
                                    "Instructions: " + safe(r.getString(10)));

                            y -= 45;

                            text(s, 48, y, 8,
                                    "TERMS: Verify garment count at receipt/delivery. Laundry by KG: 48-72 hrs; Dry Cleaning: 3-5 days; Shoe Cleaning: 3 days.");

                            y -= 13;

                            text(s, 48, y, 8,
                                    "Express service (8 hrs) charged at 1.5x for Wash & Fold / Wash & Iron. Uncollected items may incur storage fees.");

                            y -= 13;

                            text(s, 48, y, 8,
                                    "Thank you for choosing UCLEAN. We Care For Your Clothes.");

                            text(s, 48, 75, 8,
                                    "Customer Signature: ____________________");

                            text(s, 350, 75, 8,
                                    "Received By: ____________________");
                        }
                    }
                }
            }

            // FIX: PDFBox 2.0.31 accepts File, not java.nio.file.Path.
            doc.save(out.toFile());
        }

        return out;
    }

    private static String safe(String s) {
        return s == null ? "" : s.replace('\n', ' ');
    }

    private static void text(
            PDPageContentStream s,
            float x,
            float y,
            int size,
            String t
    ) throws IOException {

        s.beginText();
        s.setFont(PDType1Font.HELVETICA, size);
        s.newLineAtOffset(x, y);
        s.showText(t.length() > 85 ? t.substring(0, 85) : t);
        s.endText();
    }

    private static void line(
            PDPageContentStream s,
            float x,
            float y,
            float x2,
            float y2
    ) throws IOException {

        s.moveTo(x, y);
        s.lineTo(x2, y2);
        s.stroke();
    }
}
