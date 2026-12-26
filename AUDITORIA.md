# Revisão de correcções — DarioTok (DTk)

## Correcções aplicadas

- Corrigida a declaração Kotlin incompleta de `selectedClipId` e removida a selecção persistente que contaminava o feed.
- Consulta MediaStore adaptada: `RELATIVE_PATH` em Android 10+ e caminho `DATA` em Android 8/9.
- Filtragem defensiva de duração: `duration > 0` e `duration <= 600000` ms; exactamente 10:00 é incluído.
- Permissões de leitura de vídeos por versão; armazenamento de escrita solicitado em Android 8/9 para a operação de apagar.
- Eliminação com autorização do sistema em Android 10/11+ conforme API, resultado/cancelamento visível e limpeza de favoritos, anotação, visualizações e referências de playlists apenas após sucesso.
- Lifecycle do player através de `LocalLifecycleOwner`; pausa em `ON_PAUSE` e retoma em `ON_RESUME`.
- Só a página activa do pager cria/prepara um player; páginas inactivas não mantêm players preparados.
- Favoritos têm modo de reprodução próprio e não reintroduzem vídeos de pastas ocultas no feed.
- Partilha usa `EXTRA_STREAM`, `ClipData` e permissão de leitura.
- Toque no vídeo alterna pausa/continuação.
- Playlists locais implementadas: criar, adicionar, reproduzir e remover item sem apagar o ficheiro.
- Contador local de reproduções e splash DTk animado adicionados.
- Aplicadas dependências explícitas para lifecycle-compose, animation e core-ktx.
- Workflow GitHub Actions continua a usar Java 17, Gradle 8.10.2 e `assembleDebug`.

## Verificações executadas

- Parsing Kotlin com `kotlinc`: não foram encontrados erros de sintaxe (`expecting`, tokens inesperados ou erros de parsing). O compilador isolado não tem classpath Android/Compose e, por isso, emite referências não resolvidas; isto não é uma compilação Android.
- A compilação Gradle/Android não foi executada neste ambiente, que não dispõe de Gradle/Android SDK configurado.
- Não foi feito teste em dispositivo físico/emulador.

## Riscos que ainda exigem validação no GitHub/dispositivo

1. Executar o workflow e corrigir qualquer erro de compilação real que surja com o classpath Android.
2. Testar acesso total e parcial à galeria no Android 14+.
3. Testar autorização/cancelamento de apagar em Android 10+ e permissão em Android 8/9.
4. Testar partilha, reprodução em background/retorno e consumo de memória no dispositivo.
5. Confirmar insets e aparência no Android 15.

**Conclusão:** correcções de código e funcionalidades auditadas foram aplicadas no pacote. O projecto está preparado para ser enviado ao GitHub para a primeira compilação, mas não é correcto afirmar que o APK já foi compilado ou testado.
