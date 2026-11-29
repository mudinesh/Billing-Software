# UCLEAN full feature build notes

This update expands the Phase 3 starter into a multi-screen local desktop application. Added dashboard, customer list/search, bill history/date filtering, order status updates, payment recording, cancellation audit, business settings, service-rate maintenance, PDF invoice export, Excel reporting, WhatsApp chat handoff, and database backup/restore.

Validation performed in this environment: core database, billing, management, backup and settings Java classes compile with JDK 21. A full Maven/JavaFX/PDFBox/POI build was not possible because Maven and dependency downloads are unavailable in this environment. The GitHub Actions Windows packaging workflow has not yet been executed. Treat the delivered ZIP as a build candidate requiring a full CI build and Windows acceptance test, not as a verified production release.
