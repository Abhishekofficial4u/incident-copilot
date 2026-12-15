# Places orders covering every outcome, then checks the confirmed order's notification arrived.
# All four services must be running (.\scripts\run-local.ps1).
# Usage: .\scripts\smoke-test.ps1 [-Orders http://localhost:8081] [-Notify http://localhost:8084]
param([string]$Orders = "http://localhost:8081", [string]$Notify = "http://localhost:8084")
$ErrorActionPreference = "Stop"
$customer = "smoke-$([DateTimeOffset]::UtcNow.ToUnixTimeSeconds())"

function Test-Order($Name, $Expected, $Body) {
    try {
        $r = Invoke-WebRequest -Uri "$Orders/api/v1/orders" -Method Post -ContentType "application/json" -Body $Body -UseBasicParsing
        $code = [int]$r.StatusCode
    } catch {
        $code = [int]$_.Exception.Response.StatusCode
    }
    if ($code -eq $Expected) { Write-Host "PASS  $Name -> $code" }
    else { Write-Host "FAIL  $Name -> $code (expected $Expected)"; exit 1 }
}

Test-Order "in-stock order is confirmed"  201 "{`"customerId`":`"$customer`",`"lines`":[{`"sku`":`"SKU-MOUSE`",`"quantity`":1}]}"
Test-Order "declined card is rejected"    402 "{`"customerId`":`"$customer`",`"lines`":[{`"sku`":`"SKU-MOUSE`",`"quantity`":1}],`"paymentMethod`":`"tok_decline`"}"
Test-Order "too many webcams is rejected" 409 "{`"customerId`":`"$customer`",`"lines`":[{`"sku`":`"SKU-WEBCAM`",`"quantity`":1000}]}"
Test-Order "unknown product is rejected"  409 "{`"customerId`":`"$customer`",`"lines`":[{`"sku`":`"SKU-NOPE`",`"quantity`":1}]}"
Test-Order "invalid request is refused"   400 '{"customerId":"","lines":[]}'

# notify-svc consumes the event asynchronously; give it up to 15 seconds.
$count = 0
for ($i = 0; $i -lt 15; $i++) {
    $count = @(Invoke-RestMethod "$Notify/api/v1/notifications?customerId=$customer").Count
    if ($count -eq 1) { break }
    Start-Sleep 1
}
if ($count -eq 1) { Write-Host "PASS  confirmed order produced exactly one notification" }
else { Write-Host "FAIL  expected 1 notification for $customer, found $count"; exit 1 }

Write-Host "Smoke test passed. Stop inventory-svc or payment-svc and run it again to see 503 FAILED orders."
