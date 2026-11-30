# Validação do núcleo após a gravação

Execução de 26/11/2026, concluída às 21h01 (America/Sao_Paulo), com
`mvn clean test`. JDK 25.0.4, compilação release 21, Maven 3.9.16,
JavaFX 21.0.11 e PostgreSQL 17.12 local em banco exclusivo de testes.

Resultado: **BUILD SUCCESS, 104 executados e aprovados, zero falhas/erros**.
Surefire descobre 279 itens e apresenta 175 ignorados: os 220 casos do catálogo
BDD são descobertos, mas somente 45 estão marcados `@automatizado`.

| Grupo sem sobreposição | Executados/aprovados |
|---|---:|
| Serviços, configuração e inicialização (JUnit) | 38 |
| Interface/navegação com substituto JDBC (JUnit) | 5 |
| Dependências arquiteturais e métodos próprios (ArchUnit/JUnit) | 4 |
| Repositórios e prontidão do esquema com PostgreSQL (JUnit) | 11 |
| Fluxo principal pela interface e PostgreSQL reais (JUnit) | 1 |
| Aceitação BDD com PostgreSQL real (Cucumber) | 45 |
| Total | 104 |

## Escopo e evidências

- XML `TEST-*.xml` e `maven.log` preservam o resultado completo.
- `cucumber.json` e `cucumber.xml` preservam os 45 casos executados.
- Os grupos de arquitetura verificam dependências dos modelos, repositórios
  e serviços e ausência de métodos estáticos próprios não sintéticos de
  produção. Não constituem certificação de toda Clean Architecture/SOLID.
- O fluxo principal usa os formulários reais para criar cliente e produto,
  registrar consumo, conferir seu valor unitário/quantidade e retornar ao início.
  A gravação opcional tem [registro próprio](../2026-11-26-revisao-interface/README.md).
- A prontidão verifica oito tabelas, suas colunas usadas e os registros internos
  de cliente/produtos. Não inventa valores de sauna/squash; esses módulos ainda
  estão fora do núcleo concluído.

As quatro categorias obrigatórias possuem testes executados, com os limites
acima. O fluxo financeiro completo de quitação ainda não foi concluído e não
é demonstrado por esta aprovação. Os 175 casos fora do filtro continuam
pendentes; não apresentá-los como aprovados. As decisões sobre excedentes e
estorno foram encaminhadas ao usuário, sem adoção de resposta presumida.

Os avisos de acesso nativo/Unsafe do JavaFX em JDK 25 e o uso atual de Surefire
sem fork aparecem no log. Não houve falha de execução por esses avisos.
Não houve push ou publicação de materiais.
