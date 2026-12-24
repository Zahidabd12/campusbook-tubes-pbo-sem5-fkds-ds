$ErrorActionPreference = "Stop"

New-Item -ItemType Directory -Force -Path build/classes | Out-Null

# FacilityService memakai Gson dan tidak dibutuhkan demo ini, jadi dikecualikan.
$sources = @()
$sources += Get-ChildItem "src/main/java/com/campusbook/model/*.java" | ForEach-Object { $_.FullName }
$sources += Get-ChildItem "src/main/java/com/campusbook/service/*.java" | Where-Object { $_.Name -ne "FacilityService.java" } | ForEach-Object { $_.FullName }
$sources += (Resolve-Path "src/test/java/com/campusbook/report/ReportDemo.java").Path

Write-Host "Mengompilasi model, service, dan ReportDemo (tanpa JavaFX)..." -ForegroundColor Cyan
javac -encoding UTF-8 -d build/classes $sources
if ($LASTEXITCODE -ne 0) {
    exit $LASTEXITCODE
}

Write-Host "Menjalankan demo konsol Riwayat & Laporan CampusBook..." -ForegroundColor Green
java -cp build/classes com.campusbook.report.ReportDemo @args
if ($LASTEXITCODE -ne 0) {
    exit $LASTEXITCODE
}
