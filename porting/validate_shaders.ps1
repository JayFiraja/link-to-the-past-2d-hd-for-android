param([string]$Validator = "")
$ErrorActionPreference='Stop'
Set-Location -LiteralPath (Split-Path -Parent $PSScriptRoot)
if(-not $Validator){
  $Validator=(Get-ChildItem -LiteralPath 'porting/toolcache/glslang-16.7.0' -Recurse -File -Filter glslang.exe | Select-Object -First 1).FullName
}
if(-not $Validator -or -not (Test-Path -LiteralPath $Validator)){throw "Provide official Khronos glslang executable"}
$vswhere="C:\Program Files (x86)\Microsoft Visual Studio\Installer\vswhere.exe"
$vs=& $vswhere -latest -products '*' -requires Microsoft.VisualStudio.Component.VC.Tools.x86.x64 -property installationPath
if(-not $vs){throw "Visual Studio C++ toolchain required"}
& (Join-Path $vs 'Common7\Tools\Launch-VsDevShell.ps1') -SkipAutomaticLocation -Arch amd64 -HostArch amd64
Set-Location -LiteralPath (Split-Path -Parent $PSScriptRoot)
$out=Join-Path (Get-Location).Path 'porting/shader-test-out'
New-Item -Path $out -ItemType Directory -Force|Out-Null
& cl.exe /nologo /std:c++17 /EHsc /Iapp/jni/src "/Fo$out\shader_source_test.obj" "/Fe$out\shader_source_test.exe" porting/shader_source_test.cpp
if($LASTEXITCODE -ne 0){throw "Shader adapter unit test build failed"}
& "$out\shader_source_test.exe"
if($LASTEXITCODE -ne 0){throw "Shader adapter unit test failed"}
$clangcl="$HOME\AppData\Local\Android\Sdk\ndk\27.2.12479018\toolchains\llvm\prebuilt\windows-x86_64\bin\clang-cl.exe"
& $clangcl --target=x86_64-pc-windows-msvc /D_ALLOW_COMPILER_AND_STL_VERSION_MISMATCH /nologo /std:c++17 /EHsc /c /Iapp/jni/src "/Fo$out\dump_shaders.obj" porting/dump_shaders.cpp
if($LASTEXITCODE -ne 0){throw "Shader dump object build failed"}
& link.exe /NOLOGO "/OUT:$out\dump_shaders.exe" "$out\dump_shaders.obj"
if($LASTEXITCODE -ne 0){throw "Shader dump link failed"}
& "$out\dump_shaders.exe" "$out"
if($LASTEXITCODE -ne 0){throw "Shader dump failed"}
$failed=0
foreach($api in 'desktop','gles'){
  $dir=Join-Path $out $api
  $fragments=Get-ChildItem -LiteralPath $dir -Filter *.frag
  foreach($fs in $fragments){
    $vertName=if($fs.BaseName -in 'shadow','scene','cloak','shade','rain','mote','sheet','fine','relief','gold'){$fs.BaseName+'.vert'}elseif($fs.BaseName -eq 'spark'){'gold.vert'}else{'screen.vert'}
    $vsPath=Join-Path $dir $vertName
    $output=& $Validator -l $vsPath $fs.FullName 2>&1
    if($LASTEXITCODE -ne 0){$failed++; Write-Output ("FAIL "+$api+" "+$fs.Name); $output}
    else{Write-Output ("PASS "+$api+" "+$fs.Name)}
  }
}
$compute=& $Validator -S comp "$out\gles\visibility-reduce.comp" 2>&1
if($LASTEXITCODE -ne 0){$failed++;Write-Output 'FAIL GLES visibility compute';$compute}else{Write-Output 'PASS GLES visibility compute'}
if($failed -gt 0){throw "$failed shader program validations failed"}
