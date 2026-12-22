# windows-display.ps1 <width> <height> <scale in percent>
# Gives the screen a resolution and a scale, like the settings of Windows. For machines of GitHub, whose screen has 1024 x 768
# and 100%. Programs that start afterwards use it.
param([int]$Width, [int]$Height, [int]$Scale)
$ErrorActionPreference = 'Stop'
Add-Type -Namespace Win -Name Display -MemberDefinition @'
[DllImport("user32", CharSet = CharSet.Unicode)] public static extern bool EnumDisplaySettingsW(string device, int mode, byte[] settings);
[DllImport("user32", CharSet = CharSet.Unicode)] public static extern int ChangeDisplaySettingsW(byte[] settings, int flags);
[DllImport("user32")] public static extern int GetDisplayConfigBufferSizes(uint flags, out uint paths, out uint modes);
[DllImport("user32")] public static extern int QueryDisplayConfig(uint flags, ref uint paths, byte[] pathArray, ref uint modes, byte[] modeArray, IntPtr topology);
[DllImport("user32")] public static extern int DisplayConfigGetDeviceInfo(byte[] packet);
[DllImport("user32")] public static extern int DisplayConfigSetDeviceInfo(byte[] packet);
'@
function Put([byte[]]$to, [int]$at, [int]$value) { [BitConverter]::GetBytes($value).CopyTo($to, $at) }

# DEVMODEW: its size at 68, which fields count at 72, width at 172, height at 176.
$mode = New-Object byte[] 220
[BitConverter]::GetBytes([int16]220).CopyTo($mode, 68)
if (-not [Win.Display]::EnumDisplaySettingsW([NullString]::Value, -1, $mode)) { throw 'No display' }
Put $mode 72 0x180000
Put $mode 172 $Width
Put $mode 176 $Height
"Resolution ${Width} x ${Height}: result $([Win.Display]::ChangeDisplaySettingsW($mode, 1))"
Start-Sleep 2

# The scale of a screen counts in steps from the one that Windows recommends. The two calls are the ones of its settings.
[uint32]$paths = 0; [uint32]$modes = 0
[void][Win.Display]::GetDisplayConfigBufferSizes(2, [ref]$paths, [ref]$modes)
$pathArray = New-Object byte[] (72 * $paths); $modeArray = New-Object byte[] (64 * $modes)
$result = [Win.Display]::QueryDisplayConfig(2, [ref]$paths, $pathArray, [ref]$modes, $modeArray, [IntPtr]::Zero)
if ($result -ne 0) { throw "QueryDisplayConfig: $result" }
$get = New-Object byte[] 32; Put $get 0 -3; Put $get 4 32; [Array]::Copy($pathArray, 0, $get, 8, 12)
$result = [Win.Display]::DisplayConfigGetDeviceInfo($get)
if ($result -ne 0) { throw "Reading the scale: $result" }
$steps = 100, 125, 150, 175, 200, 225, 250, 300, 350, 400, 450, 500
$least = [BitConverter]::ToInt32($get, 20); $now = [BitConverter]::ToInt32($get, 24); $most = [BitConverter]::ToInt32($get, 28)
"Scale $($steps[$now - $least])%, possible up to $($steps[$most - $least])%"
$step = [Array]::IndexOf($steps, $Scale) + $least
if ($step -gt $most) { throw "This screen cannot have ${Scale}%" }
$set = New-Object byte[] 24; Put $set 0 -4; Put $set 4 24; [Array]::Copy($pathArray, 0, $set, 8, 12); Put $set 20 $step
"Scale ${Scale}%: result $([Win.Display]::DisplayConfigSetDeviceInfo($set))"
Start-Sleep 3
