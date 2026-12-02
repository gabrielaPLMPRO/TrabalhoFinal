param(
    [Parameter(Mandatory=$true)][string]$PostgresBin,
    [Parameter(Mandatory=$true)][ValidateSet('dante_squash','dante_squash_test')][string]$Banco
)
$ErrorActionPreference = 'Stop'
$raizProjeto = Split-Path $PSScriptRoot -Parent
$psqlMigracao = Join-Path $PostgresBin 'psql.exe'
if (-not (Test-Path -LiteralPath $psqlMigracao)) { throw 'Diretório bin do PostgreSQL inválido.' }
if (-not $env:PGUSER) { throw 'Configure PGUSER e PGPASSWORD para aplicar a evolução do esquema.' }
$preferenciaAnterior = $ErrorActionPreference
try {
    $ErrorActionPreference = 'Continue'
    foreach ($arquivoMigracao in (Get-ChildItem -LiteralPath (Join-Path $raizProjeto 'database/migrations') -Filter '*.sql' | Sort-Object Name)) {
        & $psqlMigracao -X -h localhost -p 5432 -d $Banco -v ON_ERROR_STOP=1 -f $arquivoMigracao.FullName
        if ($LASTEXITCODE -ne 0) { throw "Falha na migração $($arquivoMigracao.Name); a transação não foi confirmada." }
    }
    $codigoMigracao = $LASTEXITCODE
} finally { $ErrorActionPreference = $preferenciaAnterior }
if ($codigoMigracao -ne 0) { throw 'Falha na atualização do esquema; a transação não foi confirmada.' }
Write-Output "Migrações e representação monetária decimal preparadas no banco $Banco."
