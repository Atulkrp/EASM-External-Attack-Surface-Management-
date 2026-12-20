param([switch]$Demo,[switch]$ShowLogin,[switch]$Background)
$ErrorActionPreference='Stop'
Set-Location $PSScriptRoot
$dir=Join-Path ([Environment]::GetFolderPath('LocalApplicationData')) 'EASM-UC4'
$account=Import-Clixml (Join-Path $dir 'mysql3306.xml')
$login=Import-Clixml (Join-Path $dir 'analyst3306.xml')
if($ShowLogin){
    Write-Host 'Local analyst login (keep private)'
    Write-Host $login.UserName
    Write-Host $login.GetNetworkCredential().Password
    return
}
if(!(Test-Path target/EASM.jar)){
    mvn.cmd -B package
    if($LASTEXITCODE){throw 'Maven build failed'}
}
$env:DB_USER=$account.UserName
$env:DB_PASSWORD=$account.GetNetworkCredential().Password
$env:DB_URL='jdbc:mysql://127.0.0.1:3306/easm?serverTimezone=UTC&sslMode=REQUIRED'
$env:EASM_PASSWORD=$login.GetNetworkCredential().Password
$env:SPRING_PROFILES_ACTIVE='local'
$env:PORT='8080'
if($Demo){
    $env:SPRING_PROFILES_ACTIVE='mysql-demo'
    $env:PORT='8081'
    $env:EASM_PASSWORD='Demo-Analyst-42!'
    $env:EASM_INBOX=''
}
$env:SERVER_SERVLET_SESSION_COOKIE_NAME="EASM$env:PORT"
$java=Join-Path $env:JAVA_HOME 'bin\java.exe'
Write-Host "Open http://127.0.0.1:$env:PORT/login.html after startup"
if($Background){
    $p=Start-Process $java -ArgumentList '-jar','target/EASM.jar' -WindowStyle Hidden -PassThru -RedirectStandardOutput "target/easm-$env:PORT.log" -RedirectStandardError "target/easm-$env:PORT.err"
    Write-Host "Started EASM PID $($p.Id)"
} else {& $java -jar target/EASM.jar}


