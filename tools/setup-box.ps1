<#
.SYNOPSIS
  Sets up one TV box for the CITG Welcome app (PROJECT_PLAN.md section 11).

.DESCRIPTION
  Before running, on the box: Developer options on, USB debugging and
  Internet Adb (network debugging) on, then restart the box once.

  The script then:
    1. finds the box's adb port (5555 on most boxes, 3222 on the MXQ Pro;
       any other port is found by scanning the box),
    2. connects and waits for you to accept "Allow debugging" on the TV,
       then sets the box's clock: Manila time zone, internet time on, and
       the PC's time copied over (new boxes start at 1 Jan 2020 GMT, and
       with that date the app can't make a secure connection to register),
    3. installs the app,
    4. turns off the box's own launcher, so the app opens at every boot,
    5. lets the app open itself after boot (needed on Android 10+),
    6. optionally makes the app device owner (guest rooms),
    7. opens the app with its hotel ID, so it adds itself to that hotel's
       TV Boxes page in the dashboard.

  Running it again on the same box is safe.

.EXAMPLE
  .\tools\setup-box.ps1 -Ip 192.168.14.7 -HotelId 85

.EXAMPLE
  .\tools\setup-box.ps1 -Ip 192.168.14.7 -Demo

.EXAMPLE
  .\tools\setup-box.ps1 -Ip 192.168.14.7 -HotelId 85 -DeviceOwner
#>
param(
    [Parameter(Mandatory = $true)] [string] $Ip,
    # The hotel the box belongs to: the branch's ID in the dining system
    # (85 = Crown Regency Hotel & Towers). Needed for every box except the demo.
    [int] $HotelId = 0,
    # adb port, if you already know it. Found automatically when left out.
    [int] $Port = 0,
    # Install the demo build (dist\CITG-Welcome-TV-DEMO.apk) instead of the normal one.
    [switch] $Demo,
    # APK to install. Defaults to the normal or demo APK in dist\.
    [string] $Apk = "",
    # Guest rooms: make the app device owner (box must be freshly reset, no Google account).
    [switch] $DeviceOwner,
    # Leave the box's own launcher on.
    [switch] $KeepBoxLauncher
)

$ErrorActionPreference = "Continue"
if (-not $Demo -and $HotelId -le 0) {
    throw "Give the box's hotel ID, e.g. -HotelId 85 for Crown Regency Hotel & Towers."
}
$root = Split-Path -Parent $PSScriptRoot

if ($Demo) {
    $package = "com.citg.welcome.demo"
    if (-not $Apk) { $Apk = Join-Path $root "dist\CITG-Welcome-TV-DEMO.apk" }
} else {
    $package = "com.citg.welcome"
    if (-not $Apk) { $Apk = Join-Path $root "dist\CITG-Welcome-TV-debug.apk" }
}
$activity = "$package/com.citg.welcome.MainActivity"

# ---------------------------------------------------------------- helpers

function Find-Adb {
    $candidates = @()
    if ($env:ANDROID_HOME) { $candidates += Join-Path $env:ANDROID_HOME "platform-tools\adb.exe" }
    if ($env:ANDROID_SDK_ROOT) { $candidates += Join-Path $env:ANDROID_SDK_ROOT "platform-tools\adb.exe" }
    $candidates += "C:\Android\Sdk\platform-tools\adb.exe"
    $candidates += Join-Path $env:LOCALAPPDATA "Android\Sdk\platform-tools\adb.exe"
    foreach ($c in $candidates) { if (Test-Path $c) { return $c } }
    $onPath = Get-Command adb.exe -ErrorAction SilentlyContinue
    if ($onPath) { return $onPath.Source }
    throw "adb.exe not found. Install Android SDK platform-tools or set ANDROID_HOME."
}

# Runs adb and returns its output as text lines (stdout and stderr together).
function Invoke-Adb {
    # Plain $args, so adb flags like -s pass straight through.
    $out = & $script:adb @args 2>&1 | ForEach-Object { "$_" }
    return $out
}

