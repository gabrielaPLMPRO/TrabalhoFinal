param([Parameter(Mandatory=$true)][string]$PostgresBin)
$ErrorActionPreference = 'Stop'
$raizProjeto = Split-Path $PSScriptRoot -Parent
$psqlTeste = Join-Path $PostgresBin 'psql.exe'
$createdbTeste = Join-Path $PostgresBin 'createdb.exe'
if (-not (Test-Path -LiteralPath $psqlTeste)) { throw 'Diretório bin do PostgreSQL inválido.' }
if (-not $env:PGUSER) { throw 'Configure PGUSER e PGPASSWORD para criar o banco local.' }
$existeTeste = & $psqlTeste -X -h localhost -p 5432 -d postgres -At -v ON_ERROR_STOP=1 -c "SELECT 1 FROM pg_database WHERE datname = 'dante_squash_test'"
if ($LASTEXITCODE -ne 0) { throw 'Falha ao consultar PostgreSQL.' }
if ($existeTeste -eq '1') {
    throw 'O banco dante_squash_test já existe. Nenhum dado foi alterado; confira seu esquema antes de executar os testes.'
}
& $createdbTeste -h localhost -p 5432 -T template0 -E UTF8 dante_squash_test
if ($LASTEXITCODE -ne 0) { throw 'Falha ao criar banco de testes.' }
& $psqlTeste -X -h localhost -p 5432 -d dante_squash_test -v ON_ERROR_STOP=1 -f (Join-Path $raizProjeto 'database/test-schema.sql')
if ($LASTEXITCODE -ne 0) { throw 'Falha ao criar esquema; confira o banco antes de repetir.' }
Write-Output 'Banco de testes criado com o esquema do legado e dados internos básicos.'
