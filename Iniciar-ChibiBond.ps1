[CmdletBinding()]
param([switch]$CuentasPrueba, [switch]$SoloConfigurar)
$ErrorActionPreference = 'Stop'
Set-Location -LiteralPath $PSScriptRoot
function NuevaClaveChibiBond {
    $datos = New-Object byte[] 24
    $generador = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    try { $generador.GetBytes($datos) } finally { $generador.Dispose() }
    return [BitConverter]::ToString($datos).Replace('-', '')
}
if (!(Test-Path -LiteralPath .env)) {
    $contenido = [IO.File]::ReadAllText("$PSScriptRoot\.env.example")
    $contenido = $contenido.Replace('REEMPLAZAR_CON_CLAVE_LOCAL_ALEATORIA', (NuevaClaveChibiBond))
    $contenido = $contenido.Replace('CHIBIBOND_DEMO_PASSWORD=', ('CHIBIBOND_DEMO_PASSWORD=' + (NuevaClaveChibiBond)))
    $archivo = [IO.File]::Open("$PSScriptRoot\.env", 'CreateNew', 'Write')
    try {
        $bytes = [Text.Encoding]::UTF8.GetBytes($contenido)
        $archivo.Write($bytes, 0, $bytes.Length)
    } finally { $archivo.Dispose() }
    Write-Host 'Se creo .env con claves locales privadas.'
}
$valores = @{}
foreach ($linea in Get-Content -LiteralPath .env -Encoding UTF8) {
    if ($linea -match '^(CHIBIBOND_[A-Z0-9_]+)=(.*)$') {
        $valores[$Matches[1]] = $Matches[2]
    }
}
if ($valores.CHIBIBOND_DB_URL -ne 'jdbc:postgresql://localhost:5432/chibibond' -or
    $valores.CHIBIBOND_DB_USERNAME -ne 'postgres' -or
    !$valores.CHIBIBOND_DB_PASSWORD -or $valores.CHIBIBOND_DB_PASSWORD -like 'REEMPLAZAR*') {
    throw 'Revisa .env con .env.example. El inicio automatico requiere la base local chibibond y una clave privada.'
}
if ($CuentasPrueba) {
    if ($valores.CHIBIBOND_DEMO_PASSWORD.Length -lt 16) { throw 'Configura CHIBIBOND_DEMO_PASSWORD en .env (16 a 72 bytes).' }
    $valores.CHIBIBOND_DEMO_HABILITADO = 'true'
    $valores.CHIBIBOND_CODIGO_DEMO = 'true'
}
if ($SoloConfigurar) { return }
foreach ($programa in 'java','mvn','docker') { Get-Command $programa -ErrorAction Stop | Out-Null }
$valores.SERVER_ADDRESS = '127.0.0.1'
$anteriores = @{}
try {
    foreach ($nombre in $valores.Keys) {
        $anteriores[$nombre] = [Environment]::GetEnvironmentVariable($nombre, 'Process')
        [Environment]::SetEnvironmentVariable($nombre, $valores[$nombre], 'Process')
    }
    docker compose up -d --wait postgres
    if ($LASTEXITCODE -ne 0) { throw 'Revisa Docker Desktop, el puerto 5432 y docker compose logs postgres. Conserva el volumen.' }
    Write-Host 'ChibiBond estara disponible en http://127.0.0.1:8080 al terminar el arranque.'
    mvn spring-boot:run
    if ($LASTEXITCODE -ne 0) { throw 'Revisa el mensaje de Maven.' }
} finally {
    foreach ($nombre in $anteriores.Keys) {
        [Environment]::SetEnvironmentVariable($nombre, $anteriores[$nombre], 'Process')
    }
}
