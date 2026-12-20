param([switch]$Check,[switch]$Verify)
$ErrorActionPreference='Stop'
Set-Location $PSScriptRoot
$homeDir=Join-Path ([Environment]::GetFolderPath('LocalApplicationData')) 'EASM-UC4'
$data=Join-Path $homeDir 'mysql'
$secret=Join-Path $homeDir 'account.xml'
$setup=Join-Path $homeDir 'initialize.sql'
$server=(Get-Command mysqld.exe).Source
$port=13316
function New-EasmSecret {
    $bytes=New-Object byte[] 24
    $generator=[Security.Cryptography.RandomNumberGenerator]::Create()
    try { $generator.GetBytes($bytes) } finally { $generator.Dispose() }
    return 'Aa1!'+[Convert]::ToBase64String($bytes)
}
function Test-EasmPort {
    $client=New-Object Net.Sockets.TcpClient
    try { $client.Connect('127.0.0.1',$port); return $true } catch { return $false } finally { $client.Dispose() }
}
if(!(Test-Path $homeDir)){
    if(Test-EasmPort){throw 'Port 13316 occupied'}
    New-Item -Type Directory -Path $homeDir | Out-Null
    $sid=[Security.Principal.WindowsIdentity]::GetCurrent().User.Value
    icacls.exe $homeDir /inheritance:r /grant:r "*$($sid):(OI)(CI)F" | Out-Null
    if($LASTEXITCODE){throw 'Cannot restrict local data directory'}
    $credentials=[pscredential]::new('easm',(ConvertTo-SecureString (New-EasmSecret) -AsPlainText -Force))
    $credentials | Export-Clixml $secret
}
$credentials=Import-Clixml $secret
$env:DB_PASSWORD=$credentials.GetNetworkCredential().Password
$env:DB_USER='easm'
$schema=if($Verify){'easm_verify'}else{'easm'}
$env:DB_URL="jdbc:mysql://127.0.0.1:$port/$schema"+"?serverTimezone=UTC&sslMode=REQUIRED"
$common=@('--no-defaults',('--datadir="'+$data+'"'),('--log-error="'+$homeDir+'\mysql.log"'))
if(!(Test-Path $data)){
    $proc=Start-Process $server -ArgumentList ($common+'--initialize') -WindowStyle Hidden -Wait -PassThru
    if($proc.ExitCode){throw "MySQL initialization failed. See $homeDir\mysql.log"}
}
if(!(Test-EasmPort)){
    $options=$common+@("--port=$port",'--bind-address=127.0.0.1','--mysqlx=OFF','--require-secure-transport=ON','--secure-file-priv=NULL','--innodb-buffer-pool-size=64M')
    if(!(Test-Path "$homeDir\ready")){
        @"
CREATE DATABASE IF NOT EXISTS easm CHARACTER SET utf8mb4;
CREATE DATABASE IF NOT EXISTS easm_verify CHARACTER SET utf8mb4;
CREATE USER IF NOT EXISTS 'easm'@'localhost' IDENTIFIED BY '$env:DB_PASSWORD' REQUIRE SSL;
GRANT SELECT, INSERT, CREATE ON easm.* TO 'easm'@'localhost';
GRANT SELECT, INSERT, CREATE ON easm_verify.* TO 'easm'@'localhost';
"@ | Set-Content -Encoding ascii $setup
        $options+=('--init-file="'+$setup+'"')
    }
    try {
        $proc=Start-Process $server -ArgumentList $options -WindowStyle Hidden -PassThru
        for($i=0;$i -lt 60;$i++){
            if($proc.HasExited){throw "MySQL startup failed. See $homeDir\mysql.log"}
            if(Test-EasmPort){break}
            Start-Sleep -Milliseconds 500
        }
        if(!(Test-EasmPort)){throw 'MySQL startup timed out'}
        Start-Sleep -Seconds 1
    } finally {
        if(Test-Path $setup){Remove-Item -LiteralPath $setup}
    }
}
$env:MYSQL_PWD=$env:DB_PASSWORD
try {
    $actual=& mysql.exe --no-defaults --host=127.0.0.1 --port=13316 --user=easm --ssl-mode=REQUIRED -N -B --raw $schema -e 'SELECT @@datadir'
    Write-Output "MySQL directory [$actual] expected [$data] status $LASTEXITCODE"
    if($LASTEXITCODE -or $actual.TrimEnd('\') -ne $data){throw 'Dedicated database verification failed'}
    & mysql.exe --no-defaults --host=127.0.0.1 --port=13316 --user=easm --ssl-mode=REQUIRED -N -B --raw $schema -e "SELECT VERSION(),DATABASE(),CURRENT_USER(); SHOW SESSION STATUS LIKE 'Ssl_cipher';"
    if($LASTEXITCODE){throw 'Connection failed'}
    if($Check){
        $ddl=Get-Content src/main/resources/schema.sql -Raw
        & mysql.exe --no-defaults --host=127.0.0.1 --port=13316 --user=easm --ssl-mode=REQUIRED -B $schema -e "$ddl SELECT COUNT(*) AS snapshots FROM snapshots;"
        if($LASTEXITCODE){throw "Schema initialization failed"}
    }
    New-Item -ItemType File -Force "$homeDir\ready" | Out-Null
} finally { Remove-Item Env:MYSQL_PWD }
if($Check){return}
if(!(Test-Path target/EASM.jar)){& mvn.cmd package; if($LASTEXITCODE){throw 'Build failed'}}
$env:SPRING_PROFILES_ACTIVE='local'
$env:SPRING_SQL_INIT_MODE='always'
$java=Join-Path $env:JAVA_HOME 'bin\java.exe'
if($Verify){
    $env:EASM_PASSWORD=New-EasmSecret
    & "$PSScriptRoot\verify-local.ps1"
    return
}
$pass=Read-Host 'Choose an analyst password for this run (12+ characters)' -AsSecureString
$env:EASM_PASSWORD=[pscredential]::new('analyst',$pass).GetNetworkCredential().Password
if($env:EASM_PASSWORD.Length -lt 12){throw 'Use at least 12 characters'}
& $java -jar target/EASM.jar




