# Validação e critérios de aceite

## Gates
1. Verificar diff e dependências: somente UI AndroidX oficial, sem alteração não solicitada de dados/assinatura. Compilar Kotlin e testes.
2. JVM/Robolectric: testar estados, callbacks, repositórios, migrações, acessibilidade e registrar Roborazzi claro/escuro. Inspecionar galeria HTML real; nenhuma imagem decorativa serve como evidência.
3. Android instrumentado: executar regressão ICU em API 35 e, quando possível, no dispositivo Android atual; validar classe inicializadora de regex, parsing, links, âncoras, scroll e startup. A publicação depende de validate e android-regression; não publicar se qualquer um falhar ou não executar.
4. LintRelease, assembleRelease, apksigner, applicationId, SHA256. Conferir release alvo e assets (APK, assinatura, manifest, galeria quando disponível).
5. Instalar atualização com assinatura compatível no POCO. Não desinstalar/limpar dados sem autorização; logcat de crash, navegação e interação; publicar resultado real.

## Matriz visual
| Caso | Variantes | Aceite |
|---|---|---|
| Todos os destinos e overlays | Claro, escuro, cores dinâmicas claras/escuras | Contraste AA, sem tokens de legado, foco e seleção distinguíveis |
| Layout | 320dp, largura típica, expandida, fonte 100/150/200%, título longo, português | Sem clipping de ações, conteúdo acessível, toque >=48dp |
| Lista | 0, 1, muitos artigos, sem thumbnail, título longo, lido/novo | Densidade, scroll até último item, filtros/ordem persistidos conforme contrato |
| Busca | IME aberto, vazio, sem resultado, múltiplos resultados, Back | Campo e resultados utilizáveis, foco restaurado |
| Leitor | Markdown curto/longo, links, tabelas, código, imagens, heading explícito, notas de rodapé | Sem crash ICU, rendering legível, âncoras, posição e progresso corretos |
| Preferências | presets, serif/sans, sépia, tamanho/interlinha | Rótulos completos, persistência, reset |
| Ações | seleção, nota, arquivo/restauração, exclusão, captura | Feedback, confirmação/desfazer conforme contrato; nenhuma duplicação |
| Operações | offline, falha, fila, restart, sync sem OAuth e com conta de teste | Texto local preservado, status honesto, retry seguro |
| Movimento | normal, escala 0, interrupções, IME, Back | Sem salto, flicker, jank observado, atraso artificial ou foco perdido |
| TalkBack/teclado | Labels, estado selecionado, headings, Enter/Space | Ordem lógica, alternativa aos gestos, sem labels duplicados |

## Evidência atual
Build 9 passou JVM/previews/lint e publicou, mas apresentou PatternSyntaxException no ICU real. Correção e3d4716; regressão adicionada c810835; build 12 validou JVM/lint/assinatura e publicou manualmente após HTTP 403. POCO abriu biblioteca e artigo Neuralink sem reproduzir o crash durante auditoria escura; não equivale a execução completa de testes instrumentados. Tema claro, seleção, sync, captura, desempenho e animações ainda exigem validação. Registre SHA, run, dispositivo/API, estado, resultado e links; não reutilize resultados de outra revisão como aprovação atual.

### ME-01 — fundação visual (18/12/2026)

- `:app:compileDebugKotlin` e `:app:compileDebugUnitTestKotlin`: aprovados.
- `:app:recordRoborazziDebug`: aprovado; 460 testes JVM/Robolectric, 0 falhas, 0 erros, 0 ignorados.
- Galeria HTML local: 77 PNGs, incluindo as previews da fundação clara e escura.
- `:app:lintRelease`: aprovado localmente; relatório HTML e SARIF gerados em `app/build/reports`.
- CI GitHub Actions #17 (`50305044709`): job `validate` aprovado; compilação, 460 testes, galeria de 77 imagens, lintRelease, assinatura v2 e verificação do `applicationId` aprovados. Release [material-17-1](https://github.com/felipeolimadev/material-expressive/releases/tag/material-17-1) publicada; APK 12,1 MB; certificado SHA-1 `1dba0d71f2a48fb747a7a1821e0d383181296994`.
- Job paralelo `android-regression` (API 35 / ICU) ainda estava em execução no momento deste registro. Smoke físico no POCO ainda não executado. Não inferir aprovação desses gates a partir dos testes JVM.

