
$ErrorActionPreference = "Stop"

# Konfigurasi Gson
$toolsDir = "tools"
$libDir = Join-Path $toolsDir "lib"
$gsonVersion = "2.13.2"
$gsonJar = Join-Path $libDir "gson-$gsonVersion.jar"
$gsonUrl = "https://repo.maven.apache.org/maven2/com/google/code/gson/gson/$gsonVersion/gson-$gsonVersion.jar"

# Menyiapkan Gson jika belum tersedia
if (-not (Test-Path $gsonJar)) {
    Write-Host "Gson $gsonVersion belum ditemukan. Mengunduh..." -ForegroundColor Yellow

    New-Item -ItemType Directory -Force -Path $libDir | Out-Null

    [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
    Invoke-WebRequest -Uri $gsonUrl -OutFile $gsonJar

    if (-not (Test-Path $gsonJar) -or (Get-Item $gsonJar).Length -eq 0) {
        throw "Gagal mengunduh Gson."
    }
}

New-Item -ItemType Directory -Force -Path "build/classes" | Out-Null

$sources = @(
    "src/main/java/com/campusbook/model/*.java",
    "src/main/java/com/campusbook/service/*.java",
    "src/main/java/com/campusbook/ui/LoginController.java",
    "src/test/java/com/campusbook/auth/AuthAccessTest.java",
    "src/test/java/com/campusbook/report/ReportIntegrationTest.java"
)

Write-Host "Mengompilasi proyek..." -ForegroundColor Cyan
javac -cp $gsonJar -d build/classes $sources

if ($LASTEXITCODE -ne 0) {
    throw "Kompilasi pengujian gagal."
}

Write-Host "Menjalankan pengujian hak akses..." -ForegroundColor Cyan
java -cp "build/classes;$gsonJar" com.campusbook.auth.AuthAccessTest

if ($LASTEXITCODE -ne 0) {
    throw "Pengujian gagal."
}

Write-Host "`nMenjalankan pengujian riwayat, laporan, dan integrasi..." -ForegroundColor Cyan
java -cp "build/classes;$gsonJar" com.campusbook.report.ReportIntegrationTest

if ($LASTEXITCODE -ne 0) {
    throw "Pengujian riwayat, laporan, dan integrasi gagal."
}
