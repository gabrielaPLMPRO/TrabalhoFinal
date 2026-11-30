param(
    [ValidateSet('iniciar', 'parar')][string]$Acao = 'iniciar',
    [Parameter(Mandatory=$true)][string]$PostgresBin
)
$ErrorActionPreference = 'Stop'
$raizProjeto = Split-Path $PSScriptRoot -Parent
$PostgresBin = [System.IO.Path]::GetFullPath($PostgresBin)
$dadosTeste = '.tools/pg-test-data'
$controleTeste = Join-Path $PostgresBin 'pg_ctl.exe'
if (-not (Test-Path -LiteralPath $controleTeste)) { throw 'Diretório bin do PostgreSQL inválido.' }
Push-Location $raizProjeto
try {
if ($Acao -eq 'parar') {
    & $controleTeste -D $dadosTeste -m fast -w stop
    if ($LASTEXITCODE -ne 0) { throw 'Falha ao parar a instância de testes.' }
    exit 0
}
if (-not (Test-Path -LiteralPath (Join-Path $dadosTeste 'PG_VERSION'))) {
    if (-not $env:DANTE_TEST_DB_PASSWORD) { throw 'Configure DANTE_TEST_DB_PASSWORD para inicializar a instância.' }
    New-Item -ItemType Directory -Path (Join-Path $raizProjeto '.tools') -Force | Out-Null
    $senhaTemporaria = Join-Path $raizProjeto '.tools/pg-test-password.local'
    try {
        [System.IO.File]::WriteAllText($senhaTemporaria, $env:DANTE_TEST_DB_PASSWORD)
        & (Join-Path $PostgresBin 'initdb.exe') -D $dadosTeste -U dante_test -E UTF8 --locale=C --auth=scram-sha-256 "--pwfile=$senhaTemporaria"
        if ($LASTEXITCODE -ne 0) { throw 'Falha ao inicializar a instância de testes.' }
    } finally {
        if (Test-Path -LiteralPath $senhaTemporaria) { Remove-Item -LiteralPath $senhaTemporaria }
    }
}
& $controleTeste -D $dadosTeste status | Out-Null
if ($LASTEXITCODE -eq 0) { Write-Output 'Instância de testes já está ativa.'; exit 0 }
$logTeste = '.tools/pg-test.log'
& $controleTeste -D $dadosTeste -l $logTeste -o '-h localhost -p 5432' -w start
if ($LASTEXITCODE -ne 0) { throw 'Falha ao iniciar; confira .tools/pg-test.log e se a porta 5432 está livre.' }
} finally { Pop-Location }
