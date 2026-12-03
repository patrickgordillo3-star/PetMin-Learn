param(
    [switch]$Build,
    [string]$JavaHome = 'C:/Program Files/Android/Android Studio/jbr'
)
$ErrorActionPreference = 'Stop'
$learnRoot = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..'))
$androidConfig = Join-Path (Split-Path $learnRoot -Parent) 'PetMin/app/google-services.json'
if (-not (Test-Path -LiteralPath $androidConfig)) { throw 'Falta la configuración Firebase local de PetMin.' }
$config = Get-Content -LiteralPath $androidConfig -Raw | ConvertFrom-Json
$client = $config.client | Where-Object { $_.client_info.android_client_info.package_name -eq 'com.tecsup.petmin' } | Select-Object -First 1
if (-not $client -or $config.project_info.project_id -ne 'petmin-eb99b') { throw 'La configuración no corresponde a PetMin.' }
$java = Join-Path $JavaHome 'bin/java.exe'
if (-not (Test-Path -LiteralPath $java)) { throw 'Indica una instalación Java 21 o posterior con -JavaHome.' }
$oldJava = $env:JAVA_HOME
$oldKey = $env:PETMIN_FIREBASE_API_KEY
try {
    $env:JAVA_HOME = $JavaHome
    $env:PETMIN_FIREBASE_API_KEY = $client.api_key[0].current_key
    Push-Location -LiteralPath $learnRoot
    try {
        if ($Build) {
            & mvn package -DskipTests -B -ntp
            if ($LASTEXITCODE -ne 0) { throw 'No se pudo compilar PetMin Learn.' }
        }
        $jar = Join-Path $learnRoot 'target/petmin-learn-0.0.1-SNAPSHOT.jar'
        if (-not (Test-Path -LiteralPath $jar)) { throw 'Ejecuta este script con -Build la primera vez.' }
        Write-Host 'PetMin Learn DEMO: http://localhost:8081/tienda (sin cobros reales).'
        & $java -jar $jar --spring.profiles.active=demo --server.address=127.0.0.1
        if ($LASTEXITCODE -ne 0) { throw 'No se pudo iniciar la demo; revisa el puerto 8081.' }
    } finally { Pop-Location }
} finally {
    $env:JAVA_HOME = $oldJava
    $env:PETMIN_FIREBASE_API_KEY = $oldKey
}
