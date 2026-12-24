param(
    [string]$PhpPath = "D:\laragon\bin\php\php-8.3.37-Win32-vs16-x64\php.exe",
    [int]$Port = 8089
)

$ErrorActionPreference = "Stop"

# Resolusi executable PHP
if (-not (Test-Path $PhpPath)) {
    $phpCmd = Get-Command php -ErrorAction SilentlyContinue
    if ($phpCmd) {
        $PhpPath = $phpCmd.Source
    } else {
        Write-Host "[GAGAL] Executable PHP tidak ditemukan di '$PhpPath' maupun di PATH." -ForegroundColor Red
        Write-Host "        Jalankan ulang dengan parameter -PhpPath `"PATH_KE_php.exe`"" -ForegroundColor Yellow
        exit 1
    }
}

$repoRoot = Split-Path -Parent $PSScriptRoot
$backendDir = Join-Path $repoRoot "backend"
$baseUrl = "http://127.0.0.1:$Port"

$script:Passed = 0
$script:Failed = 0

function Record-Result {
    param(
        [string]$Label,
        [bool]$Condition,
        [string]$Detail = ""
    )
    if ($Condition) {
        $script:Passed++
        Write-Host "[LULUS] $Label" -ForegroundColor Green
    } else {
        $script:Failed++
        if ($Detail) {
            Write-Host "[GAGAL] $Label - $Detail" -ForegroundColor Red
        } else {
            Write-Host "[GAGAL] $Label" -ForegroundColor Red
        }
    }
}

function Invoke-ExpectHttpError {
    param(
        [string]$Method,
        [string]$Uri,
        [hashtable]$Headers = @{},
        [string]$Body = $null
    )
    try {
        $params = @{
            Method      = $Method
            Uri         = $Uri
            Headers     = $Headers
            ErrorAction = "Stop"
        }
        if (-not [string]::IsNullOrEmpty($Body)) {
            $params.ContentType = "application/json; charset=utf-8"
            $params.Body = $Body
        }
        $resp = Invoke-RestMethod @params
        return @{
            StatusCode = 200
            Body       = $resp
        }
    } catch {
        $statusCode = 0
        $parsedBody = $null
        if ($_.Exception.Response) {
            $statusCode = [int]$_.Exception.Response.StatusCode
            $stream = $_.Exception.Response.GetResponseStream()
            if ($stream) {
                $reader = New-Object System.IO.StreamReader($stream)
                $rawText = $reader.ReadToEnd()
                $reader.Dispose()
                if ($rawText) {
                    try {
                        $parsedBody = $rawText | ConvertFrom-Json
                    } catch {
                        $parsedBody = $rawText
                    }
                }
            }
        }
        return @{
            StatusCode = $statusCode
            Body       = $parsedBody
        }
    }
}

Write-Host "=== CampusBook: Pengujian End-to-End PHP REST API ===" -ForegroundColor Cyan
Write-Host "PHP     : $PhpPath"
Write-Host "Server  : $baseUrl (docroot: $backendDir)`n"

$phpProcess = $null
try {
    $phpProcess = Start-Process -FilePath $PhpPath `
        -ArgumentList @("-S", "127.0.0.1:$Port", "-t", "`"$backendDir`"") `
        -PassThru -WindowStyle Hidden

    # Tunggu server PHP siap menerima permintaan
    $ready = $false
    for ($i = 0; $i -lt 25; $i++) {
        Start-Sleep -Milliseconds 200
        try {
            $null = Invoke-RestMethod -Method GET -Uri "$baseUrl/api/health.php" -TimeoutSec 2
            $ready = $true
            break
        } catch {
            if ($phpProcess.HasExited) {
                break
            }
        }
    }

    if (-not $ready) {
        Record-Result "Server PHP lokal aktif di $baseUrl" $false "Server tidak merespons tepat waktu."
        exit 1
    }

    # 1. Health Check
    $health = Invoke-RestMethod -Method GET -Uri "$baseUrl/api/health.php"
    Record-Result "GET /api/health.php mengembalikan success=true dan status=ok" `
        ($health.success -eq $true -and $health.data.status -eq "ok") `
        "Respons tidak sesuai"
    Write-Host "        Info DB: mode=$($health.data.database.mode), connected=$($health.data.database.connected)" -ForegroundColor DarkGray

    # 2. Login (Mahasiswa, Admin, dan Kredensial Salah)
    $studentLoginBody = '{"email":"zahid@campusbook.ac.id","password":"student123"}'
    $studentLogin = Invoke-RestMethod -Method POST -Uri "$baseUrl/api/auth/login.php" `
        -ContentType "application/json; charset=utf-8" -Body $studentLoginBody
    Record-Result "POST /api/auth/login.php (Mahasiswa) berhasil dengan role STUDENT" `
        ($studentLogin.success -eq $true -and $studentLogin.user.role -eq "STUDENT")

    $adminLoginBody = '{"email":"admin@campusbook.ac.id","password":"admin123"}'
    $adminLogin = Invoke-RestMethod -Method POST -Uri "$baseUrl/api/auth/login.php" `
        -ContentType "application/json; charset=utf-8" -Body $adminLoginBody
    Record-Result "POST /api/auth/login.php (Admin) berhasil dengan role ADMIN" `
        ($adminLogin.success -eq $true -and $adminLogin.user.role -eq "ADMIN")

    $badLogin = Invoke-ExpectHttpError -Method POST -Uri "$baseUrl/api/auth/login.php" `
        -Body '{"email":"zahid@campusbook.ac.id","password":"salahpassword"}'
    Record-Result "POST /api/auth/login.php (password salah) mengembalikan HTTP 401" `
        ($badLogin.StatusCode -eq 401 -and $badLogin.Body.success -eq $false) `
        "HTTP=$($badLogin.StatusCode)"

    # 3. Riwayat Peminjaman (History)
    $allHistory = Invoke-RestMethod -Method GET -Uri "$baseUrl/api/bookings/history.php"
    Record-Result "GET /api/bookings/history.php mengembalikan seluruh riwayat (>= 8 data)" `
        ($allHistory.success -eq $true -and $allHistory.data.total -ge 8) `
        "total=$($allHistory.data.total)"

    $studentHistory = Invoke-RestMethod -Method GET -Uri "$baseUrl/api/bookings/history.php?student_id=1"
    $allOwnedByStudent1 = $true
    $hasFacilityInfo = $true
    foreach ($b in $studentHistory.data.bookings) {
        if ([int]$b.student_id -ne 1) { $allOwnedByStudent1 = $false }
        if (-not $b.facility_name -or -not $b.facility_type) { $hasFacilityInfo = $false }
    }
    Record-Result "GET /api/bookings/history.php?student_id=1 menyertakan data fasilitas dan filter akurat" `
        ($studentHistory.success -eq $true -and $studentHistory.data.total -ge 1 -and $allOwnedByStudent1 -and $hasFacilityInfo)

    $rejectedHistory = Invoke-RestMethod -Method GET -Uri "$baseUrl/api/bookings/history.php?student_id=1&status=REJECTED"
    $hasReason = ($rejectedHistory.data.bookings.Count -ge 1) -and `
        (-not [string]::IsNullOrWhiteSpace($rejectedHistory.data.bookings[0].rejection_reason))
    Record-Result "GET /api/bookings/history.php?student_id=1&status=REJECTED menyertakan rejection_reason" `
        ($rejectedHistory.success -eq $true -and $hasReason)

    $badStatus = Invoke-ExpectHttpError -Method GET -Uri "$baseUrl/api/bookings/history.php?status=TIDAK_VALID"
    Record-Result "GET /api/bookings/history.php?status=TIDAK_VALID mengembalikan HTTP 400" `
        ($badStatus.StatusCode -eq 400 -and $badStatus.Body.success -eq $false) `
        "HTTP=$($badStatus.StatusCode)"

    # 4. Ringkasan Laporan (Summary)
    $summaryAdmin = Invoke-RestMethod -Method GET -Uri "$baseUrl/api/reports/summary.php" `
        -Headers @{ "X-User-Role" = "ADMIN" }
    $byStatus = $summaryAdmin.data.by_status
    $computedTotal = [int]$byStatus.PENDING + [int]$byStatus.APPROVED + [int]$byStatus.REJECTED + [int]$byStatus.CANCELLED
    Record-Result "GET /api/reports/summary.php (X-User-Role: ADMIN) mengembalikan 4 status & total konsisten" `
        ($summaryAdmin.success -eq $true -and $computedTotal -eq [int]$summaryAdmin.data.total -and $computedTotal -ge 8) `
        "computed=$computedTotal, total=$($summaryAdmin.data.total)"

    $summaryStudent = Invoke-ExpectHttpError -Method GET -Uri "$baseUrl/api/reports/summary.php" `
        -Headers @{ "X-User-Role" = "STUDENT" }
    Record-Result "GET /api/reports/summary.php (X-User-Role: STUDENT) ditolak dengan HTTP 403" `
        ($summaryStudent.StatusCode -eq 403 -and $summaryStudent.Body.success -eq $false) `
        "HTTP=$($summaryStudent.StatusCode)"

    $summaryNoHeader = Invoke-ExpectHttpError -Method GET -Uri "$baseUrl/api/reports/summary.php"
    Record-Result "GET /api/reports/summary.php (tanpa header X-User-Role) ditolak dengan HTTP 401" `
        ($summaryNoHeader.StatusCode -eq 401 -and $summaryNoHeader.Body.success -eq $false) `
        "HTTP=$($summaryNoHeader.StatusCode)"
}
finally {
    if ($phpProcess -and -not $phpProcess.HasExited) {
        Stop-Process -Id $phpProcess.Id -Force -ErrorAction SilentlyContinue
    }
}

Write-Host "`nRingkasan E2E: $($script:Passed) LULUS, $($script:Failed) GAGAL" -ForegroundColor Cyan
if ($script:Failed -gt 0) {
    exit 1
}
