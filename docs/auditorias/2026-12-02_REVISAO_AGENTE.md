# Parecer do subagente auditor independente

Data: 02/12/2026. Revisão executada por um subagente com contexto novo,
sem autoria das implementações anteriores. Base: HEAD `c8f4a3f` e alterações
locais de documentação e materiais. As linhas abaixo identificam a versão
auditada, anterior às correções; podem mudar após a refatoração.

Origem: [prompt integral](../prompts/06_SUBAGENTE_AUDITOR_INDEPENDENTE.md).
Esta transcrição consolidada preserva o veredito, os achados, os limites e
as recomendações emitidas na conversa. Não apresenta recomendações como
correções já aplicadas.

## 1. Veredito da Revisão

**Status: 🔴 REPROVADO (NECESSITA REAJUSTE).**

O núcleo possui transações financeiras, rastreabilidade e testes relevantes,
mas o auditor reproduziu três defeitos de integridade e disponibilidade.
A suíte existente permaneceu aprovada sem detectar esses problemas.

## 2. Matriz de Achados e Oportunidades de Melhoria

| ID | Severidade | Arquivo/linha anterior | Categoria | Problema e correção sugerida |
|---|---|---|---|---|
| A-01 | Alta | ProdutoRepository:171; DatabaseCheck:57 | Bug | Produto interno 1 pode ser excluído sem vínculos e impede a próxima inicialização. Proteger os códigos internos no repositório e orientar a interface. |
| A-02 | Média | ClienteRepository:102; ProdutoRepository:95; controllers de cadastro | Bug | Dois cadastros novos consultam o mesmo código disponível; o segundo sobrescreve o primeiro. Separar INSERT de criação e UPDATE de edição, rejeitando conflitos. |
| A-03 | Média | schema.sql:25; RecebimentoRepository:55; EstornoRepository:124 | Bug | Valores altos aceitos perdem centavos em double precision e divergem da trilha numeric, impedindo estorno. Uniformizar BigDecimal/numeric e reconciliar o legado. |
| A-04 | Baixa | produtos.feature:70; inicializacao.feature:8; RunCucumberTest:13 | Teste | Critérios vigentes fora do filtro BDD, incluindo novo cadastro sem sobrescrita e inicialização. Priorizar os critérios atuais e as regressões, separando caracterizações históricas. |

## 3. Análise Detalhada por Eixo

**Arquitetura e Clean Code:** há separação de modelos, serviços, persistência
e interface e reaproveitamento das convenções financeiras. Os controllers
ainda montam dependências e coordenam persistência. A intenção de criação
fica parcialmente na UI enquanto o repositório decide atualizar; isso produz
A-02. ArchUnit verifica quatro regras, sem certificar SOLID integralmente.
O impacto de locks globais no desempenho é risco inferido, não medição.

**Paridade com requisitos:** o escopo é o núcleo confirmado, não os módulos
futuros. D-06 contempla excedente, histórico e ordem inversa de estorno.
A-01 contradiz a condição de prontidão; A-02 viola criação sem sobrescrita;
A-03 impede a correção por estorno em uma borda aceita. Os 172 casos fora
do filtro não equivalem automaticamente a 172 defeitos.

**Testes:** `mvn -B clean test`, via `.tools/validar-entrega.ps1`, terminou
em 02/12 às 18h22min18s -03, em 1min40s, com BUILD SUCCESS. São 302 descobertos,
130 executados (73 JUnit e 57 BDD), 172 ignorados, zero falhas/erros.
Há verificações relevantes de rollback, concorrência financeira, ordem de
estorno, snapshots e divergência da trilha. As três regressões estavam ausentes.

O auditor criou e removeu um esquema UUID em `dante_squash_test`, sem usar
dados da aplicação. A prova independente ficou em `.tools/AuditorProof.java`;
o log da suíte em `.tools/auditor-independente-suite.log`. Resultados:

```text
Exclusão do produto interno 1: true
Inicialização posterior: Dados internos básicos ausentes.
Pré-consulta A: código disponível; pré-consulta B: código disponível.
Após salvar ambos: nome do segundo sobrescreve o primeiro.
Dívida 100000000000000.00; recebimento 99999999999999.99; saldo 0.01.
Pagamento persistido: 9.999999999999998E13.
Estorno: registros divergem da trilha; nenhum estorno confirmado.
```

A-02 reproduz uma intercalação possível de novos cadastros, não edição
intencional. A-03 usa montantes extremos, aceitos na versão auditada, sem
alegação de frequência típica.

**Segurança e exceções:** consultas parametrizadas e rollback são positivos.
Alguns cadastros ainda apresentam mensagens brutas de SQLException; não foi
demonstrado vazamento concreto. Os defeitos comprovados são de integridade e
disponibilidade, não exploração remota. Não houve teste de invasão, carga,
outro computador físico ou certificação de todo o legado. O auditor não
alterou fontes/testes/docs/SQL, não fez commit/push nem regenerou materiais.

## 4. Sugestões de Código para Correção

### A - Produtos internos

De:

```java
String sql = "DELETE FROM produtos WHERE codigo = ?";
```

Para: antes do DELETE, rejeitar códigos `-3`, `-2`, `-1`, `0` e `1` com
mensagem de produto interno obrigatório. Manter a proteção no repositório,
independentemente da tela chamadora.

### B - Intenção de cadastro

De:

```java
if (existeNaConexao(conexao, codigo)) atualizar(conexao, codigo, cliente);
else inserir(conexao, codigo, cliente);
```

Para: `cadastrar` executa somente INSERT; `atualizarCadastro` somente UPDATE,
conferindo a quantidade de linhas. A tela escolhe pela intenção. Conflito
PostgreSQL 23505 rejeita a criação com mensagem apropriada; nunca atualiza.
Preservar geração automática, transações e identidade dos registros.

### C - Dinheiro decimal

De:

```java
double valor = rs.getDouble("valor");
ps.setDouble(indice, valor);
```

Para:

```java
BigDecimal valor = rs.getBigDecimal("valor");
ps.setBigDecimal(indice, valor);
```

Propagar para os modelos e cálculos e substituir as colunas financeiras por
numeric. Definir escala e limites na entrada. Converter apenas as colunas
não recupera centavos perdidos: reconciliar pagamentos, consumos e snapshots
com base na trilha preservada, sem presumir correções de dados adulterados.

## Continuidade

O usuário autorizou as correções em [sua revisão](2026-12-02_REVISAO_USUARIO.md).
O veredito acima é histórico e não deve ser reescrito como aprovação após
mudanças feitas pelo autor. Novas verificações terão registro separado.
