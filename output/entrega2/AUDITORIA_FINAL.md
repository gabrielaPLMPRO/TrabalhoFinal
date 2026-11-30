# Conferência final dos materiais preparados

Data: 26/11/2026. Pacote: `TrabalhoFinal-Entrega2.zip`, SHA-256
`ed724c084977a4fcc7eb4086f79cb47da9a40370eb7910e90304511693702800`.

| Exigência | Evidência conferida |
|---|---|
| Código, organização e requisitos | Fontes JavaFX em model/service/repository/controller/ui; núcleo de quatro módulos descrito no relatório; manifesto compara 439 arquivos entre workspace, ZIP e extração |
| Configuração, dependências e banco | README, pom.xml, esquema de dez tabelas e scripts; migração reaplicada nas duas bases locais com sucesso |
| Fluxo principal e interface | TelaLoaderTest e gravação aprovada em docs/validacao/2026-11-26-fluxo-completo: cadastro, consumo, pagamento/desconto, cancelamentos e estorno |
| Banco e arquitetura | Testes de repositórios/prontidão/recebimento/estorno com PostgreSQL real e quatro regras ArchUnit; XML da suíte completa |
| BDD executável e rastreável | 57 casos selecionados de US-01 a US-04; features em português e passos Cucumber reais; execução separada aprovada |
| Estorno e justificativa | D-06 em docs/DECISOES_ENTREGA_2.md; motivo, histórico e ordem inversa de confirmação; excedente rejeitado; rollback, concorrência e trilha inválida testados |
| Relatório técnico | PDF de oito páginas e HTML em output/pdf, com metodologia, IA, melhorias, requisitos, testes/resultados, dificuldades, limitações e referências; páginas renderizadas e conferidas |
| Vídeo | demonstracao-entrega2.mp4, 3 min 20,6 s, sem áudio: contexto, aplicação, testes/BDD reais e melhorias; decodificação integral sem erros e quadros conferidos |
| Pacote reproduzível | ZIP/CRC/SHA-256 verificados; extração nova compilada do zero e 130 testes aprovados; XML confirma user.dir na extração; registro em validacao-pacote-final |
| Limites e autoria | Módulos de continuidade não migrados, 172 casos fora do filtro e ausência de revisão humana/teste em outra máquina física declarados |
| Restrição de publicação | Nenhum push, publicação ou envio de materiais a plataformas de vídeo realizado |

Os 57 BDD integram os 130 testes da suíte completa: são 73 JUnit e 57 BDD,
zero falhas/erros. Não somar a execução separada do BDD ao total. Testes
independentes de PostgreSQL não são apresentados como equivalentes aos testes
com banco real. A revisão e a compreensão do material pelos integrantes
permanecem necessárias antes da apresentação acadêmica.

Esta conferência permanece fora do ZIP para não alterar o pacote identificado
e testado. Os materiais estão preparados para revisão do grupo no escopo
documentado, sem alegação de migração integral do sistema legado.
