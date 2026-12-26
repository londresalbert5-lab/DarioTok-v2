# DarioTok (DTk)

Aplicação Android nativa Kotlin + Jetpack Compose para navegar verticalmente em vídeos locais. A app foi concebida para funcionar offline, sem conta, backend ou permissão de Internet.

## Conteúdo deste projecto

- Feed vertical com reprodução automática e toque para pausar/retomar.
- Lê vídeos locais com duração maior que 0 e até 10:00 (10 minutos exactos incluídos).
- Favoritos independentes do feed; vídeos em pastas ocultas continuam acessíveis nos favoritos.
- Anotação pessoal por vídeo.
- Partilha através do menu nativo Android, com URI e permissão de leitura.
- Apagar vídeo com confirmação/autorização do sistema nas versões Android compatíveis.
- Ocultar pastas apenas do feed.
- Tema claro, escuro ou automático.
- Playlists locais: criar, adicionar vídeos, reproduzir e remover da playlist sem apagar o original.
- Contagem local de reproduções e splash DTk animado.
- Câmara e editor permanecem placeholders, conforme o âmbito inicial.

## Preparar no GitHub

1. Descarrega e extrai este ZIP.
2. Abre a pasta extraída. Os ficheiros `settings.gradle.kts`, `build.gradle.kts` e a pasta `app` devem estar directamente nessa pasta.
3. Cria um repositório GitHub vazio.
4. Envia **o conteúdo desta pasta** para a raiz do repositório, incluindo a pasta oculta `.github`.
5. Abre **Actions** e executa `Build DarioTok APK` (ou aguarda a execução automática após o push para `main`).
6. Quando terminar com sucesso, abre a execução e descarrega o artefacto `DarioTok-debug-apk`.

## Estado de validação

As correcções foram aplicadas e o código passou uma verificação de parsing Kotlin sem erros de sintaxe. A compilação Android real (`assembleDebug`) e os testes no telemóvel ainda não foram executados neste ambiente; a primeira execução do GitHub Actions continua necessária para confirmar o APK.
