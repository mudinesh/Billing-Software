# Build the Windows EXE installer

This project is a JavaFX desktop application. A real Windows `.exe` installer must be packaged on Windows because `jpackage` creates native installers for the operating system on which it runs.

## Easiest route: GitHub Actions (preconfigured)

1. Create a private GitHub repository.
2. Upload the contents of this project ZIP to the repository (the `.github/workflows/build-windows-exe.yml` file must be included).
3. Open the repository's **Actions** tab.
4. Select **Build UCLEAN Windows Installer**.
5. Click **Run workflow**.
6. When the run completes, open it and download the `UCLEAN-Windows-Installer` artifact.
7. Extract the downloaded artifact and run `UCLEAN-Billing-1.0.0.exe` on Windows.

The workflow installs Java 21 and WiX, builds the application, and packages a Windows installer. It does not require Java or Maven to be installed on the target PC.

## Local Windows build alternative

On a Windows build machine with JDK 21, Maven 3.9+, and WiX Toolset installed:

```powershell
mvn -B clean package dependency:copy-dependencies "-DincludeScope=runtime" "-DoutputDirectory=target/app-input"
Copy-Item "target/uclean-billing-1.0.0.jar" "target/app-input/"
New-Item -ItemType Directory -Force -Path dist | Out-Null
jpackage --type exe --name "UCLEAN-Billing" --app-version "1.0.0" --vendor "Vikshara Ventures" --description "UCLEAN Laundry Billing Application" --input "target/app-input" --main-jar "uclean-billing-1.0.0.jar" --main-class "com.uclean.billing.Main" --dest "dist" --win-menu --win-shortcut --win-dir-chooser
```

## Important

- The generated installer bundles a Java runtime so the target PC does not need a separate Java installation.
- The local database is stored under `%USERPROFILE%\UCleanData\database\uclean.db`.
- Back up `%USERPROFILE%\UCleanData` before reinstalling Windows or moving to another PC.
- This is currently the Phase 1/2 billing starter. PDF invoice generation, WhatsApp sharing, Excel exports, reports and the remaining management screens are not yet implemented.
- The workflow is supplied but has not been executed in this environment. Downloading an artifact is possible only after the workflow completes successfully in GitHub Actions.
