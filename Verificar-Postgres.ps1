$ErrorActionPreference='Stop'
Set-Location $PSScriptRoot
$name='chibibond-ci-'+[guid]::NewGuid().ToString('N')
$env:POSTGRES_PASSWORD=[guid]::NewGuid().ToString('N')
$env:HU19_TEST_DB_PASSWORD=[guid]::NewGuid().ToString('N')
$env:CHIBIBOND_DEMO_PASSWORD=[guid]::NewGuid().ToString('N')
$env:HU19_TEST_DB_USER='chibibond_app'
$env:CHIBIBOND_PRUEBAS_AISLADAS='SI'
function Invoke-ContainerCheck {
  & docker @args
  if($LASTEXITCODE -ne 0){throw 'Error de Docker en el entorno aislado'}
}
Invoke-ContainerCheck run --rm -d --name $name -p 127.0.0.1::5432 -e POSTGRES_PASSWORD -e POSTGRES_DB=hu19_ci -e HU19_TEST_DB_PASSWORD -e CHIBIBOND_PRUEBAS_AISLADAS postgres:16
try {
  $port=((Invoke-ContainerCheck port $name 5432/tcp) -split ':')[-1]
  $env:HU19_TEST_DB_URL="jdbc:postgresql://127.0.0.1:$port/hu19_ci"
  for($i=0;$i -lt 60;$i++){
    docker exec $name pg_isready -h 127.0.0.1 -U postgres -d hu19_ci
    if($LASTEXITCODE -eq 0){break}
    Start-Sleep 1
  }
  Invoke-ContainerCheck exec $name mkdir -p /qa/deploy/azure /qa/src/test/scripts
  Invoke-ContainerCheck cp deploy/azure/sql "${name}:/qa/deploy/azure/"
  Invoke-ContainerCheck cp src/test/scripts/preparar-postgres-ci.sh "${name}:/qa/src/test/scripts/"
  Invoke-ContainerCheck exec $name bash -c 'export PGHOST=127.0.0.1 PGDATABASE=hu19_ci PGUSER=postgres PGPASSWORD=$POSTGRES_PASSWORD && bash /qa/src/test/scripts/preparar-postgres-ci.sh'
  & mvn -B verify -Pe2e *> verificacion-pg.log
  Get-Content verificacion-pg.log -Tail 10
  if($LASTEXITCODE -ne 0){throw 'Revisar verificacion-pg.log'}
} finally { docker stop $name |Out-Null }
