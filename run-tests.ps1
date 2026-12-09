$ErrorActionPreference = "Stop"

New-Item -ItemType Directory -Force -Path build/classes | Out-Null

$sources = @(
    "src/main/java/com/campusbook/model/*.java",
    "src/main/java/com/campusbook/service/*.java",
    "src/main/java/com/campusbook/ui/LoginController.java",
    "src/test/java/com/campusbook/auth/AuthAccessTest.java"
)

Write-Host "Mengompilasi proyek..." -ForegroundColor Cyan
javac -d build/classes $sources

Write-Host "Menjalankan pengujian hak akses..." -ForegroundColor Cyan
java -cp build/classes com.campusbook.auth.AuthAccessTest
