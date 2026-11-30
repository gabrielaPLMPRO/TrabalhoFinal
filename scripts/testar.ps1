param([switch]$SomenteBdd)
$ErrorActionPreference = 'Stop'
$raizProjeto = Split-Path $PSScriptRoot -Parent
if (-not $env:JAVA_HOME) { throw 'Configure JAVA_HOME com um JDK 21 ou superior.' }
if ($env:DANTE_TEST_DB_URL -ne 'jdbc:postgresql://localhost:5432/dante_squash_test') {
    throw 'Configure DANTE_TEST_DB_URL para jdbc:postgresql://localhost:5432/dante_squash_test.'
}
if (-not $env:DANTE_TEST_DB_USER -or $null -eq $env:DANTE_TEST_DB_PASSWORD) {
    throw 'Configure DANTE_TEST_DB_USER e DANTE_TEST_DB_PASSWORD.'
}
$mavenTeste = Join-Path $raizProjeto '.tools/apache-maven-3.9.16/bin/mvn.cmd'
if (-not (Test-Path -LiteralPath $mavenTeste)) { $mavenTeste = 'mvn.cmd' }
Push-Location $raizProjeto
$preferenciaTeste = $ErrorActionPreference
try {
    # Windows PowerShell trata stderr de programas nativos como erro mesmo
    # quando o processo termina com sucesso. O resultado válido é seu exit code.
    $ErrorActionPreference = 'Continue'
    if ($SomenteBdd) { & $mavenTeste '-Dtest=RunCucumberTest' test }
    else { & $mavenTeste clean test }
    $resultadoTeste = $LASTEXITCODE
} finally {
    $ErrorActionPreference = $preferenciaTeste
    Pop-Location
}
exit $resultadoTeste
