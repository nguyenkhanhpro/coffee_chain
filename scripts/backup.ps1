<#
Sao lưu PostgreSQL cài trên máy (Windows) ra file .dump, kiểm tra toàn vẹn, xóa bản cũ.
Cách dùng (trong PowerShell):
    $env:PGPASSWORD = "mật_khẩu_postgres"
    .\scripts\backup.ps1                       # sao lưu coffee_chain vào .\backups
    .\scripts\backup.ps1 -Db coffee_bench -KeepDays 14
Cần pg_dump.exe / pg_restore.exe (mặc định tìm trong thư mục PostgreSQL 19; đổi bằng -PgBin).
#>
param(
    [string]$Db = "coffee_chain",
    [string]$DbUser = "postgres",
    [string]$DbHost = "localhost",
    [int]$Port = 5432,
    [string]$OutDir = (Join-Path $PSScriptRoot "..\backups"),
    [int]$KeepDays = 7,
    [string]$PgBin = "C:\Program Files\PostgreSQL\19\bin"
)
$ErrorActionPreference = "Stop"
if (-not $env:PGPASSWORD) { throw "Hãy đặt mật khẩu trước: `$env:PGPASSWORD = '...'" }
$pgDump = Join-Path $PgBin "pg_dump.exe"
$pgRestore = Join-Path $PgBin "pg_restore.exe"
if (-not (Test-Path $pgDump)) { throw "Không thấy $pgDump. Dùng tham số -PgBin để chỉ thư mục bin của PostgreSQL." }

New-Item -ItemType Directory -Force -Path $OutDir | Out-Null
$file = Join-Path $OutDir ("{0}_{1}.dump" -f $Db, (Get-Date -Format "yyyyMMdd_HHmmss"))

Write-Host "[backup] $(Get-Date -Format 'yyyy-MM-dd HH:mm:ss') bắt đầu: $Db -> $file"
& $pgDump -h $DbHost -p $Port -U $DbUser --format=custom --no-owner --file=$file $Db
if ($LASTEXITCODE -ne 0) { if (Test-Path $file) { Remove-Item $file -Force }; throw "pg_dump thất bại (mã $LASTEXITCODE)" }

if (-not (Test-Path $file) -or (Get-Item $file).Length -eq 0) { throw "File sao lưu rỗng" }
& $pgRestore --list $file | Out-Null
if ($LASTEXITCODE -ne 0) { throw "File sao lưu bị hỏng (pg_restore không đọc được mục lục)" }

Write-Host ("[backup] xong: {0:N0} byte" -f (Get-Item $file).Length)

$cutoff = (Get-Date).AddDays(-$KeepDays)
Get-ChildItem $OutDir -Filter "${Db}_*.dump" | Where-Object { $_.LastWriteTime -lt $cutoff } | ForEach-Object {
    Write-Host "[backup] đã xóa bản cũ: $($_.Name)"
    Remove-Item $_.FullName -Force
}
