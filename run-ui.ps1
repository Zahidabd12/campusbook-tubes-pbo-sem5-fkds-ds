
$ErrorActionPreference = "Stop"

# Konfigurasi direktori
$toolsDir = "tools"
$libDir = Join-Path $toolsDir "lib"

# Konfigurasi JavaFX
$sdkDir = Join-Path $toolsDir "javafx-sdk-21.0.2"
$sdkLib = Join-Path $sdkDir "lib"
$zipPath = Join-Path $toolsDir "openjfx-21.0.2.zip"
$downloadUrl = "https://download2.gluonhq.com/openjfx/21.0.2/openjfx-21.0.2_windows-x64_bin-sdk.zip"

# Konfigurasi Gson
$gsonVersion = "2.13.2"
$gsonJar = Join-Path $libDir "gson-$gsonVersion.jar"
$gsonUrl = "https://repo.maven.apache.org/maven2/com/google/code/gson/gson/$gsonVersion/gson-$gsonVersion.jar"

# Menyiapkan direktori tools
New-Item -ItemType Directory -Force -Path $toolsDir | Out-Null
New-Item -ItemType Directory -Force -Path $libDir | Out-Null

[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12

# Mengunduh JavaFX jika belum tersedia
if (-not (Test-Path $sdkLib)) {
    Write-Host "JavaFX SDK 21.0.2 belum ditemukan. Mengunduh..." -ForegroundColor Yellow

    Invoke-WebRequest -Uri $downloadUrl -OutFile $zipPath

    Write-Host "Mengekstrak JavaFX SDK 21.0.2..." -ForegroundColor Cyan
    Expand-Archive -Path $zipPath -DestinationPath $toolsDir -Force
    Remove-Item $zipPath -Force
}

# Mengunduh Gson jika belum tersedia
if (-not (Test-Path $gsonJar)) {
    Write-Host "Gson $gsonVersion belum ditemukan. Mengunduh..." -ForegroundColor Yellow

    Invoke-WebRequest -Uri $gsonUrl -OutFile $gsonJar

    if (-not (Test-Path $gsonJar) -or (Get-Item $gsonJar).Length -eq 0) {
        throw "Gagal mengunduh Gson."
    }
}

# Validasi JavaFX
if (-not (Test-Path $sdkLib)) {
    throw "Folder JavaFX lib tidak ditemukan: $sdkLib"
}

# Menyiapkan direktori hasil kompilasi
New-Item -ItemType Directory -Force -Path "build/classes" | Out-Null

$sources = @(
    "src/main/java/com/campusbook/model/*.java",
    "src/main/java/com/campusbook/service/*.java",
    "src/main/java/com/campusbook/ui/*.java"
)

Write-Host "Mengompilasi aplikasi JavaFX CampusBook..." -ForegroundColor Cyan

javac --module-path $sdkLib --add-modules javafx.controls,javafx.fxml -cp $gsonJar -d build/classes $sources

if ($LASTEXITCODE -ne 0) {
    throw "Kompilasi gagal. Aplikasi tidak dijalankan."
}

Write-Host "Membuka aplikasi CampusBook..." -ForegroundColor Green

java --module-path $sdkLib --add-modules javafx.controls,javafx.fxml --enable-native-access=javafx.graphics -cp "build/classes;$gsonJar" com.campusbook.ui.LoginApp