### ME-02/ME-03 — navegação e biblioteca (18/12/2026)

- O desenho anterior (TopAppBar por destino, NavigationBar oficial full-time e busca state-based com ExpandedFullScreenSearchBar) está superseded pela revisão normativa do proprietário: preservar a composição original do Folio com componentes oficiais Material 3 Expressive. Registro mantido apenas como histórico; não é critério vigente.
- Composição vigente (commits bd99927, 7292862, 225e753, 9958763; release 22 / `08499e7`): cabeçalho compacto "Folio" com contador "N para ler", botões +/ajustes, linha de filtro/ordenação, cards editoriais com miniatura à direita, dock flutuante Biblioteca/Notas/Arquivo, botão de busca que abre o overlay full-screen já validado, morphing para o progresso de leitura e espaço inferior reservado em Notas/Arquivo. `MaterialNavigationTest` cobre seleção/acionamento das abas em 320dp e fonte 200%.
- CI [50328107719](https://github.com/felipeolimadev/Folio-MD/actions/runs/50328107719) (HEAD `08499e7`): `validate` aprovado (compilação, testes JVM/Robolectric, galeria de previews, lintRelease, assinatura v2 e applicationId) e `publish` aprovado, gerando a release [material-22-1](https://github.com/felipeolimadev/Folio-MD/releases/tag/material-22-1) com 79 PNGs na galeria (`1c13ed1e16bd82652426a076e4ac099d7b6dabcf23a41ce0912ae26410dcfbbd`).
- Smoke físico da Release 22 no POCO X8 Pro: Biblioteca, Notas, Arquivo, busca full-screen (Tudo, "Neuralink" → 1 resultado), Back/IME, abertura do artigo Neuralink e retorno, tema claro e fonte 200% aprovados. Não coberto: acesso integral do último item sob o dock, estado LIDO, exclusão, organização, ajustes, captura e Drive/OAuth.
- `android-regression`: **não aprovado**. Causa raiz: emulador sem aceleração de hardware no runner (`-accel off` rejeitado pelo emulador 37.3.10). Não é bloqueio de código; correção do workflow em validação de execução.

## Comandos de referência
`bash gradlew --no-configuration-cache :app:compileDebugKotlin :app:compileDebugUnitTestKotlin`
`bash gradlew --no-configuration-cache --rerun-tasks :app:recordRoborazziDebug`
`bash gradlew --no-configuration-cache :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.felipeserver.nous_readitlater.ReaderAnchorAndroidTest`
`bash gradlew --no-configuration-cache :app:lintRelease :app:assembleRelease`
Use configuração de assinatura segura para release. Relatórios em material-validation e material-expressive-apk; galeria HTML gerada por tools/build_preview_gallery.py.

### ME-04 follow-up — renderer Markdown (18/12/2026)

- Runs válidos: um único marcador uniforme (_, - ou *) repetido pelo menos três vezes; espaços/tabs internos são aceitos. Misturas como _-* não são separadores.
- A detecção ocorre em bloco/parágrafo e blockquote, nunca no caminho inline. Escapes, code spans e blocos de código permanecem literais.
- MarkdownSeparatorTest cobre regras, escapes, HTML, texto em palavras, runs mistos/espaçados e strings com aparência de code.
- MarkdownSeparatorRenderingTest verifica cinco divisores em claro/escuro, blockquote, texto escapado, inline/fenced code e grava imagens Roborazzi para a galeria HTML.
- O job publish deve depender de validate e android-regression. O follow-up ainda não foi validado; Release 26 é evidência somente do commit 5517bb0, não destas alterações.
- O SDK Android local e o conector Poco_X8_Pro não estavam disponíveis nesta sessão; testes, previews, lint, APK assinado, regressão instrumentada e smoke físico continuam pendentes para o follow-up.
