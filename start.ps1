# Запуск трекера одной командой: находит Java, создаёт базу при первом запуске, собирает и стартует.
param([switch]$NoBrowser)
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot

function Get-JavaMajor($jdk) {
    $release = Join-Path $jdk 'release'
    if ((Test-Path "$jdk\bin\javac.exe") -and (Test-Path $release) -and
        ((Get-Content $release -Raw) -match 'JAVA_VERSION="(\d+)')) { return [int]$Matches[1] }
    return 0
}

# 1. Java 21 или новее
$candidates = @($env:JAVA_HOME) + @(Get-ChildItem "$HOME\.jdks", "$env:ProgramFiles\Java", "$env:ProgramFiles\Eclipse Adoptium" -Directory -ErrorAction SilentlyContinue | ForEach-Object FullName)
$jdk = $candidates | Where-Object { $_ -and (Get-JavaMajor $_) -ge 21 } | Sort-Object { Get-JavaMajor $_ } | Select-Object -First 1
if (-not $jdk) { Write-Host 'Не найдена Java 21 или новее.' -ForegroundColor Red; exit 1 }
$env:JAVA_HOME = $jdk

# 2. Пароль базы остаётся только в этом окне
if (-not $env:TASKTRACKER_DB_PASSWORD) {
    $secure = Read-Host 'Пароль PostgreSQL' -AsSecureString
    $env:TASKTRACKER_DB_PASSWORD = (New-Object Net.NetworkCredential('', $secure)).Password
}

# 3. База данных
$url = if ($env:TASKTRACKER_DB_URL) { $env:TASKTRACKER_DB_URL } else { 'jdbc:postgresql://localhost:5432/tasktracker' }
$user = if ($env:TASKTRACKER_DB_USER) { $env:TASKTRACKER_DB_USER } else { 'postgres' }
$bin = Get-ChildItem "$env:ProgramFiles\PostgreSQL\*\bin\psql.exe" -ErrorAction SilentlyContinue | Sort-Object { [int]$_.Directory.Parent.Name } | Select-Object -Last 1
if ($bin -and $url -match '^jdbc:postgresql://([^:/]+)(?::(\d+))?/(\w+)$') {
    $dbHost = $Matches[1]; $dbPort = if ($Matches[2]) { $Matches[2] } else { '5432' }; $dbName = $Matches[3]
    $env:PGPASSWORD = $env:TASKTRACKER_DB_PASSWORD
    $exists = & $bin.FullName -h $dbHost -p $dbPort -U $user -d postgres -Atc "select 1 from pg_database where datname = '$dbName'"
    if ($LASTEXITCODE -ne 0) { Write-Host 'Не удалось войти в PostgreSQL. Проверьте пароль.' -ForegroundColor Red; exit 1 }
    if ($exists -ne '1') {
        & (Join-Path $bin.DirectoryName 'createdb.exe') -h $dbHost -p $dbPort -U $user $dbName
        if ($LASTEXITCODE -ne 0) { exit 1 }
        Write-Host "Создана база $dbName"
    }
    Remove-Item Env:PGPASSWORD
}

# 4. Сборка, если код новее готового файла
$jar = 'target\task-tracker.jar'
$stamp = 'target\built.txt' # у самого jar дата сборки всегда 1980 год
$newest = Get-ChildItem pom.xml, src\main, frontend\src, frontend\public, frontend\index.html, frontend\package-lock.json -Recurse -File | Sort-Object LastWriteTime | Select-Object -Last 1
if (-not (Test-Path $jar) -or -not (Test-Path $stamp) -or (Get-Item $stamp).LastWriteTime -lt $newest.LastWriteTime) {
    Write-Host 'Собираю приложение, это займёт пару минут...'
    $started = Get-Date
    & .\mvnw.cmd -B -q -DskipTests package
    if ($LASTEXITCODE -ne 0) { Write-Host 'Сборка не удалась.' -ForegroundColor Red; exit 1 }
    Set-Content $stamp 'ok'
    (Get-Item $stamp).LastWriteTime = $started
}

# 5. Запуск
$port = if ($env:PORT) { $env:PORT } else { '8080' }
$site = "http://localhost:$port"
Write-Host "Открываю $site. Остановить: Ctrl+C" -ForegroundColor Green
if (-not $NoBrowser) {
    Start-Job -ArgumentList $site { param($site)
        foreach ($i in 1..60) {
            try { Invoke-WebRequest "$site/actuator/health" -UseBasicParsing | Out-Null; Start-Process $site; break } catch { Start-Sleep 1 }
        }
    } | Out-Null
}
& "$jdk\bin\java.exe" -jar $jar
