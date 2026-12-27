$ErrorActionPreference = "Stop"
$base = "http://localhost:8080"
$branchId = 4

function Post($path, $body, $token) {
    $h = @{}
    if ($token) {
        $h.Authorization = "Bearer $token"
    }

    $json = $body | ConvertTo-Json -Depth 5

    Write-Host "`n========== POST $path ==========" -ForegroundColor Cyan
    Write-Host "BODY: $json"

    try {
        $response = Invoke-RestMethod `
            -Method Post `
            -Uri "$base$path" `
            -Headers $h `
            -ContentType "application/json" `
            -Body $json

        Write-Host "SUCCESS" -ForegroundColor Green
        return $response.data
    }
    catch {
        Write-Host "FAILED: $path" -ForegroundColor Red
        Write-Host "ERROR: $($_.Exception.Message)"

        if ($_.Exception.Response) {
            $reader = New-Object System.IO.StreamReader(
                $_.Exception.Response.GetResponseStream()
            )
            $errorBody = $reader.ReadToEnd()
            Write-Host "RESPONSE: $errorBody" -ForegroundColor Yellow
        }

        throw
    }
}

$run = Get-Date -Format "HHmmss"
$owner = (Post "/api/auth/zalo-login" @{ accessToken = "mock:zowner:Chu Chuoi:0900000001"; phoneCode = "mock" }).accessToken
$phone = "09" + (Get-Random -Minimum 10000000 -Maximum 99999999)
$customer = (Post "/api/auth/zalo-login" @{ accessToken = "mock:sse${run}:Khach SSE:$phone"; phoneCode = "mock" }).accessToken

$menu = (Invoke-WebRequest -UseBasicParsing -Uri "$base/api/branches/$branchId/menu").Content
$m = [regex]::Match($menu, '"productId":(\d+)[^{}]*?"available":true,"soldOut":false')
if (-not $m.Success) { throw "Chi nhanh $branchId khong co mon nao dang ban" }
$productId = [long]$m.Groups[1].Value

$order = Post "/api/me/orders" @{ branchId = $branchId; fulfillmentType = "PICKUP"; items = @(@{ productId = $productId; quantity = 1 }) } $customer
Write-Host "Da tao don #$($order.id), trang thai $($order.status)"

$paid = Post "/api/dev/orders/$($order.id)/simulate-payment" @{ transId = "sse-$($order.id)-$run"; success = $true } $owner
Write-Host "Thanh toan: $($paid.outcome)   -> cua so nghe phai hien PLACED"

foreach ($status in "CONFIRMED", "PREPARING", "READY", "COMPLETED") {
    Start-Sleep -Seconds 2
    $null = Post "/api/orders/$($order.id)/status" @{ status = $status } $owner
    Write-Host "Da chuyen sang $status"
}
