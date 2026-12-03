param(
    [Parameter(Mandatory=$true)][string]$PostgresBin,
    [string]$ArquivoPostgres
)
$ErrorActionPreference = 'Stop'
$raiz = Split-Path $PSScriptRoot -Parent
$PostgresBin = [IO.Path]::GetFullPath($PostgresBin)
$teste = Join-Path $raiz ('.tools/validacao-inicio-banco-' + [Guid]::NewGuid().ToString('N'))
$dadosTeste = Join-Path $teste '.tools/pg-app-data'
$psql = Join-Path $PostgresBin 'psql.exe'
$controle = Join-Path $PostgresBin 'pg_ctl.exe'
$salvas = @{}
foreach ($nome in @('DANTE_DB_URL','DANTE_DB_USER','DANTE_DB_PASSWORD','DANTE_POSTGRES_BIN','PGPASSWORD','PGCONNECT_TIMEOUT')) {
    $salvas[$nome] = [Environment]::GetEnvironmentVariable($nome, 'Process')
    [Environment]::SetEnvironmentVariable($nome, $null, 'Process')
}
$ouvinte = New-Object Net.Sockets.TcpListener([Net.IPAddress]::Loopback, 0)
$ouvinte.Start()
$portaTeste = $ouvinte.LocalEndpoint.Port
$ouvinte.Stop()
$checks = New-Object Collections.Generic.List[string]
try {
    New-Item -ItemType Directory -Path (Join-Path $teste 'database') | Out-Null
    Copy-Item -LiteralPath (Join-Path $raiz 'database/schema.sql') -Destination (Join-Path $teste 'database/schema.sql')
    if ($ArquivoPostgres) {
        New-Item -ItemType Directory -Path (Join-Path $teste '.tools') -Force | Out-Null
        Copy-Item -LiteralPath $ArquivoPostgres -Destination (Join-Path $teste '.tools/postgresql-17.12.zip')
        & (Join-Path $PSScriptRoot 'iniciar-banco-aplicacao.ps1') -RaizProjeto $teste -Porta $portaTeste
        $checks.Add('Instalacao dos binarios portateis a partir do ZIP com SHA-256 oficial.')
    } else {
        & (Join-Path $PSScriptRoot 'iniciar-banco-aplicacao.ps1') -RaizProjeto $teste -PostgresBin $PostgresBin -Porta $portaTeste
    }
    $checks.Add('Primeira abertura: cluster isolado, senha protegida, banco e esquema criados.')
    $config = Import-Clixml (Join-Path $teste '.tools/banco-aplicacao.local.xml')
    $env:PGPASSWORD = $config.Credencial.GetNetworkCredential().Password
    $env:PGCONNECT_TIMEOUT = '5'
    $destino = $config.Url.Substring(5)
    & $psql -X -w --dbname=$destino --username=dante_app -v ON_ERROR_STOP=1 -c 'CREATE TABLE startup_probe (id int PRIMARY KEY); INSERT INTO startup_probe VALUES (42)' | Out-Null
    if ($LASTEXITCODE -ne 0) { throw 'Falha ao criar prova de persistencia na instancia descartavel.' }
    $pidAntes = Get-Content (Join-Path $dadosTeste 'postmaster.pid') -TotalCount 1
    & (Join-Path $PSScriptRoot 'iniciar-banco-aplicacao.ps1') -RaizProjeto $teste
    $pidDepois = Get-Content (Join-Path $dadosTeste 'postmaster.pid') -TotalCount 1
    if ($pidAntes -ne $pidDepois) { throw 'O servidor ativo foi reiniciado sem necessidade.' }
    $checks.Add('Segunda abertura reutiliza processo ativo.')
    & $psql -X -w --dbname=$destino --username=dante_app -v ON_ERROR_STOP=1 -c 'DELETE FROM produtos WHERE codigo=-3' | Out-Null
    if ($LASTEXITCODE -ne 0) { throw 'Falha ao preparar registro interno ausente na instancia descartavel.' }
    $rejeitada = $false
    try { & (Join-Path $PSScriptRoot 'iniciar-banco-aplicacao.ps1') -RaizProjeto $teste } catch { $rejeitada = $true }
    if (-not $rejeitada) { throw 'Ausencia de registro interno foi aceita.' }
    & $psql -X -w --dbname=$destino --username=dante_app -v ON_ERROR_STOP=1 -c "INSERT INTO produtos VALUES (-3, 'Segunda Multa por atraso do Squash', 0, 'un')" | Out-Null
    if ($LASTEXITCODE -ne 0) { throw 'Falha ao recompor fixture descartavel.' }
    $checks.Add('Ausencia de registro interno impede abrir a interface sem recriar dados.')
    & $controle -D $dadosTeste -m fast -w -t 20 stop | Out-Null
    if ($LASTEXITCODE -ne 0) { throw 'Falha ao parar exclusivamente a instancia descartavel.' }
    & (Join-Path $PSScriptRoot 'iniciar-banco-aplicacao.ps1') -RaizProjeto $teste
    $persistido = & $psql -X -w --dbname=$destino --username=dante_app -At -v ON_ERROR_STOP=1 -c 'SELECT id FROM startup_probe'
    if ($LASTEXITCODE -ne 0 -or $persistido -ne '42') { throw 'Dados nao persistiram apos parar e reabrir.' }
    $checks.Add('Reabertura com servidor parado inicia automaticamente e preserva dados.')
    $env:DANTE_DB_PASSWORD = 'senha-incorreta-para-validacao'
    $rejeitada = $false
    try { & (Join-Path $PSScriptRoot 'iniciar-banco-aplicacao.ps1') -RaizProjeto $teste } catch { $rejeitada = $true }
    if (-not $rejeitada) { throw 'Senha incorreta foi aceita.' }
    $checks.Add('Senha incorreta interrompe abertura, sem recriar banco.')
    [Environment]::SetEnvironmentVariable('DANTE_DB_PASSWORD', $null, 'Process')
    $rejeitada = $false
    try { & (Join-Path $PSScriptRoot 'iniciar-banco-aplicacao.ps1') -RaizProjeto $teste } catch { $rejeitada = $true }
    if (-not $rejeitada) { throw 'Ambiente parcial foi aceito.' }
    $checks.Add('Configuracao parcial e rejeitada sem trocar de destino.')
    foreach ($nome in @('DANTE_DB_URL','DANTE_DB_USER','DANTE_DB_PASSWORD')) { [Environment]::SetEnvironmentVariable($nome, $null, 'Process') }
    & $controle -D $dadosTeste -m fast -w -t 20 stop | Out-Null
    if ($LASTEXITCODE -ne 0) { throw 'Falha ao parar instancia para verificar conflito de porta.' }
    $ouvinteConflito = New-Object Net.Sockets.TcpListener([Net.IPAddress]::Loopback, $portaTeste)
    $ouvinteConflito.Start()
    $rejeitada = $false
    try {
        try { & (Join-Path $PSScriptRoot 'iniciar-banco-aplicacao.ps1') -RaizProjeto $teste } catch { $rejeitada = $true }
    } finally { $ouvinteConflito.Stop() }
    if (-not $rejeitada) { throw 'Conflito de porta foi ignorado.' }
    $checks.Add('Porta ocupada por outro processo interrompe abertura sem trocar de instancia.')
    $checks | ForEach-Object { Write-Output "OK: $_" }
    $checks | ConvertTo-Json | Set-Content -LiteralPath (Join-Path $teste 'resultado.json') -Encoding UTF8
} finally {
    # Somente o cluster criado por este script; nunca a instancia da aplicacao.
    $prefixo = [IO.Path]::GetFullPath((Join-Path $raiz '.tools/validacao-inicio-banco-'))
    if (-not $dadosTeste.StartsWith($prefixo, [StringComparison]::OrdinalIgnoreCase)) { throw 'Diretorio de validacao fora do destino permitido.' }
    if (Test-Path -LiteralPath (Join-Path $dadosTeste 'PG_VERSION')) {
        & $controle -D $dadosTeste status 2>&1 | Out-Null
        if ($LASTEXITCODE -eq 0) { & $controle -D $dadosTeste -m fast -w -t 20 stop | Out-Null }
    }
    foreach ($nome in $salvas.Keys) { [Environment]::SetEnvironmentVariable($nome, $salvas[$nome], 'Process') }
    Write-Output "Evidencias locais: $teste"
}
