$ErrorActionPreference='Stop'
Set-Location $PSScriptRoot
$dir=Join-Path ([Environment]::GetFolderPath('LocalApplicationData')) 'EASM-UC4'
New-Item -ItemType Directory -Force -Path $dir | Out-Null
function New-LocalPassword {
    $b=New-Object byte[] 24
    $generator=[Security.Cryptography.RandomNumberGenerator]::Create()
    try {$generator.GetBytes($b)} finally {$generator.Dispose()}
    'Aa1!'+[Convert]::ToBase64String($b)
}
$file=Join-Path $dir 'mysql3306.xml'
if(!(Test-Path $file)){
    $user='easm_'+[guid]::NewGuid().ToString('N').Substring(0,10)
    [pscredential]::new($user,(ConvertTo-SecureString (New-LocalPassword) -AsPlainText -Force)) | Export-Clixml $file
}
$account=Import-Clixml $file
$name=$account.UserName
$pwdLocal=$account.GetNetworkCredential().Password
if($name -notmatch '^easm_[a-f0-9]{10}$' -or $pwdLocal -notmatch '^Aa1![a-zA-Z0-9+/]{32}$'){throw 'Unexpected local account format'}
    $env:MYSQL_PWD=[pscredential]::new('root',(Read-Host 'Local MySQL root password' -AsSecureString)).GetNetworkCredential().Password
try {
    $ddl=Get-Content src/main/resources/schema.sql -Raw
    $sql=@"
CREATE USER IF NOT EXISTS '$name'@'localhost' IDENTIFIED BY '$pwdLocal' REQUIRE SSL;
USE easm;
$ddl
GRANT SELECT, INSERT ON easm.snapshots TO '$name'@'localhost';
GRANT SELECT, INSERT ON easm.demo_snapshots TO '$name'@'localhost';
GRANT SELECT, INSERT ON easm.reviews TO '$name'@'localhost';
"@
    $sql | mysql.exe --no-defaults --host=127.0.0.1 --port=3306 --user=root --ssl-mode=REQUIRED -B
    if($LASTEXITCODE){throw 'Setup failed'}
    $env:MYSQL_PWD=$pwdLocal
    mysql.exe --no-defaults --host=127.0.0.1 --port=3306 --user=$name --ssl-mode=REQUIRED -B easm -e "SELECT VERSION(),DATABASE(),COUNT(*) AS inventory_snapshots FROM snapshots; SHOW SESSION STATUS LIKE 'Ssl_cipher'"
    if($LASTEXITCODE){throw 'Verification failed'}
} finally {Remove-Item Env:MYSQL_PWD}
$login=Join-Path $dir 'analyst3306.xml'
if(!(Test-Path $login)){
    [pscredential]::new('analyst',(ConvertTo-SecureString (New-LocalPassword) -AsPlainText -Force)) | Export-Clixml $login
}

