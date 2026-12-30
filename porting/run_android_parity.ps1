param(
  [Parameter(Mandatory)][string]$Serial,
  [Parameter(Mandatory)][string]$ExpectedModel,
  [ValidateSet('Core','Ppu','Visual','All')][string]$Mode='All',
  [switch]$Emulator,
  [string]$RunId,
  [string]$Adb="$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
)
$ErrorActionPreference='Stop'
$root=(Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$reference=Join-Path $root 'porting\toolcache\windows-reference-build'
if(-not $RunId){
  if($Mode -in 'Ppu','Visual'){throw 'Provide the RunId of a completed Core run for this same device'}
  $RunId=Get-Date -Format 'yyyyMMdd-HHmmss-fff'
}
if($RunId -notmatch '^[A-Za-z0-9_-]{1,80}$'){throw 'Invalid RunId'}
$out=Join-Path $root "porting\toolcache\android-parity-runs\$RunId"
$pkg=if($Emulator){'com.ooc.zelda3hd2d.emulator'}else{'com.ooc.zelda3hd2d'}
$deviceDir="/sdcard/Android/data/$pkg/files"
$cases=Get-Content -LiteralPath (Join-Path $root 'app\src\debug\assets\parity_cases.json') -Raw | ConvertFrom-Json
if($Serial -notmatch '^[A-Za-z0-9_.:-]+$'){throw 'Invalid serial'}
if($Emulator -and $Serial -notlike 'emulator-*'){throw 'Use only the disposable parity emulator'}
if(-not $Emulator -and $Serial -like 'emulator-*'){throw 'Specify actual Thor serial, not emulator'}
if((& $Adb -s $Serial get-state) -ne 'device'){throw 'Requested Android serial not authorized/connected'}
$model=((& $Adb -s $Serial shell getprop ro.product.model)-join '').Trim()
$abi=((& $Adb -s $Serial shell getprop ro.product.cpu.abi)-join '').Trim()
if($model -ne $ExpectedModel){throw "Model mismatch: $model"}
if(($Emulator -and $abi -ne 'x86_64') -or (-not $Emulator -and $abi -ne 'arm64-v8a')){throw "Unexpected ABI: $abi"}
$path=& $Adb -s $Serial shell pm path $pkg
if($LASTEXITCODE -ne 0 -or $path -notmatch '^package:'){throw 'Install the isolated dev APK with matching package first'}
& $Adb -s $Serial shell test -s "$deviceDir/zelda3_assets.dat"
if($LASTEXITCODE -ne 0){throw 'Import the locally owned game file using the dev app before testing'}
$identityPath=Join-Path $out 'device.json'
if(Test-Path -LiteralPath $identityPath){
  if($Mode -in 'Core','All'){throw 'Use a new RunId for a new core run'}
  $prev=Get-Content -LiteralPath $identityPath -Raw|ConvertFrom-Json
  if($prev.serial -ne $Serial -or $prev.model -ne $model -or $prev.abi -ne $abi -or $prev.package -ne $pkg){throw 'Run belongs to another device/build type'}
}else{
  if($Mode -in 'Ppu','Visual'){throw 'Core run identity missing'}
  New-Item -ItemType Directory -Path (Join-Path $out 'saves') -Force|Out-Null
  [pscustomobject]@{serial=$Serial;model=$model;abi=$abi;package=$pkg}|ConvertTo-Json|Set-Content -LiteralPath $identityPath -Encoding utf8
}
Write-Output "Device $model ($abi), package $pkg, mode $Mode, RunId $RunId"
function Invoke-ParityTest([string]$Tag,[string]$ExtraType,[string]$Extra,[string]$Value,[string]$Pattern,[string]$RemoteFile,[string]$LocalFile,[string]$LogName){
  & $Adb -s $Serial shell am force-stop $pkg | Out-Null
  $start=[long](& $Adb -s $Serial shell date +%s)
  & $Adb -s $Serial shell am start -W -n "$pkg/com.dishii.zelda3.GameParityTestActivity" $ExtraType $Extra $Value | Out-Null
  if($LASTEXITCODE){throw "Could not launch $LogName"}
  $match=$null;$new=@()
  for($i=0;$i -lt 180;$i++){
    Start-Sleep -Milliseconds 500
    $new=@(& $Adb -s $Serial logcat -d -v epoch -s "${Tag}:V" '*:S' | Where-Object {$_ -match '^\s*(\d+)\.\d+' -and [long]$Matches[1] -ge $start})
    if($Extra -eq 'case_id'){
      $marker=$new|Select-String -SimpleMatch "CASE $Value"|Select-Object -Last 1
      if($marker){$new=@($new|Select-Object -Skip ($marker.LineNumber-1))}else{$new=@()}
    }
    $match=$new|Where-Object {$_ -match $Pattern}|Select-Object -Last 1
    if($match){break}
    if($new|Where-Object {$_ -match 'Production renderer capabilities unavailable|GL context:'}){break}
  }
  $new|Set-Content -LiteralPath (Join-Path $out "$LogName.log") -Encoding utf8
  if(-not $match){throw "Test $LogName did not finish. Inspect its isolated log; not a pass."}
  & $Adb -s $Serial pull "$deviceDir/$RemoteFile" $LocalFile | Out-Null
  if($LASTEXITCODE -ne 0 -or -not(Test-Path -LiteralPath $LocalFile)){throw "Missing output $LogName"}
  Write-Output "${LogName}: $match"
}
if($Mode -in 'Core','All'){
  foreach($ref in 0..12){$slot=10+$ref;Invoke-ParityTest 'HD2D_CORE' '--ei' 'core_ref' "$ref" "ref=$ref frames=3600 " "saves/save$slot.sav" (Join-Path $out "saves\save$slot.sav") "core-$ref"}
}
if($Mode -in 'Ppu','Visual','All'){
  # Core files must be from this device. Test state equality before rendering.
  $json=Join-Path $out 'comparison.json'
  & python -B (Join-Path $PSScriptRoot 'compare_parity.py') --reference $reference --target $out --output $json
  if($LASTEXITCODE){throw 'Core comparison failed'}
  $report=Get-Content -LiteralPath $json -Raw|ConvertFrom-Json
  if(@($report.core|Where-Object { $_.status -notin 'exact','verified_padding_only'}).Count){throw 'Core states incomplete or genuinely different; diagnose before graphics tests'}
}
if($Mode -in 'Ppu','All'){
  foreach($ref in 0..12){$name=('ppu-ref-{0:D2}.ppm' -f $ref);Invoke-ParityTest 'HD2D_PPU' '--ei' 'ppu_ref' "$ref" "ref=$ref frames=120 " $name (Join-Path $out $name) "ppu-$ref"}
}
if($Mode -in 'Visual','All'){
  if($Emulator){throw 'Do not run production GLES 3.2 visual tests on the known insufficient PC emulator'}
  foreach($c in $cases){$name="parity-$($c.id).ppm";Invoke-ParityTest 'HD2D_PARITY' '--es' 'case_id' $c.id 'drawn=\d+/\d+ module=' $name (Join-Path $out $name) "graphics-$($c.id)"}
}
& $Adb -s $Serial shell am force-stop $pkg|Out-Null
& python -B (Join-Path $PSScriptRoot 'compare_parity.py') --reference $reference --target $out --output (Join-Path $out 'comparison.json')
if($LASTEXITCODE){throw 'Final comparison failed'}
Write-Output 'Review the state equality and frame metrics; no graphics pass on mere file existence.'
