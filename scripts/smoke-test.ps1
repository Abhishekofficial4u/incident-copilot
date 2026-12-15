# Places orders and checks each outcome. Both services must be running.
# Usage: pwsh scripts/smoke-test.ps1 [-Orders http://localhost:8081]
param([string]$Orders = "http://localhost:8081")
$ErrorActionPreference = "Stop"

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

Test-Order "in-stock order is confirmed" 201 '{"customerId":"smoke","lines":[{"sku":"SKU-MOUSE","quantity":1}]}'
Test-Order "too many webcams is rejected" 409 '{"customerId":"smoke","lines":[{"sku":"SKU-WEBCAM","quantity":6}]}'
Test-Order "unknown product is rejected"  409 '{"customerId":"smoke","lines":[{"sku":"SKU-NOPE","quantity":1}]}'
Test-Order "invalid request is refused"   400 '{"customerId":"","lines":[]}'
Write-Host "Smoke test passed. Stop inventory-svc and run it again to see 503 FAILED orders."
