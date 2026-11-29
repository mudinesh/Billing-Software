# UCLEAN Phase 3 – implementation notes

Added `ManagementService` with customer search, invoice history filtering, order status updates, dashboard aggregates and configurable service-rate CRUD. Extended SQLite initialization with `service_rates`, `order_status_history`, `invoice_audit_log`, and an order-status index. Default service/add-on rates are inserted with `INSERT OR IGNORE`, preserving any rate that an operator later changes.

Validation performed: compiled the database, billing, model and management service Java classes with JDK 21. A full JavaFX/Maven package build was not run because Maven is not installed in this environment. This is not yet a production-ready application or Windows installer.
