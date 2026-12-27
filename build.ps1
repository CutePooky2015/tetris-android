# Build script for Tetris Android (no Gradle required).
# Requirements (choose one way):
#   - JDK 17 on PATH or JAVA_HOME set
#   - Android build-tools 34.0.0 (aapt2, zipalign, lib\d8.jar, lib\apksigner.jar)
#   - Android platform android-34 (android.jar)
# You can pass them explicitly:
#   .\build.ps1 -JdkHome <jdk> -BuildToolsDir <build-tools\34.0.0> -AndroidJar <android-34\android.jar>
# Or set env vars: JAVA_HOME, ANDROID_BUILD_TOOLS, ANDROID_PLATFORM_JAR.
# Steps: aapt2 compile -> aapt2 link -> javac -> d8 -> add classes.dex -> zipalign -> apksigner.

param(
    [string]$JdkHome = "",
    [string]$BuildToolsDir = "",
    [string]$AndroidJar = "",
    [string]$VersionName = "1.2.0",
    [int]$VersionCode = 6,
    # Release signing (required for app stores; if omitted, uses the in-repo debug keystore for local testing only)
    # Env fallbacks: RELEASE_KEYSTORE / RELEASE_KEY_ALIAS / RELEASE_STORE_PASS / RELEASE_KEY_PASS
    [string]$KeystorePath = "",
    [string]$KeyAlias = "",
    [string]$KeyPass = "",
    [string]$StorePass = "",
    [switch]$SkipTests
)

$ErrorActionPreference = "Continue"
$Root = $PSScriptRoot
# aapt2 (native Windows exe) cannot open paths with non-ASCII characters.
# If the project path is non-ASCII, stage resources + manifest into an ASCII work dir under %TEMP%.
$AsciiSafe = ($Root -notmatch '[^\x20-\x7E]')
if ($AsciiSafe) { $Work = $Root } else { $Work = Join-Path $env:TEMP "tetris_android_build" }
$Build = Join-Path $Work "build"
$Gen = Join-Path $Build "gen"
$Obj = Join-Path $Build "obj"
$Dex = Join-Path $Build "dex"
$TestObj = Join-Path $Build "testclasses"
$Dist = Join-Path $Root "dist"
$KeystoreDir = Join-Path $Root "keystore"
$Keystore = Join-Path $KeystoreDir "debug.keystore"

function Find-Jdk {
    if ($JdkHome -and (Test-Path (Join-Path $JdkHome "bin\javac.exe"))) { return $JdkHome }
    if ($env:JAVA_HOME -and (Test-Path (Join-Path $env:JAVA_HOME "bin\javac.exe"))) { return $env:JAVA_HOME }
    $cmd = Get-Command javac.exe -ErrorAction SilentlyContinue
    if ($cmd) { return (Split-Path (Split-Path $cmd.Source -Parent) -Parent) }
    $base = Join-Path $env:LOCALAPPDATA "AndroidBuildTools\jdk17"
    if (Test-Path $base) {
        $hit = Get-ChildItem $base -Recurse -File -Filter "javac.exe" -ErrorAction SilentlyContinue |
            Where-Object { $_.Directory.Name -eq "bin" } | Select-Object -First 1
        if ($hit) { return (Split-Path $hit.DirectoryName -Parent) }
    }
    throw "JDK not found. Set JAVA_HOME or pass -JdkHome."
}

function Find-BuildTools {
    if ($BuildToolsDir -and (Test-Path (Join-Path $BuildToolsDir "aapt2.exe"))) { return $BuildToolsDir }
    if ($env:ANDROID_BUILD_TOOLS -and (Test-Path (Join-Path $env:ANDROID_BUILD_TOOLS "aapt2.exe"))) { return $env:ANDROID_BUILD_TOOLS }
    foreach ($sdk in @($env:ANDROID_HOME, $env:ANDROID_SDK_ROOT)) {
        if ($sdk -and (Test-Path (Join-Path $sdk "build-tools"))) {
            $hit = Get-ChildItem (Join-Path $sdk "build-tools") -Directory |
                Where-Object { Test-Path (Join-Path $_.FullName "aapt2.exe") } |
                Sort-Object Name -Descending | Select-Object -First 1
            if ($hit) { return $hit.FullName }
        }
    }
    $base = Join-Path $env:LOCALAPPDATA "AndroidBuildTools\sdk-parts\build-tools-34"
    if (Test-Path $base) {
        $hit = Get-ChildItem $base -Directory | Where-Object { Test-Path (Join-Path $_.FullName "aapt2.exe") } | Select-Object -First 1
        if ($hit) { return $hit.FullName }
    }
    throw "Android build-tools not found. Pass -BuildToolsDir or set ANDROID_BUILD_TOOLS."
}

