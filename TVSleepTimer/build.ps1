$ErrorActionPreference = "Stop"

$ProjectDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$SdkDir = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { "C:\Android\Sdk" }
$BuildTools = Join-Path $SdkDir "build-tools\34.0.0"
$PlatformJar = Join-Path $SdkDir "platforms\android-34\android.jar"

$Aapt2 = Join-Path $BuildTools "aapt2.exe"
$D8 = Join-Path $BuildTools "d8.bat"
$ZipAlign = Join-Path $BuildTools "zipalign.exe"
$ApkSigner = Join-Path $BuildTools "apksigner.bat"

$SrcMain = Join-Path $ProjectDir "app\src\main"
$Manifest = Join-Path $SrcMain "AndroidManifest.xml"
$ResDir = Join-Path $SrcMain "res"
$JavaDir = Join-Path $SrcMain "java"

$BuildDir = Join-Path $ProjectDir "build"
$CompiledRes = Join-Path $BuildDir "compiled_res"
$GenDir = Join-Path $BuildDir "gen"
$ClassesDir = Join-Path $BuildDir "classes"
$DexDir = Join-Path $BuildDir "dex"
$Keystore = Join-Path $BuildDir "tvsleeptimer.keystore"

$UnsignedApk = Join-Path $BuildDir "TVSleepTimer-unsigned.apk"
$AlignedApk = Join-Path $BuildDir "TVSleepTimer-aligned.apk"
$FinalApk = Join-Path $ProjectDir "TVSleepTimer_v1.apk"

if (Test-Path $BuildDir) { Remove-Item -Recurse -Force $BuildDir }
New-Item -ItemType Directory -Force -Path $CompiledRes, $GenDir, $ClassesDir, $DexDir | Out-Null

Write-Host "[1/6] Compiling resources with aapt2..."
$resFiles = Get-ChildItem -Path $ResDir -Recurse -File
foreach ($f in $resFiles) {
    & $Aapt2 compile $f.FullName -o $CompiledRes
    if ($LASTEXITCODE -ne 0) { throw "aapt2 compile failed on $($f.FullName)" }
}

Write-Host "[2/6] Linking resources and generating R.java..."
$flatFiles = Get-ChildItem -Path $CompiledRes -Filter "*.flat" | ForEach-Object { $_.FullName }
& $Aapt2 link `
    -o $UnsignedApk `
    -I $PlatformJar `
    --manifest $Manifest `
    --java $GenDir `
    --min-sdk-version 21 `
    --target-sdk-version 34 `
    --auto-add-overlay `
    @flatFiles
if ($LASTEXITCODE -ne 0) { throw "aapt2 link failed" }

Write-Host "[3/6] Compiling Java sources..."
$javaFiles = @(Get-ChildItem -Path $JavaDir -Recurse -Filter "*.java" | ForEach-Object { $_.FullName })
$javaFiles += @(Get-ChildItem -Path $GenDir -Recurse -Filter "*.java" | ForEach-Object { $_.FullName })
& javac -source 1.8 -target 1.8 -encoding UTF-8 -classpath $PlatformJar -d $ClassesDir @javaFiles
if ($LASTEXITCODE -ne 0) { throw "javac failed" }

Write-Host "[4/6] Converting bytecode to DEX with d8..."
$classFiles = Get-ChildItem -Path $ClassesDir -Recurse -Filter "*.class" | ForEach-Object { $_.FullName }
& $D8 --min-api 21 --lib $PlatformJar --output $DexDir @classFiles
if ($LASTEXITCODE -ne 0) { throw "d8 failed" }

Write-Host "[5/6] Packaging classes.dex into APK and zipaligning..."
Add-Type -AssemblyName System.IO.Compression
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [System.IO.Compression.ZipFile]::Open($UnsignedApk, [System.IO.Compression.ZipArchiveMode]::Update)
try {
    $dexFiles = Get-ChildItem -Path $DexDir -Filter "*.dex"
    foreach ($dex in $dexFiles) {
        $existing = $zip.GetEntry($dex.Name)
        if ($existing) { $existing.Delete() }
        [System.IO.Compression.ZipFileExtensions]::CreateEntryFromFile($zip, $dex.FullName, $dex.Name, [System.IO.Compression.CompressionLevel]::Optimal) | Out-Null
    }
} finally {
    $zip.Dispose()
}

& $ZipAlign -f -p 4 $UnsignedApk $AlignedApk
if ($LASTEXITCODE -ne 0) { throw "zipalign failed" }

Write-Host "[6/6] Signing and verifying APK..."
$prevEap = $ErrorActionPreference
$ErrorActionPreference = "Continue"
& keytool -genkeypair `
    -keystore $Keystore `
    -storepass android `
    -keypass android `
    -alias tvsleeptimer `
    -keyalg RSA `
    -keysize 2048 `
    -validity 10000 `
    -dname "CN=TVSleepTimer, OU=TV, O=TVSleepTimer, L=RU, S=RU, C=RU" 2>&1 | Out-Null
$ktExit = $LASTEXITCODE
$ErrorActionPreference = $prevEap
if ($ktExit -ne 0) { throw "keytool failed" }

& $ApkSigner sign `
    --ks $Keystore `
    --ks-pass pass:android `
    --key-pass pass:android `
    --ks-key-alias tvsleeptimer `
    --v1-signing-enabled true `
    --v2-signing-enabled true `
    --v3-signing-enabled true `
    --out $FinalApk `
    $AlignedApk
if ($LASTEXITCODE -ne 0) { throw "apksigner sign failed" }

& $ApkSigner verify --verbose $FinalApk
if ($LASTEXITCODE -ne 0) { throw "apksigner verify failed" }

Write-Host "SUCCESS: Built and verified $FinalApk"
Get-Item $FinalApk | Select-Object Name, Length, FullName
