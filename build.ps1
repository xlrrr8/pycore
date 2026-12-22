$ErrorActionPreference="Stop"
$env:JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"
$env:Path="$env:JAVA_HOME\bin;$env:Path"
$sdk="$HOME\AppData\Local\Android\Sdk"
$bt="$sdk\build-tools\35.0.0"
$jar="$sdk\platforms\android-35\android.jar"
function Assert-Success { if ($LASTEXITCODE) { throw "Build failed: $LASTEXITCODE" } }
$keys="$HOME\.android\pycore"
New-Item -ItemType Directory -Force $keys,build | Out-Null
if (!(Test-Path "$keys\release.p12")) {
    $secret=[guid]::NewGuid().ToString("N")
    ConvertFrom-SecureString (ConvertTo-SecureString $secret -AsPlainText -Force) | Set-Content "$keys\password.dpapi"
    $env:PYCORE_PASS=$secret
    keytool -genkeypair -alias pycore -keyalg RSA -keysize 3072 -validity 10000 -dname "CN=Pycore" -keystore "$keys\release.p12" -storepass:env PYCORE_PASS
    Assert-Success
}
$encrypted=ConvertTo-SecureString (Get-Content "$keys\password.dpapi")
$env:PYCORE_PASS=[Net.NetworkCredential]::new("",$encrypted).Password
python generate.py
Assert-Success
javac -encoding UTF-8 -source 8 -target 8 -classpath $jar -d build src/Main.java src/Rating.java
Assert-Success
$classes=(Get-ChildItem build/com/xlrrr8/pycore/*.class).FullName
& "$bt\d8.bat" --min-api 26 --lib $jar --output build $classes
Assert-Success
& "$bt\aapt.exe" package -f -M AndroidManifest.xml -S res -A assets -A build/generated -I $jar -F build/raw.apk
Assert-Success
Push-Location build
try { & "$bt\aapt.exe" add raw.apk classes.dex; Assert-Success } finally { Pop-Location }
& "$bt\zipalign.exe" -f 4 build/raw.apk build/aligned.apk
Assert-Success
& "$bt\apksigner.bat" sign --ks "$keys\release.p12" --ks-pass env:PYCORE_PASS --out build/Pycore.apk build/aligned.apk
Assert-Success
& "$bt\apksigner.bat" verify --verbose build/Pycore.apk
Assert-Success
