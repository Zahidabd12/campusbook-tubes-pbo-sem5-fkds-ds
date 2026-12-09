$ErrorActionPreference = "Stop"

Write-Host "Menjalankan CampusBook Web Preview + PHP REST API..." -ForegroundColor Cyan
Write-Host "Buka di browser: http://localhost:8000" -ForegroundColor Green
Write-Host "Tekan Ctrl+C untuk menghentikan server.`n" -ForegroundColor Yellow

php -S localhost:8000 -t backend