function Write-Step([string] $text) { Write-Host ""; Write-Host "== $text" -ForegroundColor Cyan }
function Write-Ok([string] $text) { Write-Host "   $text" -ForegroundColor Green }
function Write-Warn([string] $text) { Write-Host "   $text" -ForegroundColor Yellow }

# TCP ports on the box that accept a connection.
function Get-OpenPorts([string] $address, [int[]] $ports, [int] $waitMs = 800) {
    $open = @()
    $batchSize = 3000
    for ($i = 0; $i -lt $ports.Count; $i += $batchSize) {
        $batch = @()
        foreach ($p in $ports[$i..([Math]::Min($i + $batchSize, $ports.Count) - 1)]) {
            $c = New-Object System.Net.Sockets.TcpClient
            try { $null = $c.BeginConnect($address, $p, $null, $null) } catch { }
            $batch += , @($p, $c)
        }
        Start-Sleep -Milliseconds $waitMs
        foreach ($b in $batch) {
            if ($b[1].Connected) { $open += $b[0] }
            $b[1].Close()
        }
    }
    return $open
}

# State of one adb target: device, unauthorized, offline, or "" if not listed.
function Get-TargetState([string] $target) {
    foreach ($line in (Invoke-Adb devices)) {
        $parts = $line -split "\s+"
        if ($parts.Count -ge 2 -and $parts[0] -eq $target) { return $parts[1] }
    }
    return ""
}

# Connects to one port; true if adb answers there (authorized or waiting for the prompt).
function Test-AdbPort([string] $address, [int] $p) {
    $target = "${address}:$p"
    $null = Invoke-Adb connect $target
    Start-Sleep -Milliseconds 1500
    $state = Get-TargetState $target
    if ($state -eq "device" -or $state -eq "unauthorized") { return $true }
    $null = Invoke-Adb disconnect $target
    return $false
}

# ---------------------------------------------------------------- 0. checks

$adb = Find-Adb
if (-not (Test-Path $Apk)) { throw "APK not found: $Apk" }
Write-Host "adb:     $adb"
Write-Host "APK:     $Apk"
Write-Host "Package: $package"

Write-Step "Checking the box answers at $Ip"
if (-not (Test-Connection -ComputerName $Ip -Count 2 -Quiet)) {
    throw "No answer from $Ip. Check the IP in the box's Settings > Network, and that the PC is on the same network."
}
Write-Ok "Box is on the network."

# ---------------------------------------------------------------- 1. port

Write-Step "Finding the box's adb port"
if ($Port -eq 0) {
    foreach ($p in 5555, 3222) {
        if ((Get-OpenPorts $Ip @($p)).Count -gt 0 -and (Test-AdbPort $Ip $p)) { $Port = $p; break }
    }
}
if ($Port -eq 0) {
    Write-Host "   Not on 5555 or 3222. Scanning every port on the box (about a minute)..."
    $open = Get-OpenPorts $Ip (1..65535) 1200
    Write-Host "   Open ports: $($open -join ', ')"
    foreach ($p in $open) {
        if ($p -eq 5555 -or $p -eq 3222) { continue }
        if (Test-AdbPort $Ip $p) { $Port = $p; break }
    }
}
if ($Port -eq 0) {
    throw "No adb port found. On the box: turn USB debugging and Internet Adb on, restart the box, then run this again."
}
$target = "${Ip}:$Port"
Write-Ok "adb is on port $Port ($target)."

# ---------------------------------------------------------------- 2. authorize

