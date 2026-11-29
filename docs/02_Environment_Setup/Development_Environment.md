# Development Environment

## Requirements

- JDK 17 or newer (the project uses Java records and targets release 17).
- PowerShell on Windows to use `run.ps1`.
- Maven 3.6 or newer to use Maven commands. The PowerShell launcher can run without Maven.
- Swing is included with the JDK; no separate Swing dependency is needed.

## Run with the included script

From the repository root:

```powershell
.\run.ps1
```

The script uses Maven when it is installed. Otherwise it compiles with `javac` and downloads FlatLaf into `target/dependency` if it is not already in the local Maven cache. The launcher starts `com.foodfinda.Main`.

## Run with Maven

```powershell
mvn compile exec:java
```

FlatLaf is declared in `pom.xml` as `com.formdev:flatlaf`. UI code can select a FlatLaf theme before creating Swing windows, for example `com.formdev.flatlaf.FlatLightLaf.setup()` or `com.formdev.flatlaf.FlatDarkLaf.setup()`.

Run commands from the project root. Compiling `Main.java` by itself inside the package directory will not compile its dependent packages.
