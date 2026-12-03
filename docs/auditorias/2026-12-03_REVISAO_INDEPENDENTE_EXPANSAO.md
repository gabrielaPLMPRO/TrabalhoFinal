# Revisão independente da expansão — 03/12/2026

**Autoria:** auditor independente, subagente de revisão.
**Estado auditado:** HEAD `34b66c4` + alterações não commitadas da expansão D-09.
**Preservação:** cópia integral do parecer emitido nesta revisão, acrescida apenas desta identificação. O parecer histórico permanece inalterado. A gravação deste documento foi autorizada após a emissão do parecer; não representa aplicação das sugestões.

## 1. **Veredito da Revisão**

**Status: 🔴 REPROVADO (NECESSITA REAJUSTE)**

**Resumo Executivo:** As três falhas do parecer anterior foram corrigidas e suas regressões passaram; a expansão apresenta operações reais, transações e testes relevantes. Entretanto, reproduzi três defeitos novos: impossibilidade de quitar determinadas contas da sauna, exclusão de consumo pago em conta legada mista e cobrança mensal inconsistente após alteração dos participantes de uma reserva.

## 2. **Matriz de Achados e Oportunidades de Melhoria**

Caminhos relativos ao repositório `C:\Users\guiba\Documents\TrabalhoFinal`.

| Severidade (Alta/Média/Baixa) | Arquivo / Linha | Categoria (Bug / Clean Code / Teste / Segurança) | Descrição do Problema | Ação Corretiva Sugerida |
|---|---|---|---|---|
| **Alta** | `src/main/java/br/ucs/dante/repository/SaunaRepository.java:30`, `:94`, `:110`; `database/migrations/003-modulos-complementares.sql:9` | Bug | **Comprovado, condicionado a conta legada mista:** a migração agrupa consumos pelo nome/data. Se houver um pago e outro aberto, `bool_and(pago)` classifica a conta como aberta, e a exclusão remove ambos, inclusive o pago. | Conferir os estados individuais na transação antes de excluir. Bloquear exclusão integral quando houver qualquer consumo pago e preservar vínculos; tratar contas legadas mistas explicitamente. |
| **Média** | `src/main/java/br/ucs/dante/service/SaunaService.java:27`, `:35`; `src/main/java/br/ucs/dante/repository/SaunaRepository.java:122`; `src/main/java/br/ucs/dante/controller/SaunaController.java:38` | Bug | **Comprovado:** adicionar produto de `0,001` é permitido e produz total `30,001`. Receber `30,001` é rejeitado pela escala; `30,00` e `30,01` são rejeitados pela comparação exata. Não existe combinação de recebimento/desconto em centavos capaz de quitar esse total. | Unificar a política entre entrada, apresentação e liquidação. Arredondar o total financeiro conforme a política monetária do núcleo, preservando valores unitários, ou rejeitar previamente inclusões incompatíveis. |
| **Média** | `src/main/java/br/ucs/dante/repository/MensalidadeRepository.java:27`, `:29`, `:33`, `:77`; `src/main/java/br/ucs/dante/repository/ReservaRepository.java:67` | Bug | **Comprovado:** cobrança já gerada é verificada por participante, mas novos participantes são calculados com o grupo atual. Após gerar Ana sozinha por `200`, excluir/recriar o mesmo horário com Ana e Bruno e gerar novamente, ficam Ana `200` e Bruno `100`; a primeira multa fica `40 + 20`, para incremento configurado de `40`. | Congelar a geração por reserva/competência e detectar alterações do grupo. Alternativamente, atribuir identidade/versionamento explícito à reserva e definir a vigência das mudanças, sem recalcular silenciosamente cobranças históricas. |
| **Baixa** | `src/test/java/br/ucs/dante/service/EvolucaoServiceTest.java:66`; `src/test/java/br/ucs/dante/repository/EvolucaoResilienciaTest.java:68`; `src/test/java/br/ucs/dante/bdd/EvolucaoSteps.java:154` | Teste | **Lacunas comprovadas:** testes de congelamento não alteram participantes; migração é repetida sobre contas homogêneas; a etapa BDD de cancelamento apenas define `falha=null`. O cancelamento é efetivamente exercitado por outro teste JavaFX, portanto não há ausência total dessa verificação. | Acrescentar as três regressões demonstradas e tornar explícito quais critérios são exercitados pelo BDD, pelos serviços e pela interface. |

## 3. **Análise Detalhada por Eixo**

**Arquitetura & Clean Code**

