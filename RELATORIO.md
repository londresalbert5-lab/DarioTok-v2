# Relatório técnico - DarioTok (26/12/2026)

## Estado
**APK compilado com sucesso no GitHub Actions** (execução 51944593636, 6 testes + `assembleDebug`).
A primeira execução (51944378591) falhou pelo problema 14. A app ainda não foi testada num telemóvel.

## Problemas e correcções (encontrados por leitura do código)
| # | Problema | Efeito | Correcção |
|---|---|---|---|
|1|Import de `MediaItemThatDoesNotExist`|Não compila|Removido|
|2|Chamada a `DarioTokAppBrokenEntry()`|Não compila|`DarioTokApp()`|
|3|Faltavam imports `verticalScroll` e `rememberScrollState`|Não compila|Adicionados|
|4|`namespace` `com.dariotok.app.broken`|Fecha ao abrir|`com.dariotok.app`|
|5|Consulta limitada a 60000 ms|Só vídeos até 1 min|600000 ms|
|6|Gravava lista vazia de pastas ocultas|Perdia a escolha ao reabrir|Grava a lista real|
|7|"Remover desta playlist" não removia|Função sem efeito|Remove o vídeo|
|8|Android 10: não repetia a eliminação após autorização|Vídeo não era apagado|Repete a eliminação|
|9|Contagem/reprodução presa à posição|Após apagar, o vídeo seguinte podia não tocar|Ligada ao player|
|10|`PlayerView` mantinha o player antigo|Ecrã preto após apagar|Actualiza o player|
|11|Coração só adicionava|Não se podia desmarcar|Alterna (confirme se é o que quer)|
|12|Favoritos vazios em reprodução|Sem botão para voltar|Volta à lista|
|13|Mudar favoritos saltava para o vídeo inicial|Posição perdida|Só posiciona ao abrir|
|14|`when` da barra inferior sem o caso `PLAYLIST` (só apareceu na compilação real)|Não compilava|Caso acrescentado; não altera o que se vê|

## Prevenção
- Java e Kotlin fixados em 17 (evita conflito de versões JVM).
- Workflow: `gradle-build-action` (obsoleto) trocado por `gradle/actions/setup-gradle@v4`; corre testes e depois compila.
- Lógica testável movida para `Logic.kt`. Layout, cores e textos não foram alterados.

## Testes
**Executados:** 6 testes JUnit da lógica, na JVM, com um `Clip` simplificado: **6 passaram**.
Verificação de sintaxe: sem erros (não verifica tipos nem bibliotecas Android).

Cobrem: limite de 10 minutos, alternar favorito, nome de pasta, formato de duração.

No GitHub Actions, o passo de testes unitários e a compilação do APK terminaram com sucesso.

**Não testado:** interface, permissões, MediaStore, player, apagar, partilha, playlists, anotações, pastas ocultas, tema.

## Lista para testar no telemóvel
- [ ] A app abre e pede acesso aos vídeos
- [ ] Feed reproduz; tocar pausa e retoma
- [ ] Vídeo de 5 minutos aparece
- [ ] Favoritar, desfavoritar, abrir e voltar
- [ ] Anotar, fechar a app, reabrir
- [ ] Ocultar pasta, fechar a app, reabrir
- [ ] Criar playlist, adicionar, reproduzir, remover
- [ ] Partilhar
- [ ] Apagar (e cancelar)
- [ ] Temas claro, escuro e automático

## Nota
`AUDITORIA.md` é o relatório anterior; várias afirmações dele não correspondiam ao código recebido.
Câmara e Editor continuam como placeholders, como no original.
