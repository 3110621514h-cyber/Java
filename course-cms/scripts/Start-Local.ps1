# Run with PowerShell 7. The lab binds both services to loopback.
param(
    [string]$TomcatHome = $env:CMS_LOCAL_TOMCAT,
    [string]$MysqlHome = $env:CMS_LOCAL_MYSQL,
    [string]$Maven,
    [string]$RuntimeDir = ($env:CMS_LOCAL_RUNTIME ?? (Join-Path $PSScriptRoot '../.runtime')),
    [int]$DatabasePort = 13353,
    [int]$WebPort = 18093,
    [switch]$SkipBuild,
    [switch]$Foreground,
    [switch]$OpenBrowser
)
$ErrorActionPreference = 'Stop'
if (-not $TomcatHome -or -not $MysqlHome -or (-not $SkipBuild -and -not $Maven)) {
    throw 'Specify TomcatHome, MysqlHome and Maven. Maven may be omitted when SkipBuild is used.'
}
$project = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '..')).Path
$runtime = [IO.Path]::GetFullPath($RuntimeDir)
[IO.Directory]::CreateDirectory($runtime) | Out-Null
$mysql = Join-Path $MysqlHome 'bin/mysql.exe'
$mysqld = Join-Path $MysqlHome 'bin/mysqld.exe'
$datadir = Join-Path $runtime 'db'
$secrets = Join-Path $runtime 'local-settings.json'
if (-not (Test-Path -LiteralPath $secrets)) {
    [ordered]@{
        root = [guid]::NewGuid().ToString('N')
        db = [guid]::NewGuid().ToString('N')
    } | ConvertTo-Json | Set-Content -LiteralPath $secrets -Encoding utf8NoBOM
}
$credentials = Get-Content -LiteralPath $secrets -Raw | ConvertFrom-Json
if (-not $credentials.admin) {
    $credentials | Add-Member -NotePropertyName admin -NotePropertyValue ('Aa-' + [guid]::NewGuid().ToString('N'))
    $credentials | ConvertTo-Json | Set-Content -LiteralPath $secrets -Encoding utf8NoBOM
}
if (-not (Test-Path -LiteralPath (Join-Path $datadir 'mysql'))) {
    & $mysqld --no-defaults --initialize-insecure "--basedir=$MysqlHome" "--datadir=$datadir" "--log-error=$runtime/mysql-init.log"
    if ($LASTEXITCODE) { throw 'MySQL initialization failed. See mysql-init.log.' }
}
function Test-Listener([int]$Port) {
    $client = [Net.Sockets.TcpClient]::new()
    try { $client.Connect('127.0.0.1', $Port); return $true }
    catch [Net.Sockets.SocketException] { return $false }
    finally { $client.Dispose() }
}
$mysqlArgs = @('--no-defaults','--host=127.0.0.1',"--port=$DatabasePort",'--default-character-set=utf8mb4','--get-server-public-key','-u','root')
$options = @('--no-defaults', ('"--basedir=' + $MysqlHome + '"'), ('"--datadir=' + $datadir + '"'), "--port=$DatabasePort", '--bind-address=127.0.0.1', '--mysqlx=OFF', ('"--log-error=' + $runtime + '/mysql.log"'))
$marker = Join-Path $runtime 'db-configured'
if (-not (Test-Listener $DatabasePort)) {
    Start-Process -FilePath $mysqld -ArgumentList $options -WindowStyle Hidden | Out-Null
    $deadline = (Get-Date).AddSeconds(25)
    while (-not (Test-Listener $DatabasePort)) {
        if ((Get-Date) -gt $deadline) { throw 'MySQL failed to listen. See mysql.log.' }
        Start-Sleep -Milliseconds 300
    }
}
$env:MYSQL_PWD = $credentials.root
try {
        $needsRootSetup = $false
        if (-not (Test-Path -LiteralPath $marker)) {
        & $mysql @mysqlArgs --execute 'SELECT 1' 2>$null | Out-Null
        $needsRootSetup = $LASTEXITCODE -ne 0
        if ($needsRootSetup) { Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue }
        }
        $connectedDir = & $mysql @mysqlArgs --batch --skip-column-names --execute 'SELECT @@datadir'
        if ($LASTEXITCODE -or -not $connectedDir) { throw 'Failed to verify the local database instance.' }
        $actualDir = [IO.Path]::GetFullPath($connectedDir).TrimEnd([char]92,[char]47)
        $expectedDir = [IO.Path]::GetFullPath($datadir).TrimEnd([char]92,[char]47)
        if ($actualDir -ne $expectedDir) { throw "Database port $DatabasePort belongs to a different instance." }
        $sql = Get-Content -LiteralPath (Join-Path $project 'sql/init.sql') -Raw -Encoding UTF8
        $sql += "`nCREATE USER IF NOT EXISTS 'cms_app'@'localhost' IDENTIFIED BY '$($credentials.db)';`n"
        $sql += "GRANT SELECT, INSERT, UPDATE, DELETE ON course_cms.* TO 'cms_app'@'localhost';`n"
        if ($needsRootSetup) { $sql += "ALTER USER 'root'@'localhost' IDENTIFIED BY '$($credentials.root)';`n" }
        $OutputEncoding = [Text.UTF8Encoding]::new($false)
        $sql | & $mysql @mysqlArgs
        if ($LASTEXITCODE) { throw 'MySQL schema setup failed.' }
        New-Item -ItemType File -Path $marker -Force | Out-Null
} finally {
    Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue
}

