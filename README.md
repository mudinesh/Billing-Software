# UCLEAN Laundry Billing & Management

Windows desktop application source for UCLEAN / Vikshara Ventures. Java 21, JavaFX, SQLite, PDFBox and Apache POI.

## Implemented in this source build

- Offline, single-user desktop application with local SQLite database.
- Dashboard metrics: today's bills/sales/receipts, total outstanding, pending and delivered orders.
- Customer directory with name/mobile search and invoice counts.
- Bill creation with customer, mobile, address, bill/delivery dates, multiple service lines, quantity/unit/rate, discount, advance, payment mode, transaction ID and special instructions.
- Default price catalogue for the known laundry and add-on services. Rates can be edited in Settings; rates are stored on each invoice item so historic bills retain their original amounts.
- Bill history search by bill number/customer/mobile and date range.
- Order status workflow: Order Received, Processing, Washing Completed, Ironing Completed, Ready for Delivery, Delivered, Cancelled.
- Record additional payments, cancellation reason audit, and invoice status history.
- PDF invoice generation and opening from bill save/history.
- Excel export with Sales Details, Outstanding and Summary sheets.
- Manual WhatsApp handoff: opens a prefilled WhatsApp chat; the user must attach the PDF and press Send. No automatic message or delivery confirmation is claimed.
- Business profile and terms settings; local database backup and restore.
- GitHub Actions workflow to create a Windows EXE installer on a Windows runner.

## Build and run on a development machine

Requirements: JDK 21 and Maven 3.9+.

```powershell
mvn clean javafx:run
```

Package a normal Maven build:

```powershell
mvn clean package
```

## Build the Windows installer

Push this project to a GitHub repository. Open **Actions → Build UCLEAN Windows Installer → Run workflow**. The workflow uses a Windows runner, packages a bundled Java runtime with `jpackage`, and uploads `UCLEAN-Windows-Installer` as a workflow artifact. Download the `.exe` from the completed run's Artifacts section.

The installer workflow has been authored but has not been run in this environment. The generated EXE must be installed and smoke-tested on a clean Windows machine before business use.

## Data locations

All application data is outside the installation directory so an app update/uninstall does not intentionally remove business records:

- Database: `%USERPROFILE%\\UCleanData\\database\\uclean.db`
- Invoices: `%USERPROFILE%\\UCleanData\\invoices\\<year>\\<month>`
- Excel exports: `%USERPROFILE%\\UCleanData\\exports`
- Backups: `%USERPROFILE%\\UCleanData\\backups`

Back up this folder regularly and copy backups to a separate safe location. Restore replaces the active SQLite database; close the app before manually copying database files.

## Important operational notes

- The initial catalogue seeds known prices: Wash & Fold ₹115/kg, Wash & Iron ₹145/kg, Premium Laundry ₹211/kg; the supplied add-ons are preloaded. Rates for dry cleaning, steam ironing, curtain/carpet/bag/shoe cleaning are initialized at ₹0 because no fixed prices were supplied; configure those in Settings before billing.
- Express Service is listed as a 1.5 multiplier reference. The operator must calculate and enter the final rate for each applicable service line; it is not automatically multiplied by the app.
- Invoice PDFs are generated from saved line-item rates. The PDF is a branded printable invoice, not a pixel-perfect reproduction of the photographed paper form. Confirm wording, rates, business details and tax requirements before issuing real customer invoices.
- This is a single-user local application; it does not provide cloud sync, multi-user access, GST filing, payment gateway integration or automated WhatsApp delivery.
- The current runtime cannot produce or verify a Windows EXE because it has no Maven installation, no dependency download access and is not a Windows host. Use the provided Windows Actions workflow for packaging and then test the artifact.
