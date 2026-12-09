$ErrorActionPreference = "Stop"

$toolsDir = "tools"
$sdkDir = Join-Path $toolsDir "javafx-sdk-24"
$sdkLib = Join-Path $sdkDir "lib"
$zipPath = Join-Path $toolsDir "openjfx-24.zip"
$downloadUrl = "https://download2.gluonhq.com/openjfx/24/openjfx-24_windows-x64_bin-sdk.zip"

if (-not (Test-Path $sdkLib)) {
    Write-Host "JavaFX SDK 24 belum ditemukan. Mengunduh otomatis ke folder '$toolsDir'..." -ForegroundColor Yellow
    New-Item -ItemType Directory -Force -Path $toolsDir | Out-Null
    [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
    Invoke-WebRequest -Uri $downloadUrl -OutFile $zipPath

    Write-Host "Mengekstrak JavaFX SDK 24..." -ForegroundColor Cyan
    Expand-Archive -Path $zipPath -DestinationPath $toolsDir -Force
    Remove-Item $zipPath -Force
}

New-Item -ItemType Directory -Force -Path build/classes | Out-Null

$sources = @(
    "src/main/java/com/campusbook/model/*.java",
    "src/main/java/com/campusbook/service/*.java",
    "src/main/java/com/campusbook/ui/*.java"
)

Write-Host "Mengompilasi aplikasi JavaFX CampusBook..." -ForegroundColor Cyan
javac --module-path $sdkLib --add-modules javafx.controls,javafx.fxml -d build/classes $sources

Write-Host "Membuka layar login JavaFX..." -ForegroundColor Green
java --module-path $sdkLib --add-modules javafx.controls,javafx.fxml --enable-native-access=javafx.graphics -cp build/classes com.campusbook.ui.LoginApp
