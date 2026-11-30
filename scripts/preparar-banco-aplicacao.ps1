param([Parameter(Mandatory=$true)][string]$PostgresBin)
$ErrorActionPreference = 'Stop'
$raizProjeto = Split-Path $PSScriptRoot -Parent
$psqlAplicacao = Join-Path $PostgresBin 'psql.exe'
if (-not $env:PGUSER) { throw 'Configure PGUSER e PGPASSWORD para criar o banco local.' }
$existeAplicacao = & $psqlAplicacao -X -h localhost -p 5432 -d postgres -At -v ON_ERROR_STOP=1 -c "SELECT 1 FROM pg_database WHERE datname = 'dante_squash'"
if ($LASTEXITCODE -ne 0) { throw 'Falha ao consultar PostgreSQL.' }
if ($existeAplicacao -eq '1') { throw 'O banco dante_squash já existe. Nenhum dado foi alterado.' }
& (Join-Path $PostgresBin 'createdb.exe') -h localhost -p 5432 -T template0 -E UTF8 dante_squash
if ($LASTEXITCODE -ne 0) { throw 'Falha ao criar banco da aplicação.' }
& $psqlAplicacao -X -h localhost -p 5432 -d dante_squash -v ON_ERROR_STOP=1 -f (Join-Path $raizProjeto 'database/schema.sql')
if ($LASTEXITCODE -ne 0) { throw 'Falha ao criar esquema; confira o banco antes de repetir.' }
Write-Output 'Banco dante_squash criado. Configure DANTE_DB_URL, DANTE_DB_USER e DANTE_DB_PASSWORD para iniciar a aplicação.'
