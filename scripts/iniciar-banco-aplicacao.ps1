param(
    [string]$RaizProjeto = (Split-Path $PSScriptRoot -Parent),
    [string]$PostgresBin,
    [ValidateRange(1024, 65535)][int]$Porta = 55432
)
$ErrorActionPreference = 'Stop'
$RaizProjeto = [IO.Path]::GetFullPath($RaizProjeto)
$pastaLocal = Join-Path $RaizProjeto '.tools'
New-Item -ItemType Directory -Path $pastaLocal -Force | Out-Null
$arquivoConfig = Join-Path $pastaLocal 'banco-aplicacao.local.xml'

function Obter-PostgresBin {
    param([string]$Preferido)
    if ($Preferido) {
        if (-not (Test-Path -LiteralPath (Join-Path $Preferido 'pg_ctl.exe'))) {
            throw 'Pasta bin do PostgreSQL configurada nao encontrada.'
        }
        return [IO.Path]::GetFullPath($Preferido)
    }
    foreach ($relativo in @('postgresql/pgsql/bin', 'pg-test-runtime/pgsql/bin', 'postgresql-17.12/pgsql/bin')) {
        $candidato = Join-Path $pastaLocal $relativo
        if (Test-Path -LiteralPath (Join-Path $candidato 'pg_ctl.exe')) { return $candidato }
    }
    # Binarios oficiais EDB, versao fixa e SHA-256 publicado pelo fornecedor:
    # https://get.enterprisedb.com/postgresql/postgresql-17.12-2-windows-x64-binaries.zip.sha256
    if (-not [Environment]::Is64BitOperatingSystem) { throw 'O PostgreSQL portatil requer Windows 64 bits.' }
    $arquivoZip = Join-Path $pastaLocal 'postgresql-17.12.zip'
    $shaEsperado = '520c8c6f19abb3b31fa83ec5e486e2f769eedd7593d94e60a7cda8a5bfb4df91'
    if (-not (Test-Path -LiteralPath $arquivoZip)) {
        Write-Host 'Baixando PostgreSQL portatil (primeira abertura; aproximadamente 370 MB)...'
        $download = "$arquivoZip.download"
        $progressoAnterior = $ProgressPreference
        try {
            $ProgressPreference = 'SilentlyContinue'
            [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
            Invoke-WebRequest -UseBasicParsing -Uri 'https://get.enterprisedb.com/postgresql/postgresql-17.12-2-windows-x64-binaries.zip' -OutFile $download
            if ((Get-FileHash -LiteralPath $download -Algorithm SHA256).Hash -ne $shaEsperado) {
                throw 'O download do PostgreSQL nao passou na verificacao SHA-256.'
            }
            Move-Item -LiteralPath $download -Destination $arquivoZip
        } finally { $ProgressPreference = $progressoAnterior }
    }
    if ((Get-FileHash -LiteralPath $arquivoZip -Algorithm SHA256).Hash -ne $shaEsperado) {
        throw 'O arquivo local do PostgreSQL nao corresponde ao SHA-256 oficial.'
    }
    Write-Host 'Preparando os binarios locais do PostgreSQL...'
    # Extrai apenas servidor, ferramentas, bibliotecas e arquivos de suporte.
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    $destino = Join-Path $pastaLocal 'postgresql'
    $zip = [IO.Compression.ZipFile]::OpenRead($arquivoZip)
    try {
        foreach ($entrada in $zip.Entries) {
            if ($entrada.FullName -notmatch '^pgsql/(bin|lib|share)/' -or $entrada.FullName.EndsWith('/')) { continue }
            $alvo = [IO.Path]::GetFullPath((Join-Path $destino $entrada.FullName))
            if (-not $alvo.StartsWith($destino + [IO.Path]::DirectorySeparatorChar, [StringComparison]::OrdinalIgnoreCase)) {
                throw 'Caminho invalido no arquivo PostgreSQL.'
            }
            New-Item -ItemType Directory -Path (Split-Path $alvo -Parent) -Force | Out-Null
            [IO.Compression.ZipFileExtensions]::ExtractToFile($entrada, $alvo, $true)
        }
    } finally { $zip.Dispose() }
    return (Join-Path $destino 'pgsql/bin')
}

function Testar-PortaLocal {
    param([string]$Servidor, [int]$Numero)
    $cliente = New-Object Net.Sockets.TcpClient
    try {
        $tentativa = $cliente.BeginConnect($Servidor, $Numero, $null, $null)
        if (-not $tentativa.AsyncWaitHandle.WaitOne(1500)) { return $false }
        $cliente.EndConnect($tentativa)
        return $true
    } catch { return $false } finally { $cliente.Dispose() }
}

# Serializa a primeira preparacao e aberturas simultaneas, sem apagar lock de outro processo.
$trava = $null
$limite = [DateTime]::UtcNow.AddSeconds(45)
while (-not $trava) {
    try { $trava = [IO.File]::Open((Join-Path $pastaLocal 'banco-inicializacao.local.lock'), 'OpenOrCreate', 'ReadWrite', 'None') }
    catch [IO.IOException] {
        if ([DateTime]::UtcNow -gt $limite) { throw 'Outra abertura ainda esta preparando o banco. Tente novamente em instantes.' }
        Start-Sleep -Milliseconds 250
    }
}
$variaveisPg = @{}
foreach ($nome in @('PGPASSWORD', 'PGCONNECT_TIMEOUT', 'PGHOST', 'PGPORT', 'PGUSER', 'PGDATABASE', 'PGSERVICE', 'PGOPTIONS')) {
    $variaveisPg[$nome] = [Environment]::GetEnvironmentVariable($nome, 'Process')
}
try {
    $config = $null
    $configGerenciada = $false
    $ambientePresente = (Test-Path Env:DANTE_DB_URL) -or (Test-Path Env:DANTE_DB_USER) -or (Test-Path Env:DANTE_DB_PASSWORD)
    if ($ambientePresente) {
        if (-not $env:DANTE_DB_URL -or -not $env:DANTE_DB_USER -or -not (Test-Path Env:DANTE_DB_PASSWORD)) {
            throw 'Configuracao de banco incompleta: defina DANTE_DB_URL, DANTE_DB_USER e DANTE_DB_PASSWORD juntas.'
        }
        # Metadados locais so controlam o mesmo destino e usuario explicitamente configurados.
        if (Test-Path -LiteralPath $arquivoConfig) {
            $candidata = Import-Clixml -LiteralPath $arquivoConfig
            if ($candidata.Url -eq $env:DANTE_DB_URL -and $candidata.Credencial.UserName -eq $env:DANTE_DB_USER) {
                $config = $candidata
                $configGerenciada = $true
            }
        }
    } elseif (Test-Path -LiteralPath $arquivoConfig) {
        $config = Import-Clixml -LiteralPath $arquivoConfig
        $configGerenciada = $true
        if (-not $config.Url -or $config.Credencial -isnot [Management.Automation.PSCredential]) {
            throw 'Configuracao local do banco invalida.'
        }
        $env:DANTE_DB_URL = $config.Url
        $env:DANTE_DB_USER = $config.Credencial.UserName
        $env:DANTE_DB_PASSWORD = $config.Credencial.GetNetworkCredential().Password
    } else {
        # Computador novo: banco proprio em porta separada, nunca a base de testes.
        if (Testar-PortaLocal 'localhost' $Porta) { throw "A porta $Porta esta ocupada. Nenhuma base foi criada; configure o banco existente ou outra porta." }
        $PostgresBin = Obter-PostgresBin $PostgresBin
        $dadosNovos = Join-Path $pastaLocal 'pg-app-data'
        if (Test-Path -LiteralPath $dadosNovos) { throw 'Ja existem dados locais sem configuracao. Recupere banco-aplicacao.local.xml; nenhum banco sera substituido.' }
        $bytes = New-Object byte[] 32
        $gerador = [Security.Cryptography.RandomNumberGenerator]::Create()
        try { $gerador.GetBytes($bytes) } finally { $gerador.Dispose() }
        $segredo = [Convert]::ToBase64String($bytes)
        $config = [pscustomobject]@{
            Url = "jdbc:postgresql://localhost:$Porta/dante_squash"
            Credencial = New-Object Management.Automation.PSCredential('dante_app', (ConvertTo-SecureString $segredo -AsPlainText -Force))
            PostgresBin = $PostgresBin
            PostgresData = $dadosNovos
            CriarBanco = $true
        }
        $config | Export-Clixml -LiteralPath $arquivoConfig
        $configGerenciada = $true
        $env:DANTE_DB_URL = $config.Url
        $env:DANTE_DB_USER = $config.Credencial.UserName
        $env:DANTE_DB_PASSWORD = $segredo
    }

    if ($env:DANTE_DB_URL -notmatch '^jdbc:postgresql://') { throw 'Configure uma URL JDBC PostgreSQL com servidor e banco.' }
    $endereco = [Uri]($env:DANTE_DB_URL.Substring(5))
    $portaBanco = 5432
    if ($endereco.Port -gt 0) { $portaBanco = $endereco.Port }
    $nomeBanco = $endereco.AbsolutePath.TrimStart('/')
    if (-not $endereco.Host -or -not $nomeBanco -or $endereco.UserInfo) { throw 'URL de banco invalida; informe usuario e senha nas variaveis separadas.' }
    $gerenciarProcesso = $configGerenciada -and $config.PostgresData -and $config.PostgresBin
    if ($gerenciarProcesso -and $endereco.Host -notin @('localhost', '127.0.0.1', '::1')) {
        throw 'Inicializacao automatica de processo permitida apenas para PostgreSQL local.'
    }
    if ($gerenciarProcesso) {
        $PostgresBin = Obter-PostgresBin $config.PostgresBin
        $dados = [IO.Path]::GetFullPath($config.PostgresData)
        $controle = Join-Path $PostgresBin 'pg_ctl.exe'
        if (-not (Test-Path -LiteralPath (Join-Path $dados 'PG_VERSION'))) {
            if (-not $config.CriarBanco) { throw 'Diretorio de dados configurado nao encontrado. Nenhum banco novo foi criado.' }
            # initdb exige pwfile. Cria o arquivo ja com ACL exclusiva do usuario,
            # sem senha nos argumentos, e o remove mesmo em caso de falha.
            Write-Host 'Criando PostgreSQL local da aplicacao...'
            $arquivoSenha = Join-Path $pastaLocal ('initdb-' + [Guid]::NewGuid().ToString('N') + '.local')
            try {
                $sid = [Security.Principal.WindowsIdentity]::GetCurrent().User
                $acl = New-Object Security.AccessControl.FileSecurity
                $acl.SetOwner($sid)
                $acl.SetAccessRuleProtection($true, $false)
                $acl.AddAccessRule((New-Object Security.AccessControl.FileSystemAccessRule($sid, 'FullControl', 'Allow')))
                $fluxo = [IO.File]::Create($arquivoSenha, 4096, [IO.FileOptions]::None, $acl)
                try {
                    $bytesSenha = [Text.Encoding]::UTF8.GetBytes($env:DANTE_DB_PASSWORD)
                    $fluxo.Write($bytesSenha, 0, $bytesSenha.Length)
                } finally { $fluxo.Dispose() }
                & (Join-Path $PostgresBin 'initdb.exe') -D $dados -U $env:DANTE_DB_USER -E UTF8 --locale=C --auth=scram-sha-256 "--pwfile=$arquivoSenha" | Out-Null
                if ($LASTEXITCODE -ne 0) { throw 'Falha ao preparar PostgreSQL local. Os dados existentes foram preservados.' }
            } finally {
                if (Test-Path -LiteralPath $arquivoSenha) { Remove-Item -LiteralPath $arquivoSenha }
            }
        }
        & $controle -D $dados status 2>&1 | Out-Null
        if ($LASTEXITCODE -ne 0) {
            if (Testar-PortaLocal $endereco.Host $portaBanco) { throw "A porta $portaBanco esta ocupada por outro processo. A instancia configurada nao foi substituida." }
            Write-Host 'Iniciando PostgreSQL local...'
            # Nao conecta stdout do servidor a um pipeline do PowerShell: no
            # Windows os handles herdados manteriam a abertura esperando para sempre.
            $logServidor = Join-Path $pastaLocal 'postgres-aplicacao.log'
            $argumentos = @('-D', ('"{0}"' -f $dados), '-l', ('"{0}"' -f $logServidor), '-o', ('"-h localhost -p {0}"' -f $portaBanco), '-w', '-t', '30', 'start')
            $processo = Start-Process -FilePath $controle -ArgumentList $argumentos -WindowStyle Hidden -PassThru -RedirectStandardOutput (Join-Path $pastaLocal 'postgres-inicio.log') -RedirectStandardError (Join-Path $pastaLocal 'postgres-inicio-erro.log')
            # WaitForExit aguarda apenas pg_ctl, nao os processos persistentes filhos.
            if (-not $processo.WaitForExit(35000)) { throw 'Tempo limite ao iniciar PostgreSQL. Consulte .tools/postgres-aplicacao.log.' }
            $processo.Dispose()
            & $controle -D $dados status 2>&1 | Out-Null
            if ($LASTEXITCODE -ne 0) { throw 'Falha ao iniciar PostgreSQL. Consulte .tools/postgres-aplicacao.log e postgres-inicio-erro.log.' }
        }
        # Rejeita conexao com outro cluster que esteja ouvindo na porta configurada.
    } else {
        $PostgresBin = Obter-PostgresBin $PostgresBin
        if (-not (Testar-PortaLocal $endereco.Host $portaBanco)) {
            throw 'PostgreSQL configurado esta parado. Para inicio automatico, configure PostgresBin e PostgresData em banco-aplicacao.local.xml.'
        }
    }
    $env:DANTE_POSTGRES_BIN = $PostgresBin
    $env:PGPASSWORD = $env:DANTE_DB_PASSWORD
    $env:PGCONNECT_TIMEOUT = '5'
    foreach ($nome in @('PGHOST', 'PGPORT', 'PGUSER', 'PGDATABASE', 'PGSERVICE', 'PGOPTIONS')) { [Environment]::SetEnvironmentVariable($nome, $null, 'Process') }
    $psql = Join-Path $PostgresBin 'psql.exe'
    # Preserva opcoes JDBC como sslmode/options em conexoes externas.
    $urlLibpq = 'postgresql:' + $env:DANTE_DB_URL.Substring('jdbc:postgresql:'.Length)
    function Consultar-Banco {
        param([string]$Sql, [string]$Destino = $urlLibpq)
        $saida = & $psql -X -w --dbname=$Destino --username=$env:DANTE_DB_USER -At -v ON_ERROR_STOP=1 -c $Sql 2>&1
        if ($LASTEXITCODE -ne 0) { throw 'Nao foi possivel validar o banco configurado. Confira credenciais, banco e esquema; nenhum dado foi substituido.' }
        return ($saida -join "`n").Trim()
    }
    if ($gerenciarProcesso) {
        $urlManutencao = "postgresql://localhost:$portaBanco/postgres"
        $diretorioAtivo = Consultar-Banco 'SHOW data_directory' $urlManutencao
        if ([IO.Path]::GetFullPath($diretorioAtivo).TrimEnd('\', '/') -ne $dados.TrimEnd('\', '/')) {
            throw 'A porta configurada pertence a outra instancia PostgreSQL. Nenhum banco foi alterado.'
        }
        if ($config.CriarBanco) {
            if ($nomeBanco -ne 'dante_squash' -or $endereco.Query) { throw 'Criacao automatica restrita ao banco local dante_squash sem opcoes adicionais.' }
            $existe = Consultar-Banco "SELECT 1 FROM pg_database WHERE datname='dante_squash'" $urlManutencao
            if ($existe -ne '1') {
                Consultar-Banco 'CREATE DATABASE dante_squash TEMPLATE template0 ENCODING ''UTF8''' $urlManutencao | Out-Null
            }
            $tabelas = Consultar-Banco "SELECT count(*) FROM information_schema.tables WHERE table_schema='public' AND table_type='BASE TABLE'"
            if ($tabelas -eq '0') {
                & $psql -X -w --dbname=$urlLibpq --username=$env:DANTE_DB_USER -v ON_ERROR_STOP=1 -f (Join-Path $RaizProjeto 'database/schema.sql') | Out-Null
                if ($LASTEXITCODE -ne 0) { throw 'Falha ao criar esquema inicial. Nenhum banco existente foi apagado.' }
            }
        }
    }
    Consultar-Banco @'
SELECT codigo_cliente, valor, pago FROM consumos LIMIT 0;
SELECT codigo_cliente, valor FROM pagamentos LIMIT 0;
SELECT codigo_cliente, conta_id FROM consumossauna LIMIT 0;
SELECT dia, horario, quadra, duracao FROM horariossquash LIMIT 0;
SELECT id, data, nome FROM sauna_contas LIMIT 0;
SELECT codigo_cliente, mes, ano, tipo FROM mensalidade_cobrancas LIMIT 0;
SELECT codigo_cliente, mes, ano FROM mensalidades LIMIT 0;
SELECT codigo, valorsauna FROM valores LIMIT 0;
SELECT ordem, estornado_em FROM recebimentos LIMIT 0;
SELECT pagamento_cliente, tipo FROM recebimento_efeitos LIMIT 0;
'@ | Out-Null
    $internos = Consultar-Banco 'SELECT EXISTS(SELECT 1 FROM clientes WHERE codigo=0) AND (SELECT count(*) FROM produtos WHERE codigo IN (-3,-2,-1,0,1))=5'
    if ($internos -ne 't') { throw 'Banco acessivel, mas os registros internos obrigatorios estao incompletos. Nenhum dado foi alterado.' }
    if ($gerenciarProcesso -and $config.CriarBanco) {
        $config.CriarBanco = $false
        $config | Export-Clixml -LiteralPath $arquivoConfig
    }
    Write-Host 'PostgreSQL pronto. Banco da aplicacao verificado.'
} finally {
    foreach ($nome in $variaveisPg.Keys) { [Environment]::SetEnvironmentVariable($nome, $variaveisPg[$nome], 'Process') }
    $trava.Dispose()
}
