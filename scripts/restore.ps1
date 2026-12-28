<#
Khôi phục một bản sao lưu vào một database MỚI (không ghi đè dữ liệu đang dùng) rồi in số dòng các bảng chính.
Cách dùng:
    $env:PGPASSWORD = "mật_khẩu_postgres"
    .\scripts\restore.ps1 -File .\backups\coffee_chain_20261227_120000.dump
    .\scripts\restore.ps1 -File .\backups\xxx.dump -TargetDb coffee_restore_test
Database đích sẽ bị XÓA và tạo lại. Script từ chối khi đích là coffee_chain hoặc postgres.
#>
param(
    [Parameter(Mandatory = $true)][string]$File,
    [string]$TargetDb = "coffee_restore_test",
    [string]$DbUser = "postgres",
    [string]$DbHost = "localhost",
    [int]$Port = 5432,
    [string]$PgBin = "C:\Program Files\PostgreSQL\19\bin"
)
$ErrorActionPreference = "Stop"
if (-not $env:PGPASSWORD) { throw "Hãy đặt mật khẩu trước: `$env:PGPASSWORD = '...'" }
if (-not (Test-Path $File)) { throw "Không thấy file: $File" }
if ($TargetDb -in @("coffee_chain", "postgres")) { throw "Từ chối: không khôi phục đè lên '$TargetDb'. Chọn tên DB khác." }
$psql = Join-Path $PgBin "psql.exe"
$pgRestore = Join-Path $PgBin "pg_restore.exe"
$conn = @("-h", $DbHost, "-p", $Port, "-U", $DbUser)

Write-Host "[restore] tạo lại database $TargetDb"
& $psql @conn -v ON_ERROR_STOP=1 -d postgres -c "DROP DATABASE IF EXISTS `"$TargetDb`"" -c "CREATE DATABASE `"$TargetDb`""
if ($LASTEXITCODE -ne 0) { throw "Không tạo được database $TargetDb" }

Write-Host "[restore] nạp $File"
& $pgRestore @conn --no-owner --exit-on-error -d $TargetDb $File
if ($LASTEXITCODE -ne 0) { throw "pg_restore thất bại (mã $LASTEXITCODE)" }

Write-Host "[restore] xong. Số dòng các bảng chính trong ${TargetDb}:"
$sql = "SELECT 'users', count(*) FROM users UNION ALL SELECT 'orders', count(*) FROM orders UNION ALL SELECT 'order_items', count(*) FROM order_items UNION ALL SELECT 'vouchers', count(*) FROM vouchers UNION ALL SELECT 'wallet_transactions', count(*) FROM wallet_transactions UNION ALL SELECT 'audit_logs', count(*) FROM audit_logs"
& $psql @conn -d $TargetDb -At -F " | " -c $sql
