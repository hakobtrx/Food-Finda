$ErrorActionPreference = 'Stop'

$projectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
$sourceRoot = Join-Path $projectRoot 'src/main/java'
$resourceRoot = Join-Path $projectRoot 'src/main/resources'
$outputDirectory = Join-Path $projectRoot 'target/classes'
$dependencyDirectory = Join-Path $projectRoot 'target/dependency'
$flatLafVersion = '3.8'
$flatLafJar = Join-Path $dependencyDirectory "flatlaf-$flatLafVersion.jar"

if (Get-Command mvn -ErrorAction SilentlyContinue) {
    Push-Location $projectRoot
    try {
        & mvn "-Dexec.jvmArgs=--enable-native-access=ALL-UNNAMED" compile exec:java
        exit $LASTEXITCODE
    }
    finally {
        Pop-Location
    }
}

# Maven may already have downloaded the dependencies. Reuse them when available.
New-Item -ItemType Directory -Force -Path $outputDirectory, $dependencyDirectory | Out-Null
$cachedDependencies = @(
    @{
        Destination = $flatLafJar
        Cache = Join-Path $env:USERPROFILE ".m2/repository/com/formdev/flatlaf/$flatLafVersion/flatlaf-$flatLafVersion.jar"
        Url = "https://repo.maven.apache.org/maven2/com/formdev/flatlaf/$flatLafVersion/flatlaf-$flatLafVersion.jar"
        Name = "FlatLaf $flatLafVersion"
    }
)
foreach ($dependency in $cachedDependencies) {
    if (-not (Test-Path $dependency.Destination) -and (Test-Path $dependency.Cache)) {
        Copy-Item -LiteralPath $dependency.Cache -Destination $dependency.Destination
    }
    if (-not (Test-Path $dependency.Destination)) {
        Write-Host "Downloading $($dependency.Name)..."
        Invoke-WebRequest -Uri $dependency.Url -OutFile $dependency.Destination
    }
}

$sources = Get-ChildItem -Path $sourceRoot -Recurse -Filter '*.java' | ForEach-Object { $_.FullName }
if ($sources.Count -eq 0) {
    throw "No Java source files found under $sourceRoot"
}

"$flatLafJar" | Set-Content -Path (Join-Path $dependencyDirectory 'classpath.txt') -NoNewline
& javac -encoding UTF-8 -cp "$flatLafJar" -d $outputDirectory @sources
if ($LASTEXITCODE -ne 0) {
    exit $LASTEXITCODE
}

if (Test-Path $resourceRoot) {
    Copy-Item -Path (Join-Path $resourceRoot '*') -Destination $outputDirectory -Recurse -Force
}

& java --enable-native-access=ALL-UNNAMED -cp "$outputDirectory;$flatLafJar" com.foodfinda.Main
exit $LASTEXITCODE