function Find-AndroidJar {
    if ($AndroidJar -and (Test-Path $AndroidJar)) { return $AndroidJar }
    if ($env:ANDROID_PLATFORM_JAR -and (Test-Path $env:ANDROID_PLATFORM_JAR)) { return $env:ANDROID_PLATFORM_JAR }
    foreach ($sdk in @($env:ANDROID_HOME, $env:ANDROID_SDK_ROOT)) {
        if ($sdk) {
            $p = Join-Path $sdk "platforms\android-34\android.jar"
            if (Test-Path $p) { return $p }
        }
    }
    $base = Join-Path $env:LOCALAPPDATA "AndroidBuildTools\sdk-parts\platform-34"
    if (Test-Path $base) {
        $hit = Get-ChildItem $base -Recurse -File -Filter "android.jar" -ErrorAction SilentlyContinue | Select-Object -First 1
        if ($hit) { return $hit.FullName }
    }
    throw "android.jar (platform 34) not found. Pass -AndroidJar or set ANDROID_PLATFORM_JAR."
}

$Jdk = Find-Jdk
$Bt = Find-BuildTools
$Jar = Find-AndroidJar
$Java = Join-Path $Jdk "bin\java.exe"
$Javac = Join-Path $Jdk "bin\javac.exe"
$Keytool = Join-Path $Jdk "bin\keytool.exe"
$Aapt2 = Join-Path $Bt "aapt2.exe"
$ZipAlign = Join-Path $Bt "zipalign.exe"
$D8Jar = Join-Path $Bt "lib\d8.jar"
$SignerJar = Join-Path $Bt "lib\apksigner.jar"

Write-Host "[env] JDK        : $Jdk"
Write-Host "[env] build-tools: $Bt"
Write-Host "[env] android.jar: $Jar"

foreach ($d in @($Build, $Gen, $Obj, $Dex, $TestObj, $Dist, $KeystoreDir)) {
    New-Item -ItemType Directory -Force -Path $d | Out-Null
}

if (-not $AsciiSafe) {
    $StageRes = Join-Path $Work "res"
    New-Item -ItemType Directory -Force -Path $StageRes | Out-Null
    Copy-Item -Path (Join-Path $Root "res\*") -Destination $StageRes -Recurse -Force
    Copy-Item -LiteralPath (Join-Path $Root "AndroidManifest.xml") -Destination (Join-Path $Work "AndroidManifest.xml") -Force
    Write-Host "[env] ASCII work dir: $Work"
}
$ResSrc = Join-Path $Work "res"
$ManifestSrc = Join-Path $Work "AndroidManifest.xml"

$SrcDir = Join-Path $Root "src\com\pookywu\tetris"
$PureFiles = @("TetrisGame.java", "ElTetris.java", "Quips.java", "HighScores.java", "Layout.java") | ForEach-Object { Join-Path $SrcDir $_ }
$AllSrc = @(Get-ChildItem (Join-Path $Root "src") -Recurse -Filter "*.java" | ForEach-Object { $_.FullName })
$TestSrc = Join-Path $Root "tests\com\pookywu\tetris\LogicTest.java"

# 1) JVM logic tests (pure Java classes, no Android dependencies)
if (-not $SkipTests) {
    Write-Host "[1/8] JVM logic tests ..."
    & $Javac --release 8 -encoding UTF-8 -d $TestObj @PureFiles
    if ($LASTEXITCODE -ne 0) { throw "javac failed for pure logic classes" }
    & $Javac --release 8 -encoding UTF-8 -cp $TestObj -d $TestObj $TestSrc
    if ($LASTEXITCODE -ne 0) { throw "javac failed for LogicTest" }
    & $Java -cp $TestObj com.pookywu.tetris.LogicTest
    if ($LASTEXITCODE -ne 0) { throw "LogicTest failed" }
} else {
    Write-Host "[1/8] JVM logic tests skipped"
}

# 2) aapt2 compile resources
Write-Host "[2/8] aapt2 compile ..."
$ResZip = Join-Path $Build "res.zip"
if (Test-Path $ResZip) { Remove-Item -LiteralPath $ResZip -Force }
& $Aapt2 compile --dir $ResSrc -o $ResZip
if ($LASTEXITCODE -ne 0) { throw "aapt2 compile failed" }