$env:CMS_DB_URL = "jdbc:mysql://127.0.0.1:$DatabasePort/course_cms?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia%2FShanghai"
$env:CMS_DB_USER = 'cms_app'
$env:CMS_DB_PASSWORD = $credentials.db
$env:CMS_ADMIN_USER = 'cms_admin'
$env:CMS_ADMIN_PASSWORD = $credentials.admin
if (-not $SkipBuild) {
    Push-Location -LiteralPath $project
    try {
        & $Maven -B package
        if ($LASTEXITCODE) { throw 'Maven package failed.' }
    } finally {
        Pop-Location
    }
}

$base = Join-Path $runtime 'tomcat'
foreach ($dir in 'conf','logs','webapps','work','temp') {
    [IO.Directory]::CreateDirectory((Join-Path $base $dir)) | Out-Null
}
if (Test-Listener $WebPort) {
    $listeners = Get-NetTCPConnection -LocalPort $WebPort -State Listen -ErrorAction SilentlyContinue
    foreach ($conn in $listeners) {
        if ($conn.OwningProcess -le 0) { continue }
        $proc = Get-CimInstance Win32_Process -Filter "ProcessId=$($conn.OwningProcess)" -ErrorAction SilentlyContinue
        if ($proc -and $proc.CommandLine -and $proc.CommandLine.IndexOf($base, [StringComparison]::OrdinalIgnoreCase) -ge 0) {
            Write-Host "Stopping previous CMS Tomcat (PID $($conn.OwningProcess)) on port $WebPort..."
            Stop-Process -Id $conn.OwningProcess -Force -ErrorAction SilentlyContinue
        }
    }
    $stopDeadline = (Get-Date).AddSeconds(8)
    while ((Test-Listener $WebPort) -and ((Get-Date) -lt $stopDeadline)) {
        Start-Sleep -Milliseconds 250
    }
    if (Test-Listener $WebPort) { throw "TCP $WebPort is already in use." }
}
Copy-Item -Path (Join-Path $TomcatHome 'conf/*') -Destination (Join-Path $base 'conf') -Force
$serverXml = Join-Path $base 'conf/server.xml'
$configuration = Get-Content -LiteralPath $serverXml -Raw
$configuration.Replace('port="8005"', 'port="-1"').Replace('port="8080"', "address=`"127.0.0.1`" port=`"$WebPort`"") |
    Set-Content -LiteralPath $serverXml -Encoding utf8NoBOM
Copy-Item -LiteralPath (Join-Path $project 'target/course-cms.war') -Destination (Join-Path $base 'webapps') -Force
$env:CATALINA_HOME = $TomcatHome
$env:CATALINA_BASE = $base
$env:CATALINA_OPTS = '-Dfile.encoding=UTF-8'
$url = "http://127.0.0.1:$WebPort/course-cms/"
$browserJob = $null
if ($OpenBrowser) {
    $browserJob = Start-Job -ArgumentList $url -ScriptBlock {
        param([string]$Url)
        Remove-Item Env:CMS_DB_PASSWORD, Env:CMS_ADMIN_PASSWORD -ErrorAction SilentlyContinue
        $deadline = [DateTime]::UtcNow.AddSeconds(90)
        do {
            try {
                $status = Invoke-RestMethod -Uri ($Url + 'api/status') -NoProxy -TimeoutSec 2 -ErrorAction Stop
                if ($status.code -eq 0) { break }
            } catch {
                $status = $null
            }
            Start-Sleep -Milliseconds 500
        } while ([DateTime]::UtcNow -lt $deadline)
        if ($null -eq $status -or $status.code -ne 0) {
            Write-Warning "CMS did not become ready. Open $Url after startup."
            return
        }
        $edge = @('C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe', 'C:\Program Files\Microsoft\Edge\Application\msedge.exe') |
            Where-Object { Test-Path -LiteralPath $_ } | Select-Object -First 1
        if ($edge) {
            Start-Process -FilePath $edge -ArgumentList $Url
        } else {
            Start-Process -FilePath $Url
        }
    }
}
if ($Foreground) {
    # IDEA's Maven runner captures the servlet container console.
    Write-Host "CMS: http://127.0.0.1:$WebPort/course-cms/"
    Write-Host "Administrator: cms_admin. Initial password is the admin field in $secrets."
    try {
        & (Join-Path $TomcatHome 'bin/catalina.bat') run
    } finally {
        if ($browserJob) { Remove-Job -Job $browserJob -Force }
    }
    exit $LASTEXITCODE
}
Start-Process -FilePath (Join-Path $TomcatHome 'bin/catalina.bat') -ArgumentList 'run' -WindowStyle Hidden `
    -RedirectStandardOutput (Join-Path $base 'logs/stdout.log') -RedirectStandardError (Join-Path $base 'logs/stderr.log') | Out-Null
Write-Host "CMS: http://127.0.0.1:$WebPort/course-cms/"
Write-Host "Administrator: cms_admin. Initial password is the admin field in $secrets."
if ($browserJob) {
    try { Receive-Job -Job $browserJob -Wait }
    finally { Remove-Job -Job $browserJob -Force }
}
