<#
.SYNOPSIS
    Builds the release zip: target\release\Sage-Saft-Entities-Creator-<version>.zip

.DESCRIPTION
    The zip contains:
        Sage-Saft-Entities-Creator.jar   the tool (shaded jar from "mvn package", renamed)
        Run.bat                          launcher (src\Files\Run.bat)
        Documentation\EN\                README, RUNBOOK, QUICKSTART, SAMPLE-REPORT, ERRORS and GLOSSARY as PDF,
                                         and the explainer page (HTML)
        Documentation\PT\                the same documents in Portuguese, with Portuguese names (LEIA-ME.pdf,
                                         MANUAL-DE-OPERACAO.pdf, GUIA-RAPIDO.pdf, ..., COMO-FUNCIONA.html)

    Steps: "mvn package" (runs the unit tests), then scripts\docs_to_pdf.py, which prints the documents to
    PDF with Microsoft Edge (or Chrome). The version comes from pom.xml.

    Needs: Maven (on PATH or bundled with IntelliJ IDEA), uv (https://docs.astral.sh/uv/, runs the Python
    script with the "markdown" and "pymupdf" packages) and Microsoft Edge or Google Chrome.

.EXAMPLE
    powershell -ExecutionPolicy Bypass -File scripts\build-release.ps1 -Offline
#>
param(
    # Pass -Offline when the dependencies are already in ~/.m2
    [switch]$Offline
)

$ErrorActionPreference = 'Stop'
$project = Split-Path -Parent $PSScriptRoot
$name = 'Sage-Saft-Entities-Creator'

$version = ([xml](Get-Content -Raw -Encoding UTF8 (Join-Path $project 'pom.xml'))).project.version
if (-not $version) { throw 'No <version> in pom.xml.' }
Write-Host "Release $name $version"

$mvn = (Get-Command mvn -ErrorAction SilentlyContinue).Source
if (-not $mvn) {
    $mvn = Get-ChildItem 'C:\Program Files\JetBrains\IntelliJ IDEA*\plugins\maven\lib\maven3\bin\mvn.cmd' -ErrorAction SilentlyContinue |
        Select-Object -Last 1 -ExpandProperty FullName
}
if (-not $mvn) { throw 'Maven not found: put mvn on PATH or install IntelliJ IDEA.' }
if (-not (Get-Command uv -ErrorAction SilentlyContinue)) { throw 'uv not found: install it from https://docs.astral.sh/uv/.' }

# 1. Jar (also runs the unit tests)
Write-Host '1/3 mvn package'
Push-Location $project
try {
    $mvnArgs = @('-q')
    if ($Offline) { $mvnArgs += '-o' }
    & $mvn @mvnArgs package
    if ($LASTEXITCODE -ne 0) { throw "mvn package failed (exit code $LASTEXITCODE)." }
} finally { Pop-Location }
$jar = Join-Path $project "target\$name-$version.jar"
if (-not (Test-Path $jar)) { throw "Jar not found: $jar" }

# Staged outside the project: its OneDrive path has a comma, which some tools split at.
$stage = Join-Path ([IO.Path]::GetTempPath()) "$name-release-$version"
if (Test-Path $stage) { Remove-Item -Recurse -Force $stage }
$docs = Join-Path $stage 'Documentation'
New-Item -ItemType Directory -Force $docs | Out-Null

# 2. Documentation (EN and PT folders)
Write-Host '2/3 Documentation'
& uv run --quiet --with markdown --with pymupdf (Join-Path $PSScriptRoot 'docs_to_pdf.py') $project $docs $version
if ($LASTEXITCODE -ne 0) { throw "docs_to_pdf.py failed (exit code $LASTEXITCODE)." }

# 3. Jar, Run.bat and zip
Write-Host '3/3 Zip'
Copy-Item $jar (Join-Path $stage "$name.jar")
Copy-Item (Join-Path $project 'src\Files\Run.bat') $stage

$releaseDir = Join-Path $project 'target\release'
New-Item -ItemType Directory -Force $releaseDir | Out-Null
$zip = Join-Path $releaseDir "$name-$version.zip"
if (Test-Path $zip) { Remove-Item -Force $zip }
# Entries are added one by one with "/" separators: in Windows PowerShell 5.1, ZipFile.CreateFromDirectory
# writes "\" in entry names, which unzip tools outside Windows Explorer don't treat as folders.
Add-Type -AssemblyName System.IO.Compression, System.IO.Compression.FileSystem
$archive = [IO.Compression.ZipFile]::Open($zip, [IO.Compression.ZipArchiveMode]::Create)
try {
    $root = (Resolve-Path $stage).Path.TrimEnd('\') + '\'
    Get-ChildItem -Recurse -File $stage | ForEach-Object {
        $entry = $_.FullName.Substring($root.Length).Replace('\', '/')
        [IO.Compression.ZipFileExtensions]::CreateEntryFromFile($archive, $_.FullName, $entry,
            [IO.Compression.CompressionLevel]::Optimal) | Out-Null
    }
} finally { $archive.Dispose() }
Remove-Item -Recurse -Force $stage

Write-Host "Release zip: $zip"
