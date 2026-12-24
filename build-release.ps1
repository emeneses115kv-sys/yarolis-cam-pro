$ErrorActionPreference = "Stop"

# --- CONFIGURACIÓN PARA YAROLIS CAM PRO (Windows Local) ---
$AppName = "yarolis-cam-pro"
$PackageName = "com.aistudio.yaroliscampro.vqrmtx"
$KeystorePath = if ($env:KEYSTORE_PATH) { $env:KEYSTORE_PATH } else { Join-Path (Get-Location) "my-upload-key.jks" }
$KeyAlias = "upload"
$DistDir = ".\dist"
$Timestamp = Get-Date -Format "yyyyMMdd_HHmm"

# Solicitar contraseña de forma segura si no está en variables de entorno
if (-not $env:STORE_PASSWORD) {
    $SecurePass = Read-Host "Ingresa la contraseña del keystore" -AsSecureString
    $Bstr = [System.Runtime.InteropServices.Marshal]::SecureStringToBSTR($SecurePass)
    $KeyPass = [System.Runtime.InteropServices.Marshal]::PtrToStringAuto($Bstr)
    [System.Runtime.InteropServices.Marshal]::ZeroFreeBSTR($Bstr)
    $env:STORE_PASSWORD = $KeyPass
} else {
    $KeyPass = $env:STORE_PASSWORD
}

if (-not $env:KEY_PASSWORD) {
    $env:KEY_PASSWORD = $KeyPass
}
$ResolvedKeystore = Resolve-Path -LiteralPath $KeystorePath -ErrorAction SilentlyContinue
$env:KEYSTORE_PATH = if ($ResolvedKeystore) { $ResolvedKeystore.Path } else { $KeystorePath }

Write-Host "=== 1. Verificando firma local (.jks) ===" -ForegroundColor Cyan
if (-not (Test-Path $KeystorePath)) {
    Write-Host "Generando keystore local para firmar el APK..." -ForegroundColor Yellow
    keytool -genkey -v -keystore $KeystorePath -keyalg RSA -keysize 2048 -validity 10000 `
        -alias $KeyAlias -storepass $KeyPass -keypass $KeyPass `
        -dname "CN=Yarolis Cam Pro, OU=Dev, O=Local, L=City, S=State, C=PA"
    $env:KEYSTORE_PATH = (Resolve-Path -LiteralPath $KeystorePath).Path
}

Write-Host "=== 2. Ejecutando pruebas unitarias ===" -ForegroundColor Cyan
.\gradlew.bat testDebugUnitTest

Write-Host "=== 3. Compilando APK de Release ===" -ForegroundColor Cyan
.\gradlew.bat assembleRelease

Write-Host "=== 4. Empaquetando en $DistDir ===" -ForegroundColor Cyan
New-Item -ItemType Directory -Force -Path $DistDir | Out-Null

$RawApk = Get-ChildItem -Path "app\build\outputs\apk\release" -Filter "*.apk" -Recurse | Select-Object -First 1
if (-not $RawApk) { throw "No se encontró el APK compilado." }

$FinalApk = "$DistDir\${AppName}_${Timestamp}_signed.apk"

# Gradle ya firma el APK usando release signingConfig; verificamos con apksigner si está disponible
$SdkPath = $env:ANDROID_HOME
if (-not $SdkPath) { $SdkPath = "$env:LOCALAPPDATA\Android\Sdk" }
$ApkSigner = if (Test-Path "$SdkPath\build-tools") {
    Get-ChildItem -Path "$SdkPath\build-tools" -Filter "apksigner.bat" -Recurse | Sort-Object FullName -Descending | Select-Object -First 1
} else { $null }

Copy-Item $RawApk.FullName -Destination $FinalApk -Force
if ($ApkSigner) {
    & $ApkSigner.FullName verify --print-certs $FinalApk
    Write-Host "APK firmado y verificado: $FinalApk" -ForegroundColor Green
} else {
    Write-Host "APK generado en: $FinalApk (instala Android SDK build-tools para verificar firma con apksigner)." -ForegroundColor Yellow
}

Write-Host "=== 5. Instalando y abriendo en dispositivo ADB ===" -ForegroundColor Cyan
if (Get-Command adb -ErrorAction SilentlyContinue) {
    $Devices = adb devices | Select-String -Pattern "\tdevice$"
    if ($Devices) {
        adb install -r $FinalApk
        adb shell monkey -p $PackageName -c android.intent.category.LAUNCHER 1 | Out-Null
        Write-Host "App instalada y ejecutándose en tu dispositivo." -ForegroundColor Green
    } else {
        Write-Host "No hay dispositivo conectado por USB/Wi-Fi. Instala manualmente: $FinalApk"
    }
} else {
    Write-Host "ADB no está disponible en PATH. Instala manualmente: $FinalApk"
}
