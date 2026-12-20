[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)][ValidatePattern('^[a-zA-Z0-9-]{4,64}$')][string]$Serial,
    [Parameter(Mandatory = $true)][string]$Apk,
    [string]$Adb = 'adb',
    [string]$Aapt = 'aapt',
    [switch]$AllowWiredTestDevice
)
$ErrorActionPreference = 'Stop'
$pkg = 'com.celestiasora.vivian.syntheticqa'
$runner = 'com.celestiasora.vivian.qa.SyntheticUiRunner'
# Never enumerate devices, auto-select USB, grant permissions, wipe data or reboot.
$avd = $Serial -match '^emulator-[0-9]+$'
if (-not $avd -and -not $AllowWiredTestDevice) { throw 'Default is emulator-only. A lab phone must be explicitly opted in by exact serial.' }
if ($avd -and $AllowWiredTestDevice) { throw 'Omit -AllowWiredTestDevice for emulators.' }
$selected = & $Adb -s $Serial get-serialno 2>$null
if ($LASTEXITCODE -ne 0 -or "$selected".Trim() -cne $Serial) { throw 'Serial not an exact match.' }
$state = & $Adb -s $Serial get-state 2>$null
if ($LASTEXITCODE -ne 0 -or "$state".Trim() -ne 'device') { throw 'Specified emulator not available.' }
$hardware = & $Adb -s $Serial shell getprop ro.hardware
if ($LASTEXITCODE -ne 0 -or ($avd -and "$hardware".Trim() -notin 'goldfish','ranchu')) { throw 'Unexpected target hardware.' }
function Get-StableInstall {
    $list = & $Adb -s $Serial shell pm list packages -f --show-versioncode com.celestiasora.vivian
    if ($LASTEXITCODE -ne 0) { throw 'Stable package check failed.' }
    $stable = @($list | Where-Object { $_ -match '=com\.celestiasora\.vivian\s+versionCode:' })
    if ($stable.Count -ne 1) { throw 'Could not identify the existing stable Vivian install; refusing.' }
    return $stable[0].Trim()
}
if ($AllowWiredTestDevice) {
    $model = & $Adb -s $Serial shell getprop ro.product.model
    if ($LASTEXITCODE -ne 0 -or "$model".Trim() -notmatch '^(SM-S901E|SM-A526[A-Z0-9]*)$') { throw 'Not the specified Galaxy lab phone.' }
    $stableBefore = Get-StableInstall
}
$apkPath = (Get-Item -LiteralPath $Apk).FullName
$meta = (& $Aapt dump badging $apkPath 2>$null) -join [Environment]::NewLine
if ($LASTEXITCODE -ne 0 -or $meta -notmatch "(?m)^package: name='com\.celestiasora\.vivian\.syntheticqa'" -or
    $meta -notmatch '(?m)^application-debuggable' -or $meta -match "android.permission.INTERNET" -or
    $meta -match '(?m)^launchable-activity:') { throw 'Refusing a non-synthetic, online-capable or launchable APK.' }
& $Adb -s $Serial install -r -t $apkPath
if ($LASTEXITCODE -ne 0) { throw 'Synthetic APK install failed.' }
# A hard timeout also bounds framework startActivitySync / an actual main-thread hang.
$si = [Diagnostics.ProcessStartInfo]::new()
$si.FileName = (Get-Command $Adb -ErrorAction Stop).Source
$optIn = if ($AllowWiredTestDevice) { '-e allowQaPhone yes' } else { '' }
$si.Arguments = "-s $Serial shell am instrument -w -r $optIn $pkg/$runner"
$si.UseShellExecute = $false; $si.CreateNoWindow = $true
$si.RedirectStandardOutput = $true; $si.RedirectStandardError = $true
$p = [Diagnostics.Process]::Start($si)
try {
    $out = $p.StandardOutput.ReadToEndAsync(); $err = $p.StandardError.ReadToEndAsync()
    if (-not $p.WaitForExit(90000)) {
        $p.Kill()
        & $Adb -s $Serial shell am force-stop $pkg | Out-Null
        throw 'Synthetic instrumentation timed out; stopped only the fixture.'
    }
    $log = $out.Result
    Write-Output $log
    if ($p.ExitCode -ne 0 -or $log -notmatch '(?m)^INSTRUMENTATION_RESULT: result=PASS\s*$' -or
        $log -notmatch '(?m)^INSTRUMENTATION_CODE: -1\s*$') {
        throw "Synthetic UI checks failed. $($err.Result)"
    }
} finally {
    $p.Dispose()
    if ($AllowWiredTestDevice -and (Get-StableInstall) -cne $stableBefore) { throw 'Stable Vivian package path/version changed during the run.' }
}
