# Build Luot-<version>.apk without Gradle: aapt2 -> javac -> R8 -> zipalign -> apksigner. See README.md.
# Needs JAVA_HOME (JDK 17), ANDROID_HOME (platform android-36, build-tools 36.0.0) and Python 3; run tools/tai.py first.
# -MayAo also packs the x86_64 libraries, for the emulator.
# build.local.ps1 (not in git) may set the two variables for this machine.
param([switch]$MayAo)
$ErrorActionPreference = "Stop"
$proj = $PSScriptRoot
if (Test-Path "$proj\build.local.ps1") { . "$proj\build.local.ps1" }
$jdk = $env:JAVA_HOME; $sdk = $env:ANDROID_HOME
if (-not $jdk -or -not $sdk) { throw "Set JAVA_HOME and ANDROID_HOME first" }
$bt = "$sdk\build-tools\36.0.0"; $aj = "$sdk\platforms\android-36\android.jar"
$env:PATH = "$jdk\bin;$env:PATH"
$b = "$proj\build"
if (Test-Path $b) { Remove-Item -Recurse -Force $b }
New-Item -ItemType Directory -Force "$b\gen", "$b\classes", "$b\dex" | Out-Null
function Test-Step($n) { if ($LASTEXITCODE -ne 0) { throw "$n loi" } }
$ks = "$proj\tua.keystore"; $pw = "$proj\tua.keystore.pass"
if (-not (Test-Path $ks)) {
  [IO.File]::WriteAllText($pw, [guid]::NewGuid().ToString("N"))
  & "$jdk\bin\keytool.exe" -genkeypair -keystore $ks -storetype PKCS12 -alias tua -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Tua" -storepass:file $pw; Test-Step keytool
}
& "$bt\aapt2.exe" compile --dir "$proj\res" -o "$b\res.zip"; Test-Step aapt2-compile
& "$bt\aapt2.exe" link -o "$b\u.apk" --manifest "$proj\AndroidManifest.xml" -I $aj "$b\res.zip" --java "$b\gen" --proguard "$b\keep.pro" --auto-add-overlay; Test-Step aapt2-link
$jars = @(Get-ChildItem "$proj\lib\*.jar" | ForEach-Object FullName)
$src = @(Get-ChildItem "$proj\src", "$b\gen" -Filter *.java -Recurse | ForEach-Object FullName)
& "$jdk\bin\javac.exe" -nowarn -Xlint:none --release 17 -encoding UTF-8 -cp (@($aj) + $jars -join ';') -d "$b\classes" $src; Test-Step javac
$cls = @(Get-ChildItem "$b\classes" -Filter *.class -Recurse | ForEach-Object FullName)
$pro = @(Get-ChildItem "$proj\lib\*.pro" | ForEach-Object { '--pg-conf'; $_.FullName })
& "$jdk\bin\java.exe" -cp "$bt\lib\d8.jar" com.android.tools.r8.R8 --release --min-api 31 --lib $aj --pg-conf "$b\keep.pro" --pg-conf "$proj\giu.pro" $pro --output "$b\dex" $cls $jars; Test-Step r8
& python -c "import zipfile,sys,glob,os`nz=zipfile.ZipFile(sys.argv[1],'a')`nfor f in glob.glob(sys.argv[2]+'/*.dex'): z.write(f,os.path.basename(f),zipfile.ZIP_STORED)`nfor a in sys.argv[4:]:`n for f in glob.glob(sys.argv[3]+'/'+a+'/*.so'): z.write(f,'lib/'+a+'/'+os.path.basename(f),zipfile.ZIP_STORED)`nz.close()" "$b\u.apk" "$b\dex" "$proj\lib\so" @(if ($MayAo) { 'arm64-v8a', 'x86_64' } else { 'arm64-v8a' }); Test-Step dex
& "$bt\zipalign.exe" -f -P 16 4 "$b\u.apk" "$b\a.apk"; Test-Step zipalign
& "$bt\apksigner.bat" sign --ks $ks --ks-pass "file:$pw" --out "$b\Tua.apk" "$b\a.apk"; Test-Step sign
& "$bt\apksigner.bat" verify "$b\Tua.apk"; Test-Step verify
if (-not $MayAo) { Copy-Item "$b\Tua.apk" "$b\Luot-$(([xml](Get-Content "$proj\AndroidManifest.xml")).manifest.versionName).apk" }
"OK $((Get-Item "$b\Tua.apk").Length / 1KB) KB"
