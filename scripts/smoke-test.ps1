# MES smoke test (Windows PowerShell 5.1 compatible; ASCII only).
# Prerequisite: MES app is running on http://127.0.0.1:8082 and the mes database is initialized.
$ErrorActionPreference = 'Stop'
$script:Failed = 0

function Invoke-Json {
    param([string]$Method, [string]$Path, $Body = $null, [hashtable]$Headers = @{})
    $params = @{ Uri = $script:Base + $Path; Method = $Method; UseBasicParsing = $true }
    if ($null -ne $Body) {
        $params.ContentType = 'application/json; charset=utf-8'
        $params.Body = [Text.Encoding]::UTF8.GetBytes(($Body | ConvertTo-Json -Depth 10))
    }
    if ($Headers.Count -gt 0) { $params.Headers = $Headers }
    $r = Invoke-WebRequest @params
    $text = [Text.Encoding]::UTF8.GetString($r.RawContentStream.ToArray())
    return ($text | ConvertFrom-Json)
}

function Invoke-Soap {
    param([string]$Path, [string]$Xml)
    $r = Invoke-WebRequest -Uri ($script:Base + $Path) -Method Post -UseBasicParsing `
        -ContentType 'text/xml; charset=utf-8' -Body ([Text.Encoding]::UTF8.GetBytes($Xml))
    return [Text.Encoding]::UTF8.GetString($r.RawContentStream.ToArray())
}

function Check {
    param([string]$Name, [bool]$Ok, [string]$Detail = '')
    if ($Ok) {
        Write-Host ("[PASS] {0} {1}" -f $Name, $Detail)
    } else {
        $script:Failed++
        Write-Host ("[FAIL] {0} {1}" -f $Name, $Detail)
    }
}

function Read-XmlValue {
    param([string]$Xml, [string]$Tag)
    $m = [regex]::Match($Xml, "<$Tag>(.*?)</$Tag>")
    if (-not $m.Success) { return '' }
    return [System.Net.WebUtility]::HtmlDecode($m.Groups[1].Value)
}

$script:Base = 'http://127.0.0.1:8082'
$h = @{ 'X-Operator' = 'smoke-test' }
$ts = [DateTimeOffset]::UtcNow.ToUnixTimeSeconds()

# 1. base data
$p = Invoke-Json 'GET' '/api/products'
Check 'products' ($p.code -eq 200 -and $p.data.total -ge 2) ("total={0}" -f $p.data.total)
$eq = Invoke-Json 'GET' '/api/equipments'
Check 'equipments' ($eq.code -eq 200 -and $eq.data.total -ge 1) ("total={0}" -f $eq.data.total)

# 2. create work order
$woBody = @{
    productId = 1; planQty = 100; priority = 1
    processes = @(
        @{ processName = 'Cut'; workstation = 'WS1'; planQty = 100 },
        @{ processName = 'Machine'; workstation = 'WS1'; planQty = 100 },
        @{ processName = 'Assemble'; workstation = 'WS2'; planQty = 100 }
    )
}
$created = Invoke-Json 'POST' '/api/work-orders' $woBody $h
$orderId = $created.data.id
$orderNo = $created.data.orderNo
Check 'create work order' ($created.code -eq 200 -and $orderId -gt 0) ("id={0} orderNo={1}" -f $orderId, $orderNo)

$detail = Invoke-Json 'GET' ("/api/work-orders/{0}" -f $orderId)
$processes = $detail.data.processes
Check 'work order has 3 processes' ($processes.Count -eq 3) ("count={0}" -f $processes.Count)
$p1 = ($processes | Where-Object { $_.seqNo -eq 1 }).id
$p2 = ($processes | Where-Object { $_.seqNo -eq 2 }).id
$p3 = ($processes | Where-Object { $_.seqNo -eq 3 }).id

$rel = Invoke-Json 'POST' ("/api/work-orders/{0}/release" -f $orderId) $null $h
Check 'release work order' ($rel.code -eq 200)

# 3. first report on process 1
$r1Body = @{ reportNo = "SMOKE-$ts-R1"; workOrderId = $orderId; processId = $p1; totalQty = 60; goodQty = 58; defectQty = 2; workHours = 1.5 }
$r1 = Invoke-Json 'POST' '/api/reports' $r1Body $h
Check 'report process1 60' ($r1.code -eq 200 -and $r1.data.processCompletedQty -eq 60 -and $r1.data.processStatus -eq 1 -and $r1.data.workOrderStatus -eq 2) ("status={0} processStatus={1}" -f $r1.data.workOrderStatus, $r1.data.processStatus)

# duplicate report (idempotency)
$dup = Invoke-Json 'POST' '/api/reports' $r1Body $h
Check 'duplicate report blocked' ($dup.code -eq 409) ("code={0}" -f $dup.code)
$detail2 = Invoke-Json 'GET' ("/api/work-orders/{0}" -f $orderId)
$p1AfterDup = ($detail2.data.processes | Where-Object { $_.id -eq $p1 }).completedQty
Check 'duplicate did not double count' ($p1AfterDup -eq 60) ("completed={0}" -f $p1AfterDup)

# 4. sequence check: process 2 cannot exceed process 1
$seqBody = @{ reportNo = "SMOKE-$ts-R2"; workOrderId = $orderId; processId = $p2; totalQty = 70; goodQty = 70; defectQty = 0 }
$seq = Invoke-Json 'POST' '/api/reports' $seqBody $h
Check 'sequence check blocks process2' ($seq.code -eq 400) ("code={0} msg={1}" -f $seq.code, $seq.message)

# 5. complete process 1
$r3 = Invoke-Json 'POST' '/api/reports' @{ reportNo = "SMOKE-$ts-R3"; workOrderId = $orderId; processId = $p1; totalQty = 40; goodQty = 40; defectQty = 0 } $h
Check 'complete process1' ($r3.code -eq 200 -and $r3.data.processStatus -eq 2) ("processStatus={0}" -f $r3.data.processStatus)

# 6. over-report on process 1 (already complete)
$over = Invoke-Json 'POST' '/api/reports' @{ reportNo = "SMOKE-$ts-R4"; workOrderId = $orderId; processId = $p1; totalQty = 10; goodQty = 10; defectQty = 0 } $h
Check 'over-report blocked' ($over.code -eq 400) ("code={0} msg={1}" -f $over.code, $over.message)

# 7. process 2: 60 then 40
$r5 = Invoke-Json 'POST' '/api/reports' @{ reportNo = "SMOKE-$ts-R5"; workOrderId = $orderId; processId = $p2; totalQty = 60; goodQty = 60; defectQty = 0 } $h
Check 'report process2 60' ($r5.code -eq 200 -and $r5.data.processStatus -eq 1) ("processStatus={0}" -f $r5.data.processStatus)
$r6 = Invoke-Json 'POST' '/api/reports' @{ reportNo = "SMOKE-$ts-R6"; workOrderId = $orderId; processId = $p2; totalQty = 40; goodQty = 38; defectQty = 2 } $h
Check 'complete process2' ($r6.code -eq 200 -and $r6.data.processStatus -eq 2) ("processStatus={0}" -f $r6.data.processStatus)

# 8. final process completes the work order
$r7 = Invoke-Json 'POST' '/api/reports' @{ reportNo = "SMOKE-$ts-R7"; workOrderId = $orderId; processId = $p3; totalQty = 100; goodQty = 99; defectQty = 1 } $h
Check 'complete final process' ($r7.code -eq 200 -and $r7.data.processStatus -eq 2 -and $r7.data.workOrderStatus -eq 3 -and $r7.data.workOrderCompletedQty -eq 100) ("orderStatus={0} completed={1}" -f $r7.data.workOrderStatus, $r7.data.workOrderCompletedQty)

$close = Invoke-Json 'POST' ("/api/work-orders/{0}/close" -f $orderId) $null $h
Check 'close work order' ($close.code -eq 200)
$detail3 = Invoke-Json 'GET' ("/api/work-orders/{0}" -f $orderId)
Check 'work order closed' ($detail3.data.order.status -eq 4) ("status={0}" -f $detail3.data.order.status)
$afterClose = Invoke-Json 'POST' '/api/reports' @{ reportNo = "SMOKE-$ts-R8"; workOrderId = $orderId; processId = $p3; totalQty = 1; goodQty = 1; defectQty = 0 } $h
Check 'report after close blocked' ($afterClose.code -eq 400) ("code={0}" -f $afterClose.code)

# 9. stats
$daily = Invoke-Json 'GET' '/api/stats/daily'
Check 'daily stats' ($daily.code -eq 200 -and $daily.data.Count -ge 1) ("rows={0}" -f $daily.data.Count)

# 10. SOAP
$wsdl = Invoke-WebRequest ($script:Base + '/ws/work-order?wsdl') -UseBasicParsing
Check 'work-order WSDL' ($wsdl.StatusCode -eq 200)
$envelope = @"
<?xml version="1.0" encoding="UTF-8"?>
<soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/" xmlns:mes="http://mes.example.com/ws">
  <soapenv:Header/>
  <soapenv:Body><mes:queryWorkOrder><orderNo>$orderNo</orderNo></mes:queryWorkOrder></soapenv:Body>
</soapenv:Envelope>
"@
$soapMsg = Invoke-Soap '/ws/work-order' $envelope
$q = Read-XmlValue $soapMsg 'return'
Check 'SOAP queryWorkOrder' ($q -match [regex]::Escape($orderNo) -and $q -match '\|4\|') ("return={0}" -f $q)

$erpOrderNo = "ERP-SOAP-$ts"
$envelope2 = @"
<?xml version="1.0" encoding="UTF-8"?>
<soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/" xmlns:mes="http://mes.example.com/ws">
  <soapenv:Header/>
  <soapenv:Body><mes:syncWorkOrder><orderNo>$erpOrderNo</orderNo><productCode>P001</productCode><planQty>20</planQty><processNames>Cut,Machine</processNames></mes:syncWorkOrder></soapenv:Body>
</soapenv:Envelope>
"@
$soapMsg2 = Invoke-Soap '/ws/work-order' $envelope2
$s = Read-XmlValue $soapMsg2 'return'
Check 'SOAP syncWorkOrder' ($s -eq ("OK:" + $erpOrderNo)) ("return={0}" -f $s)

if ($script:Failed -gt 0) {
    Write-Host ("SMOKE TEST FAILED: {0} failure(s)" -f $script:Failed)
    exit 1
}
Write-Host 'SMOKE TEST PASSED'
exit 0
