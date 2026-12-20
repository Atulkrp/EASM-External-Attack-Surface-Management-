$ErrorActionPreference='Stop'
if($schema -ne 'easm_verify'){throw 'Test schema required'}
$env:EASM_INBOX=''
$base='http://127.0.0.1:19174'
$serverArgs=@('-jar','target/EASM.jar','--server.port=19174','--easm.scope=example.test','--easm.inbox=')
$proc=Start-Process $java -ArgumentList $serverArgs -WindowStyle Hidden -PassThru -RedirectStandardOutput 'target/mysql-test.log'
try {
    for($i=0;$i -lt 80;$i++){
        if($proc.HasExited){throw 'Application stopped. Check target/mysql-test.log'}
        if(Select-String -Path target/mysql-test.log -SimpleMatch 'Started Easm' -Quiet){break}
        Start-Sleep -Seconds 1
    }
    $token=Invoke-RestMethod "$base/token" -SessionVariable session
    $login=@{username='analyst';password=$env:EASM_PASSWORD;_csrf=$token.token}
    Invoke-RestMethod "$base/login" -Method Post -WebSession $session -Body $login | Out-Null
    $token=Invoke-RestMethod "$base/token" -WebSession $session
    $headers=@{'X-CSRF-TOKEN'=$token.token}
    $assets=Get-Content src/main/resources/static/sample.json -Encoding UTF8 -Raw | ConvertFrom-Json
    $payload=@{source='Isolated verification';approvalReference='TEST-ONLY';collectedAt=[DateTime]::UtcNow.ToString('o');assets=@($assets | ForEach-Object {$_})} | ConvertTo-Json -Depth 5
    $argsPost=@{Uri="$base/api/snapshot";Method='Post';WebSession=$session;Headers=$headers;ContentType='application/json;charset=utf-8'}
    foreach($bad in @($payload.Replace('example.test','outside.test'),$payload.Replace('TEST-ONLY',''))){
        try {Invoke-RestMethod @argsPost -Body $bad; throw 'Invalid import accepted'} catch {
            if([int]$_.Exception.Response.StatusCode -ne 400){throw}
        }
    }
    Invoke-RestMethod @argsPost -Body $payload
    $before=Invoke-RestMethod "$base/api/overview" -WebSession $session
    Invoke-RestMethod @argsPost -Body $payload
    $result=Invoke-RestMethod "$base/api/overview" -WebSession $session
    if($before.history[0].sid -ne $result.history[0].sid -or $result.demo -ne $false -or $result.assets.Count -ne 2 -or $result.provenance.approvalReference -ne 'TEST-ONLY'){throw 'MySQL round trip failed'}
    Write-Output 'PASS: authenticated import, scope, metadata and MySQL readback'
} finally {if(!$proc.HasExited){$proc.Kill()}}

