$root = Split-Path -Parent $PSScriptRoot
$worker = Join-Path $root 'cloudflare\worker'
$fw = Join-Path $root 'esp32\firmware'
$secrets = Join-Path $fw 'src\secrets.h'
$utf8 = New-Object System.Text.UTF8Encoding($false)

function Step($t) { Write-Host "`n=== $t ===" -ForegroundColor Cyan }
function Check($t) { if ($LASTEXITCODE -ne 0) { Write-Host "FAILED: $t" -ForegroundColor Red; exit 1 } }
function Refresh { $env:Path = [Environment]::GetEnvironmentVariable('Path','Machine') + ';' + [Environment]::GetEnvironmentVariable('Path','User') }
function Need($cmd, $id) {
  & $cmd --version *> $null
  if ($?) { return }
  winget install -e --id $id --accept-source-agreements --accept-package-agreements
  Refresh
}
function Secret($prompt) {
  $s = Read-Host $prompt -AsSecureString
  (New-Object System.Net.NetworkCredential('', $s)).Password
}
function CStr($s) { $s.Replace('\','\\').Replace('"','\"') }

Step '1/6 Tools (Node.js, Python, PlatformIO)'
Need node OpenJS.NodeJS.LTS
Need python Python.Python.3.12
python -m pip install --upgrade --quiet platformio; Check 'PlatformIO install (close this window and run SETUP.bat again)'

Step '2/6 Cloudflare login'
Set-Location $worker
npm ci; Check 'npm ci'
$who = (npx wrangler whoami 2>&1 | Out-String)
if ($who -match 'not authenticated') { npx wrangler login; Check 'login' }

Step '3/6 Database'
$toml = Join-Path $worker 'wrangler.toml'
$dbs = ((npx wrangler d1 list --json | Out-String) | ConvertFrom-Json)
$db = $dbs | Where-Object { $_.name -eq 'esp32-control-hub' }
if (-not $db) {
  npx wrangler d1 create esp32-control-hub; Check 'create database'
  $db = ((npx wrangler d1 list --json | Out-String) | ConvertFrom-Json) | Where-Object { $_.name -eq 'esp32-control-hub' }
}
if (-not $db) { Write-Host 'Database not found' -ForegroundColor Red; exit 1 }
$t = [IO.File]::ReadAllText($toml) -replace 'database_id = "[^"]*"', ('database_id = "' + $db.uuid + '"')
[IO.File]::WriteAllText($toml, $t, $utf8)
npx wrangler d1 migrations apply esp32-control-hub --remote; Check 'migrations'

Step '4/6 Deploy website'
npx wrangler deploy 2>&1 | Tee-Object -Variable out; Check 'deploy'
$url = [regex]::Match(($out | Out-String), 'https://[\w.-]+\.workers\.dev').Value
if (-not $url) { $url = Read-Host 'Paste your workers.dev URL' }
$list = (npx wrangler secret list 2>&1 | Out-String)
if ($list -notmatch 'AUTH_SECRET') {
  $bytes = New-Object byte[] 32
  [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
  [Convert]::ToBase64String($bytes) | npx wrangler secret put AUTH_SECRET; Check 'AUTH_SECRET'
  Start-Sleep -Seconds 10
}

Step '5/6 Wi-Fi and device'
if (Test-Path $secrets) {
  $t = [IO.File]::ReadAllText($secrets) -replace '#define SERVER_URL ".*"', ('#define SERVER_URL "' + $url + '"')
  [IO.File]::WriteAllText($secrets, $t, $utf8)
  Write-Host 'Using existing secrets.h (delete it to enter new Wi-Fi details)'
} else {
  $ssid = Read-Host 'Wi-Fi name (2.4 GHz only)'
  $wifi = Secret 'Wi-Fi password'
  while ($true) {
    $email = Read-Host 'Email for the website'
    $pass = Secret 'Password for the website (12+ characters)'
    $body = [Text.Encoding]::UTF8.GetBytes((@{ email = $email; password = $pass } | ConvertTo-Json))
    try { $auth = Invoke-RestMethod "$url/api/auth/register" -Method Post -Body $body -ContentType 'application/json'; break } catch {}
    try { $auth = Invoke-RestMethod "$url/api/auth/login" -Method Post -Body $body -ContentType 'application/json'; break } catch {
      Write-Host "Could not sign in: $($_.Exception.Message) - try again" -ForegroundColor Yellow }
  }
  $id = 'esp32-' + [guid]::NewGuid().ToString('N').Substring(0,8)
  $dev = Invoke-RestMethod "$url/api/devices" -Method Post -ContentType 'application/json' -Headers @{ Authorization = "Bearer $($auth.accessToken)" } -Body (@{ id = $id; name = 'My ESP32' } | ConvertTo-Json)
  if (-not $dev.deviceSecret) { Write-Host 'Could not register the device' -ForegroundColor Red; exit 1 }
  $h = @(
    '#pragma once'
    ('#define WIFI_SSID "' + (CStr $ssid) + '"')
    ('#define WIFI_PASSWORD "' + (CStr $wifi) + '"')
    ('#define DEVICE_ID "' + $id + '"')
    ('#define DEVICE_TOKEN "' + $dev.deviceSecret + '"')
    ('#define SERVER_URL "' + $url + '"')
  ) -join "`n"
  [IO.File]::WriteAllText($secrets, "$h`n", $utf8)
}

Step '6/6 Build and upload to ESP32 (plug in the USB cable now)'
Read-Host 'Press Enter when the board is plugged in'
python -m platformio run -d $fw -t upload; Check 'upload (hold the BOOT button while it says Connecting, and check the USB driver CP210x or CH340)'

Write-Host "`nDONE! Website: $url" -ForegroundColor Green
Start-Process $url