# 3) aapt2 link
Write-Host "[3/8] aapt2 link ..."
$BaseApk = Join-Path $Build "base.apk"
if (Test-Path $BaseApk) { Remove-Item -LiteralPath $BaseApk -Force }
if (Test-Path $Gen) { Get-ChildItem $Gen -Recurse -File | Remove-Item -Force }
& $Aapt2 link -o $BaseApk -I $Jar --manifest $ManifestSrc `
    --java $Gen --min-sdk-version 24 --target-sdk-version 34 `
    --version-code $VersionCode --version-name $VersionName `
    --auto-add-overlay $ResZip
if ($LASTEXITCODE -ne 0) { throw "aapt2 link failed" }

# 4) javac against android.jar
Write-Host "[4/8] javac ..."
if (Test-Path $Obj) { Get-ChildItem $Obj -Recurse -File | Remove-Item -Force }
$GenFiles = @(Get-ChildItem $Gen -Recurse -Filter "*.java" | ForEach-Object { $_.FullName })
$AllJava = $AllSrc + $GenFiles
& $Javac -source 8 -target 8 -Xlint:-options -bootclasspath $Jar -encoding UTF-8 -d $Obj @AllJava
if ($LASTEXITCODE -ne 0) { throw "javac failed" }

# 5) d8 -> classes.dex
Write-Host "[5/8] d8 ..."
Get-ChildItem $Dex -File -ErrorAction SilentlyContinue | Remove-Item -Force
$ClassFiles = @(Get-ChildItem $Obj -Recurse -Filter "*.class" | ForEach-Object { $_.FullName })
& $Java -cp $D8Jar com.android.tools.r8.D8 --release --min-api 24 --lib $Jar --output $Dex @ClassFiles
if ($LASTEXITCODE -ne 0) { throw "d8 failed" }
$DexFile = Join-Path $Dex "classes.dex"
if (-not (Test-Path $DexFile)) { throw "classes.dex not produced" }
Write-Host ("      classes.dex size: {0} bytes" -f (Get-Item $DexFile).Length)

# 6) put classes.dex into the apk
Write-Host "[6/8] add classes.dex ..."
Add-Type -AssemblyName System.IO.Compression.FileSystem
$Unaligned = Join-Path $Build "unaligned.apk"
if (Test-Path $Unaligned) { Remove-Item -LiteralPath $Unaligned -Force }
Copy-Item -LiteralPath $BaseApk -Destination $Unaligned -Force
$zip = [System.IO.Compression.ZipFile]::Open($Unaligned, "Update")
try {
    $existing = $zip.GetEntry("classes.dex")
    if ($existing) { $existing.Delete() }
    [System.IO.Compression.ZipFileExtensions]::CreateEntryFromFile($zip, $DexFile, "classes.dex", "Optimal") | Out-Null
} finally {
    $zip.Dispose()
}

# 7) zipalign
Write-Host "[7/8] zipalign ..."
$Aligned = Join-Path $Build "aligned.apk"
if (Test-Path $Aligned) { Remove-Item -LiteralPath $Aligned -Force }
& $ZipAlign -f 4 $Unaligned $Aligned
if ($LASTEXITCODE -ne 0) { throw "zipalign failed" }

# 8) sign + verify
Write-Host "[8/8] sign + verify ..."
$SignKs = $Keystore
$SignAlias = "androiddebugkey"
$SignStorePass = "android"
$SignKeyPass = "android"
if (-not $KeystorePath -and $env:RELEASE_KEYSTORE) { $KeystorePath = $env:RELEASE_KEYSTORE }
if ($KeystorePath) {
    # release signing: production keystore (for app stores)
    if (-not (Test-Path -LiteralPath $KeystorePath)) { throw "release keystore not found: $KeystorePath" }
    $SignKs = (Resolve-Path -LiteralPath $KeystorePath).Path
    if (-not $KeyAlias) { $KeyAlias = $env:RELEASE_KEY_ALIAS }
    if (-not $StorePass) { $StorePass = $env:RELEASE_STORE_PASS }
    if (-not $KeyPass) { $KeyPass = $env:RELEASE_KEY_PASS }
    if (-not $KeyAlias) { throw "release signing requires -KeyAlias (or RELEASE_KEY_ALIAS)" }
    if (-not $StorePass) { throw "release signing requires -StorePass (or RELEASE_STORE_PASS)" }
    if (-not $KeyPass) { $KeyPass = $StorePass }
    $SignAlias = $KeyAlias
    $SignStorePass = $StorePass
    $SignKeyPass = $KeyPass
    Write-Host "      signing with RELEASE keystore: $SignKs (alias $SignAlias)"
} else {
    # debug signing: NOT for store publishing
    if (-not (Test-Path $Keystore)) {
        & $Keytool -genkeypair -keystore $Keystore -storepass android -alias androiddebugkey `
            -keypass android -keyalg RSA -keysize 2048 -validity 10950 `
            -dname "CN=Tetris Android Debug,O=PookyWu,C=CN" 2>&1 | Out-Null
        if ($LASTEXITCODE -ne 0) { throw "keytool failed" }
        Write-Host "      generated debug keystore: $Keystore"
    }
    Write-Host "      signing with DEBUG keystore (local testing only, NOT for app stores)"
}
$OutApk = Join-Path $Dist ("Tetris-Android-v{0}.apk" -f $VersionName)
if (Test-Path $OutApk) { Remove-Item -LiteralPath $OutApk -Force }
& $Java -jar $SignerJar sign --ks $SignKs --ks-key-alias $SignAlias `
    --ks-pass ("pass:" + $SignStorePass) --key-pass ("pass:" + $SignKeyPass) --out $OutApk $Aligned
if ($LASTEXITCODE -ne 0) { throw "apksigner sign failed" }
& $Java -jar $SignerJar verify --print-certs $OutApk | Select-Object -First 6
if ($LASTEXITCODE -ne 0) { throw "apksigner verify failed" }
& $Aapt2 dump badging $OutApk | Select-Object -First 8
Write-Host ("[done] {0} ({1} bytes)" -f $OutApk, (Get-Item $OutApk).Length)
