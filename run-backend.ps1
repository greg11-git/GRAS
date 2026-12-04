param(
    [string]$DatabaseUrl = 'jdbc:mysql://127.0.0.1:3306/gras',
    [string]$DatabaseUsername = 'root'
)

$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
$passwordPointer = [IntPtr]::Zero
$random = $null
$backendExitCode = 0

try {
    if (-not (Get-Command java.exe -ErrorAction SilentlyContinue)) {
        throw 'Java 17 ou une version compatible est introuvable dans PATH.'
    }
    if (-not (Test-Path -LiteralPath (Join-Path $projectRoot 'mvnw.cmd'))) {
        throw 'mvnw.cmd est introuvable. Lance ce script depuis le dépôt GRAS.'
    }

    $securePassword = Read-Host "Mot de passe MySQL du compte $DatabaseUsername (saisie masquée)" -AsSecureString
    $passwordPointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($securePassword)
    $env:GRAS_DB_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($passwordPointer)
    $env:GRAS_DB_URL = $DatabaseUrl
    $env:GRAS_DB_USERNAME = $DatabaseUsername

    $jwtBytes = New-Object byte[] 32
    $random = [Security.Cryptography.RandomNumberGenerator]::Create()
    $random.GetBytes($jwtBytes)
    $env:GRAS_JWT_SECRET = [Convert]::ToBase64String($jwtBytes)
    $env:GRAS_MQTT_ENABLED = 'false'

    Write-Host 'Démarrage de GRAS. Garde cette fenêtre ouverte.'
    Push-Location $projectRoot
    try {
        & (Join-Path $projectRoot 'mvnw.cmd') spring-boot:run
        $backendExitCode = $LASTEXITCODE
    }
    finally {
        Pop-Location
    }
}
finally {
    if ($passwordPointer -ne [IntPtr]::Zero) {
        [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($passwordPointer)
    }
    if ($random) { $random.Dispose() }
    Remove-Item Env:GRAS_DB_PASSWORD -ErrorAction SilentlyContinue
    Remove-Item Env:GRAS_DB_USERNAME -ErrorAction SilentlyContinue
    Remove-Item Env:GRAS_DB_URL -ErrorAction SilentlyContinue
    Remove-Item Env:GRAS_JWT_SECRET -ErrorAction SilentlyContinue
    Remove-Item Env:GRAS_MQTT_ENABLED -ErrorAction SilentlyContinue
}

if ($backendExitCode -ne 0) {
    Write-Host "Le backend s'est arrêté avec le code $backendExitCode. Consulte les messages affichés plus haut." -ForegroundColor Red
}
