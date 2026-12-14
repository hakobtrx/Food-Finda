# Development Environment

## Requirements

- JDK 21 or newer (the project targets release 21).
- PowerShell on Windows to use `run.ps1`.
- Maven 3.6 or newer to use Maven commands. The PowerShell launcher can run without Maven when its dependencies are available locally.
- Swing is included with the JDK; no separate Swing dependency is needed.

## Run with the included script

From the repository root:

```powershell
.\run.ps1
```

The script prefers Maven when it is installed and otherwise uses its `javac` fallback. The launcher starts the Swing dashboard through `com.foodfinda.Main`. Dependencies must be available from Maven or the local dependency cache.

## Run with Maven

```powershell
mvn compile exec:java
```

FlatLaf is declared in `pom.xml`. The current dashboard configures the FlatLaf light theme before creating Swing windows.

Run commands from the project root. Compiling `Main.java` by itself inside the package directory will not compile its dependent packages.
