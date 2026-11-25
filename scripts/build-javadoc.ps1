<#
.SYNOPSIS
    Generates the code documentation (Javadoc HTML) in target\reports\apidocs.

.DESCRIPTION
    The maven-javadoc-plugin splits its output path at commas, and this project lives under
    "...\OneDrive - L e L Serviços, Lda\...". This script maps the project folder to a free drive letter
    with SUBST, runs "mvn javadoc:javadoc" there (the path then has no comma), and removes the mapping.

    Maven: uses "mvn" from PATH, or the copy bundled with IntelliJ IDEA.

.EXAMPLE
    powershell -ExecutionPolicy Bypass -File scripts\build-javadoc.ps1
#>
param(
    # Pass -Offline when the dependencies are already in ~/.m2
    [switch]$Offline
)

$ErrorActionPreference = 'Stop'
$project = Split-Path -Parent $PSScriptRoot

$mvn = (Get-Command mvn -ErrorAction SilentlyContinue).Source
if (-not $mvn) {
    $mvn = Get-ChildItem 'C:\Program Files\JetBrains\IntelliJ IDEA*\plugins\maven\lib\maven3\bin\mvn.cmd' -ErrorAction SilentlyContinue |
        Select-Object -Last 1 -ExpandProperty FullName
}
if (-not $mvn) { throw 'Maven not found: put mvn on PATH or install IntelliJ IDEA.' }

$used = (Get-PSDrive -PSProvider FileSystem).Name
$letter = 'XWVUTSRQPONMLKJ'.ToCharArray() | Where-Object { $used -notcontains "$_" } | Select-Object -First 1
if (-not $letter) { throw 'No free drive letter for SUBST.' }

subst "${letter}:" $project
try {
    Push-Location "${letter}:\"
    $mvnArgs = @('-q')
    if ($Offline) { $mvnArgs += '-o' }
    & $mvn @mvnArgs javadoc:javadoc
    if ($LASTEXITCODE -ne 0) { throw "mvn javadoc:javadoc failed (exit code $LASTEXITCODE)." }
} finally {
    Pop-Location
    subst "${letter}:" /D
}

Write-Host "Javadoc: $project\target\reports\apidocs\index.html"
