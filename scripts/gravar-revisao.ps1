param([Parameter(Mandatory=$true)][string]$Ffmpeg)
$ErrorActionPreference = 'Stop'
if (-not (Test-Path -LiteralPath $Ffmpeg)) { throw 'Informe o caminho do executável FFmpeg.' }
$raizProjeto = Split-Path $PSScriptRoot -Parent
if ($env:DANTE_TEST_DB_URL -ne 'jdbc:postgresql://localhost:5432/dante_squash_test') {
    throw 'Configure o banco exclusivo de testes antes da gravação.'
}
if (-not $env:DANTE_TEST_DB_USER -or -not $env:DANTE_TEST_DB_PASSWORD) { throw 'Configure usuário e senha do banco de testes.' }
if (-not $env:JAVA_HOME) { throw 'Configure JAVA_HOME com JDK 21 ou superior.' }
$mavenRevisao = Join-Path $raizProjeto '.tools/apache-maven-3.9.16/bin/mvn.cmd'
if (-not (Test-Path -LiteralPath $mavenRevisao)) { $mavenRevisao = 'mvn.cmd' }
$Ffmpeg = [System.IO.Path]::GetFullPath($Ffmpeg)
$inicioGravacao = Get-Date
$sessaoGravacao = 'target/revisao-interface-' + (Get-Date -Format 'yyyyMMdd-HHmmss-fff')
$pastaSessao = Join-Path $raizProjeto $sessaoGravacao
New-Item -ItemType Directory -Path $pastaSessao -Force | Out-Null
Write-Output "Saída desta gravação: $sessaoGravacao"
Push-Location $raizProjeto
try {
    $ErrorActionPreference = 'Continue'
    & $mavenRevisao '-Dtest=TelaLoaderTest#deveExecutarFluxoPrincipalPelaInterfaceComPostgresql' "-Ddante.ffmpeg=$Ffmpeg" "-Ddante.evidenciasInterface=$sessaoGravacao" test
    $resultadoRevisao = $LASTEXITCODE
    $xmlDaSessao = Join-Path $raizProjeto 'target/surefire-reports/TEST-br.ucs.dante.ui.TelaLoaderTest.xml'
    if ((Test-Path -LiteralPath $xmlDaSessao) -and (Get-Item -LiteralPath $xmlDaSessao).LastWriteTime -ge $inicioGravacao) {
        Copy-Item -LiteralPath $xmlDaSessao -Destination $pastaSessao
    }
    $registroGravacao = [ordered]@{
        pasta = $sessaoGravacao
        codigo_saida_maven = $resultadoRevisao
        teste = 'TelaLoaderTest#deveExecutarFluxoPrincipalPelaInterfaceComPostgresql'
        inicio = $inicioGravacao.ToString('o')
        fim = (Get-Date).ToString('o')
    } | ConvertTo-Json
    [System.IO.File]::WriteAllText((Join-Path $pastaSessao 'resultado-gravacao.json'), $registroGravacao, [System.Text.UTF8Encoding]::new($false))
} finally { Pop-Location }
exit $resultadoRevisao