Write-Step "Connecting"
$null = Invoke-Adb connect $target
$state = Get-TargetState $target
if ($state -ne "device") {
    Write-Warn "Look at the TV: accept 'Allow USB debugging?' (tick 'Always allow from this computer')."
    Write-Warn "No prompt? On the box: Developer options > Revoke USB debugging authorizations,"
    Write-Warn "turn Internet Adb off and on, and keep the Developer options screen open."
    $deadline = (Get-Date).AddSeconds(120)
    $nextRetry = (Get-Date).AddSeconds(20)
    while ((Get-Date) -lt $deadline) {
        Start-Sleep -Seconds 3
        $state = Get-TargetState $target
        if ($state -eq "device") { break }
        if ((Get-Date) -gt $nextRetry) {
            # Reconnecting makes the box show the prompt again.
            $null = Invoke-Adb disconnect $target
            $null = Invoke-Adb connect $target
            $nextRetry = (Get-Date).AddSeconds(20)
        }
    }
}
if ($state -ne "device") { throw "The box did not allow this PC (state: '$state'). Accept the prompt on the TV and run again." }
Write-Ok "Connected and allowed."

$model = (Invoke-Adb -s $target shell getprop ro.product.model) -join ""
$release = (Invoke-Adb -s $target shell getprop ro.build.version.release) -join ""
$sdk = [int]((Invoke-Adb -s $target shell getprop ro.build.version.sdk) -join "").Trim()
$serial = (Invoke-Adb -s $target shell getprop ro.serialno) -join ""
Write-Host "   Box: $model, Settings says Android $release, real API level $sdk, serial $serial"

# ---------------------------------------------------------------- 2b. clock

# New boxes start at 1 Jan 2020, GMT. With that date the server's certificate
# is "not valid yet", so the app can't register (SSLHandshakeException) and
# the box never shows on TV Boxes. The greeting also follows the clock.
Write-Step "Setting the box's clock"
$null = Invoke-Adb -s $target shell settings put global auto_time_zone 0
# Through the alarm service, not setprop: Android then tells running apps
# the zone changed, so no restart is needed.
$null = Invoke-Adb -s $target shell service call alarm 3 s16 Asia/Manila
$zone = ((Invoke-Adb -s $target shell getprop persist.sys.timezone) -join "").Trim()
if ($zone -ne "Asia/Manila") {
    $null = Invoke-Adb -s $target shell setprop persist.sys.timezone Asia/Manila
    Write-Warn "Time zone set the old way: restart the box once after this script (adb -s $target reboot)."
}
$null = Invoke-Adb -s $target shell settings put global auto_time 1
# Copy the PC's clock when the box is more than a minute out.
$boxNow = 0L
[long]::TryParse(((Invoke-Adb -s $target shell date +%s) -join "").Trim(), [ref] $boxNow) | Out-Null
$pcNow = [DateTimeOffset]::Now.ToUnixTimeSeconds()
if ([Math]::Abs($boxNow - $pcNow) -gt 60) {
    $r = (Invoke-Adb -s $target shell service call alarm 2 i64 ([DateTimeOffset]::Now.ToUnixTimeMilliseconds())) -join " "
    if ($r -notmatch "00000001") { Write-Warn "Could not set the time: $r" }
}
$shown = ((Invoke-Adb -s $target shell date) -join "").Trim()
$boxNow = 0L
[long]::TryParse(((Invoke-Adb -s $target shell date +%s) -join "").Trim(), [ref] $boxNow) | Out-Null
if ([Math]::Abs($boxNow - [DateTimeOffset]::Now.ToUnixTimeSeconds()) -le 60 -and $shown -match "\+08") {
    Write-Ok "Box clock: $shown"
} else {
    Write-Warn "Box clock is still wrong: $shown (this PC: $(Get-Date)). Check this PC's own clock, then run again."
    Write-Warn "Until the date is right the app can't register and the box won't show on TV Boxes."
}

# ---------------------------------------------------------------- 3. install