A separação entre modelos, serviços, repositórios e interface permanece reconhecível. `OperacoesServico` compartilha primitivas sem abrir transações aninhadas; `DividaRastreada` segue saldos e efeitos de recebimentos, evitando considerar uma mensalidade paga apenas porque seu consumo original recebeu `pago=true`.

Os quatro testes ArchUnit passaram, mas verificam regras específicas de dependência e métodos estáticos, não conformidade integral com SOLID. Os novos controllers constroem dependências concretas, e muitos métodos concentram várias instruções numa linha, dificultando revisão e manutenção.

Locks globais serializam operações de clientes independentes. Isso constitui **risco inferido de capacidade**, não falha de concorrência demonstrada. Os testes de concorrência existentes passaram.

**Paridade com BDD / Requisitos**

A revisão considerou **D-09 e US01–US11**, incluindo os módulos antes classificados como evolução. Consultei README, decisões, auditoria de expansão, documentação de entrega/validação, catálogo Gherkin e extrações locais dos documentos originais.

As três correções anteriores estão presentes no commit `e378704` e foram verificadas por testes:

- Produtos internos não podem ser excluídos.
- Criação e atualização usam operações distintas, preservando cadastros concorrentes.
- Dinheiro passou a `BigDecimal`/`numeric`, com regressão do recebimento e estorno de montante elevado.

Os achados atuais são diferentes dessas falhas históricas.

**Reprodução da conta fracionária:** configuração de entrada `30`, produto comum `0,001`, quantidade `1`. A inclusão pelo serviço foi aceita. O total resultante foi `30.001`; todas as tentativas de quitação acima foram rejeitadas. O campo de recebimento também é preenchido automaticamente com esse total sem normalização.

**Reprodução da conta legada mista:** preparei dois consumos anteriores à associação por `conta_id`, com mesmo nome/data: entrada paga `30` e produto aberto `5`. Executei a migração 003 em esquema isolado. A conta resultante apresentou `paga=false`; sua exclusão pelo serviço removeu o consumo pago.

Essa segunda prova **não demonstra que o fluxo novo produz naturalmente contas mistas**. Demonstra que dados legados representáveis, agrupados pela migração oferecida, não recebem proteção individual contra exclusão de registros pagos.

**Reprodução das mensalidades:** Ana tinha sozinha uma reserva semanal cuja faixa era `200`. Após a primeira geração, a reserva foi excluída e recriada no mesmo dia/horário/quadra com Ana e Bruno. A segunda geração acrescentou Bruno `100`, preservando Ana `200`; posteriormente, foram geradas multas `40` e `20`.

O problema é a mistura de snapshots distintos para a mesma chave de reserva/competência. Corrigir isso não exige presumir recálculo de cobranças antigas: pode-se congelar o grupo já faturado e rejeitar a regeneração alterada, ou introduzir identidade/vigência explícitas.

**Cobertura & Efetividade dos Testes**

Executei no repositório atual:

```powershell
mvn -B clean test
```

Configurei credenciais protegidas sem apresentá-las na saída, utilizando o padrão dos validadores locais.

Resultado independente em **03/12/2026, 01:07:42 -03**:

| Medida | Resultado |
|---|---:|
| Descobertos | 331 |
| Executados | 205 |
| JUnit | 99 |
| BDD executados | 106 |
| Ignorados | 126 |
| Falhas / erros | 0 / 0 |
| Duração | 2 min 08 s |

Log: `.tools/auditor-expansao-suite.log`.

Foram executados os testes de arquitetura, inicialização, serviços, repositórios, migração decimal, regressões anteriores, resiliência da expansão, Cucumber e **sete testes JavaFX**. A restauração real utilizou destino descartável autorizado; ao final, a consulta encontrou **zero bases `dante_restore_bdd_%` restantes**.

Executei ainda `.tools/AuditorExpansionProof.java`, com três provas em esquema UUID exclusivo dentro de `dante_squash_test`, removido ao término. Saídas relevantes:

```text
Subcent account accepted; total=30.001
Payment 30.001 rejected: ... até dois decimais.
Payment 30.00 rejected: ... corresponder ao total da conta.
Payment 30.01 rejected: ... corresponder ao total da conta.

Migrated mixed account: paid=false, paid consumption count=1
Previously paid legacy row remaining after delete=0

Monthly charge client=1, amount=200.00
Monthly charge client=2, amount=100.00
Fine charge client=1, amount=40.00
Fine charge client=2, amount=20.00
```

Os 126 casos ignorados não foram considerados aprovados. Alguns critérios históricos foram substituídos por decisões posteriores; não devem ser classificados automaticamente como funcionalidades faltantes.

**Segurança & Tratamento de Erros**

