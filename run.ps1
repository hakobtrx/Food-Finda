$ErrorActionPreference = 'Stop'

$projectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
$sourceRoot = Join-Path $projectRoot 'src/main/java'
$outputDirectory = Join-Path $projectRoot 'target/classes'
$dependencyDirectory = Join-Path $projectRoot 'target/dependency'
$flatLafVersion = '3.8'
$flatLafJar = Join-Path $dependencyDirectory "flatlaf-$flatLafVersion.jar"

if (Get-Command mvn -ErrorAction SilentlyContinue) {
    Push-Location $projectRoot
    try {
        & mvn compile exec:java
        exit $LASTEXITCODE
    }
    finally {
        Pop-Location
    }
}

New-Item -ItemType Directory -Force -Path $outputDirectory, $dependencyDirectory | Out-Null

# Reuse the jar Maven may already have downloaded; otherwise download it from Maven Central.
$mavenCachedJar = Join-Path $env:USERPROFILE ".m2/repository/com/formdev/flatlaf/$flatLafVersion/flatlaf-$flatLafVersion.jar"
if (-not (Test-Path $flatLafJar) -and (Test-Path $mavenCachedJar)) {
    Copy-Item -LiteralPath $mavenCachedJar -Destination $flatLafJar
}
if (-not (Test-Path $flatLafJar)) {
    $flatLafUrl = "https://repo.maven.apache.org/maven2/com/formdev/flatlaf/$flatLafVersion/flatlaf-$flatLafVersion.jar"
    Write-Host "Downloading FlatLaf $flatLafVersion..."
    Invoke-WebRequest -Uri $flatLafUrl -OutFile $flatLafJar
}

$sources = Get-ChildItem -Path $sourceRoot -Recurse -Filter '*.java' | ForEach-Object { $_.FullName }
if ($sources.Count -eq 0) {
    throw "No Java source files found under $sourceRoot"
}

& javac -cp $flatLafJar -d $outputDirectory @sources
if ($LASTEXITCODE -ne 0) {
    exit $LASTEXITCODE
}

& java -cp "$outputDirectory;$flatLafJar" com.foodfinda.Main
exit $LASTEXITCODE
