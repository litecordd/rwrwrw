param([ValidateSet('start','stop')][string]$Action='start')
$ErrorActionPreference='Stop'
$root=Split-Path -Parent $PSScriptRoot
$config=Join-Path $root 'REALLYWORLD.env'
if (-not (Get-Command docker -ErrorAction SilentlyContinue)) { throw 'Install and start Docker Desktop.' }
& docker info *> $null
if ($LASTEXITCODE -ne 0) { throw 'Docker Desktop is not ready.' }
& docker compose version *> $null
if ($LASTEXITCODE -ne 0) { throw 'Docker Compose v2 is required.' }
$settings=@{}
foreach($line in [IO.File]::ReadAllLines($config)) {
 if ($line -match '^([A-Z_]+)=(.*)$') {
  if ($settings.ContainsKey($Matches[1])) { throw 'Duplicate setting in REALLYWORLD.env.' }
  $settings[$Matches[1]]=$Matches[2].Trim()
 }
}
if ($settings['MEMORY_MB'] -notmatch '^\d{1,5}$') { throw 'Invalid MEMORY_MB in REALLYWORLD.env.' }
if ($Action -eq 'start' -and $settings['ACCEPT_EULA'] -ne 'true') { throw 'Read https://www.minecraft.net/eula and set ACCEPT_EULA=true in REALLYWORLD.env if you agree.' }
$env:MCDEV_UID='1000'
$env:MCDEV_GID='1000'
$sha=[Security.Cryptography.SHA256]::Create()
try { $env:MCDEV_PROJECT_KEY=([BitConverter]::ToString($sha.ComputeHash([Text.Encoding]::UTF8.GetBytes($root)))).Replace('-','').Substring(0,12).ToLowerInvariant() }
finally { $sha.Dispose() }
$env:MCDEV_DOCKER_MEMORY=([int]$settings['MEMORY_MB']+2048).ToString()+'m'
$common=@('compose','--project-directory',$root,'--env-file',$config,'-f',(Join-Path $root '.mcdev-compose.yml'))
if ($Action -eq 'start') { & docker @common up --build --abort-on-container-exit --exit-code-from server }
else { & docker @common stop --timeout 180 }
exit $LASTEXITCODE