Backup/restauração têm proteções relevantes: `ProcessBuilder` sem shell, senha no ambiente do processo, arquivo temporário antes da publicação do backup, recusa de arquivo existente, validação do nome do destino, recusa de base existente e `pg_restore --single-transaction --exit-on-error`. A suíte verificou backup, restauração, integridade e preservação da origem.

O CSV escapa aspas e protege linhas com marcadores de fórmula, inclusive com tabulação/BOM nos testes. Não reproduzi injeção de SQL, shell ou fórmula.

**Risco inferido:** `BackupRepository.java:22` reconstrói a conexão das ferramentas apenas com host/porta/usuário/banco; opções JDBC como `sslmode` não são propagadas. Uma instalação remota que dependa dessas opções pode ter comportamento de transporte diferente no backup. Não testei servidor remoto nem demonstrei vazamento.

Limites: não realizei teste de carga, auditoria de todos os ramos, revisão visual integral dos materiais audiovisuais ou execução em outro computador físico. Não alterei código, testes, SQL ou documentação; somente criei prova em `.tools` e executei os testes existentes. Não fiz commit ou push nem modifiquei o parecer histórico.

## 4. **Sugestões de Código para Correção (Refactoring Suggestions)**

Trechos abaixo são propostas, não alterações aplicadas.

**A. Preservar consumos pagos em contas legadas mistas**

De — proteção baseada apenas na conta agregada:

```java
op.bloquear(c);
aberta(c, id);
// DELETE de todos os consumos vinculados
```

Para — acrescentar verificação antes de qualquer exclusão, na mesma transação:

```java
try (var p = c.prepareStatement("""
    SELECT EXISTS (
        SELECT 1
        FROM consumossauna s
        JOIN consumos x ON
            (x.codigo_cliente, x.data, x.sequencia) =
            (s.codigo_cliente, s.data, s.sequencia)
        WHERE s.conta_id = ? AND x.pago = TRUE
    )
    """)) {
    p.setLong(1, id);
    try (var r = p.executeQuery()) {
        r.next();
        if (r.getBoolean(1)) {
            throw new IllegalArgumentException(
                "A conta possui consumos pagos e não pode ser excluída."
            );
        }
    }
}
```

Para exclusão individual, conferir o estado do consumo selecionado; não basta a classificação global da conta. Recebimento de conta mista também deve considerar apenas dívida aberta ou ser bloqueado até reconciliação, evitando cobrar novamente parcelas pagas.

**B. Tornar a liquidação da sauna consistente com centavos**

De:

```java
if (recebido.add(desconto).compareTo(conta.total()) != 0) {
    throw new IllegalArgumentException(...);
}
```

Para — caso seja mantida a política de arredondamento final do núcleo:

```java
BigDecimal totalFinanceiro =
    conta.total().setScale(2, RoundingMode.HALF_UP);

if (recebido.add(desconto).compareTo(totalFinanceiro) != 0) {
    throw new IllegalArgumentException(
        "Recebimento mais desconto deve corresponder ao total da conta."
    );
}
```

O controller deve preencher o recebimento com esse mesmo total:

```java
recebido.setText(
    c.total().setScale(2, RoundingMode.HALF_UP).toPlainString()
);
```

Registrar `totalFinanceiro` como dívida financeira da liquidação, preservando os valores originais dos consumos. A alternativa é rejeitar antecipadamente a inclusão que produza total incompatível; a escolha precisa ser consistente e coberta por regressão.

**C. Congelar a cobrança da reserva por competência**

De:

```java
for (int cliente : reserva.clientes()) {
    if (jaGerada(c, reserva, cliente, competencia, -1)) {
        continue;
    }
    // Calcula com o grupo atual.
}
```

Para — **pseudocódigo**, com política conservadora de preservação histórica:

```java
SnapshotGrupo anterior =
    carregarGeracaoDaReserva(c, reserva, competencia);

if (anterior != null) {
    if (!anterior.participantes().equals(reserva.clientes())) {
        throw new IllegalArgumentException(
            "Esta reserva já foi faturada na competência com outro grupo. "
            + "As cobranças existentes foram preservadas."
        );
    }
    continue; // Reserva/competência já gerada integralmente.
}

// Congelar participantes, modalidade, posições e valores numa única geração.
gerarGrupoCompleto(c, reserva, competencia, valores);
```

A verificação deve ocorrer sob o bloqueio existente e abranger controles legados. Uma solução com nova identidade de reserva também é válida, desde que defina vigência e impeça cobrar novamente a mesma competência por simples exclusão/recriação da grade; cobranças já pagas não devem ser reescritas automaticamente.
