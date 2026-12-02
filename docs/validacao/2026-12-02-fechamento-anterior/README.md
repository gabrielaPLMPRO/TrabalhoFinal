# Validação do pacote de fechamento do núcleo

> Histórico anterior às correções da auditoria. O hash e os 130 aprovados
> desta pasta identificam o pacote então testado, que foi substituído.
> O pacote atual tem registro externo em output/entrega2/validacao-pacote-2026-12-02.

Esta pasta registra a conferência externa do ZIP de 02/12/2026. O resultado,
hash e contagens finais estão em `resultado.json`; o log da execução real é
`maven.log` e os relatórios preservados estão em `suite-completa/`.

O ZIP foi extraído em uma pasta nova:
`.tools/validacao-pacote-2026-12-02/TrabalhoFinal`. Nessa raiz foi executado
`mvn -B clean test`, usando JDK 25.0.4, Maven 3.9.16 e PostgreSQL local,
exclusivamente na base `dante_squash_test`. Não houve cópia de classes compiladas
do workspace. A propriedade `user.dir` nos XML identifica a extração testada.

A conferência compara todos os arquivos do manifesto entre workspace, ZIP e
extração, verifica CRC e SHA-256, exclusão de ferramentas/credenciais e sintaxe
dos scripts alterados. Os links locais dos Markdown também foram conferidos.
`auditoria-contexto.json` registra o inventário, os commits e a classificação BDD.

Os 57 BDD integram a suíte completa; não são somados novamente aos 130.
Os 172 casos ignorados não são aprovações. A divisão e as limitações estão em
`docs/auditorias/2026-12-02_FECHAMENTO_NUCLEO.md` dentro do ZIP.

Esta é uma extração limpa na mesma máquina, usando as ferramentas, cache Maven
e servidor PostgreSQL locais. Não comprova instalação offline, outro computador
físico ou revisão dos integrantes. Esses itens permanecem sob responsabilidade
do grupo. O núcleo inclui os quatro módulos confirmados; módulos futuros não
foram migrados nesta revisão.

O registro permanece fora do ZIP para não modificar o arquivo cujo hash foi
testado. Depois desta validação, qualquer mudança no pacote exige uma nova
verificação. Nenhum commit, push ou publicação foi realizado nesta revisão.