Write-Step "Installing the app"
$result = Invoke-Adb -s $target install -r $Apk
if (-not ($result -match "Success")) { throw "Install failed:`n$($result -join "`n")" }
Write-Ok "Installed."

# ---------------------------------------------------------------- 4. box launcher

Write-Step "Making the app the only home app"
$homes = Invoke-Adb -s $target shell cmd package query-activities -a android.intent.action.MAIN -c android.intent.category.HOME |
    Where-Object { $_ -match "packageName=" } |
    ForEach-Object { ($_ -split "packageName=")[1].Trim() } |
    Sort-Object -Unique
# Settings' FallbackHome only shows for a moment while the box starts.
$others = $homes | Where-Object { $_ -ne $package -and $_ -notmatch "^com\.android\.(tv\.)?settings$" }
if (-not $others) {
    Write-Ok "No other home app is on: the app opens at boot."
} elseif ($KeepBoxLauncher) {
    Write-Warn "Leaving the box launcher on (-KeepBoxLauncher): $($others -join ', ')"
} else {
    foreach ($pkg in $others) {
        $r = Invoke-Adb -s $target shell pm disable-user --user 0 $pkg
        if ($r -match "disabled") { Write-Ok "Turned off $pkg  (undo: adb -s $target shell pm enable $pkg)" }
        else { Write-Warn "Could not turn off ${pkg}: $($r -join ' ')" }
    }
}
# Home is how a guest gets back from YouTube or Netflix. Pick the app as the
# home outright, so a box with both the demo and the real app asks nobody.
$r = Invoke-Adb -s $target shell cmd package set-home-activity "$package/com.citg.welcome.MainActivity"
if ($r -match "Success") { Write-Ok "Home opens the app." }
else { Write-Warn "Could not make the app the home: $($r -join ' '). On the box: press Home, pick the app, then Always." }
if ($KeepBoxLauncher -and $others) { Write-Warn "With the box launcher on, Home may open it instead of the app." }

# ---------------------------------------------------------------- 5. open after boot

Write-Step "Letting the app open itself after boot"
$null = Invoke-Adb -s $target shell appops set $package SYSTEM_ALERT_WINDOW allow
$null = Invoke-Adb -s $target shell appops write-settings
$saw = (Invoke-Adb -s $target shell appops get $package SYSTEM_ALERT_WINDOW) -join " "
if ($saw -match "allow") { Write-Ok "Allowed." }
elseif ($sdk -lt 29) { Write-Warn "Not set ($saw). Android $sdk doesn't need it." }
else { Write-Warn "Not set ($saw). Allow it on the box: Settings > Apps > Special app access > Display over other apps." }

# ---------------------------------------------------------------- 6. device owner

if ($DeviceOwner) {
    Write-Step "Making the app device owner"
    $r = Invoke-Adb -s $target shell dpm set-device-owner "$package/com.citg.welcome.device.AdminReceiver"
    if ($r -match "Success") { Write-Ok "Device owner set." }
    elseif ($r -match "already") { Write-Ok "Already device owner." }
    else { Write-Warn "Not set: $($r -join ' ')"; Write-Warn "The box needs a factory reset with no Google account." }
}

# ---------------------------------------------------------------- 7. open

Write-Step "Opening the app"
if ($HotelId -gt 0) {
    # The app keeps the hotel ID and registers under that hotel.
    $null = Invoke-Adb -s $target shell am start -n $activity --ei hotel_id $HotelId
    Write-Ok "Hotel ID $HotelId given to the app."
} else {
    $null = Invoke-Adb -s $target shell am start -n $activity
}
Write-Ok "Done with the PC part for $model ($serial) at $target."

Write-Host ""
Write-Host "Now on the box:" -ForegroundColor Cyan
Write-Host "  1. In the dashboard's TV Boxes page, find the box by IP $Ip (hotel $HotelId) and pick its room."
Write-Host "  2. Turn off sleep / screen saver in Settings, if the box has them."
Write-Host "  3. Power-cut test: pull the cable, wait 10 s, plug in. The app must come up by itself."
Write-Host "  4. Turn off USB debugging and Internet Adb in Developer options."
Write-Host "  5. Label the box and record: room, serial $serial, IP $Ip, date $(Get-Date -Format yyyy-MM-dd)."
