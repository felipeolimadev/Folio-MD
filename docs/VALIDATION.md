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
| Todos os destinos e overlays | Claro/escuro com paleta oliva original; sépia isolado no leitor | Identidade oliva consistente, contraste AA, foco e seleção distinguíveis; dynamic color não pode substituir a paleta por padrão |
| Layout | 320dp, largura típica, expandida, fonte 100/150/200%, título longo, português | Sem clipping de ações, conteúdo acessível, toque >=48dp |
| Lista | 0, 1, muitos artigos, sem thumbnail, título longo, lido/novo | Densidade, scroll até último item, filtros/ordem persistidos conforme contrato |
| Busca | IME aberto, vazio, sem resultado, múltiplos resultados, Back | Campo e resultados utilizáveis, foco restaurado |
| Leitor | Markdown curto/longo, links, tabelas, código, imagens, heading explícito, notas de rodapé | Sem crash ICU, rendering legível, âncoras, posição e progresso corretos |
| Preferências | presets, serif/sans, sépia, tamanho/interlinha | Rótulos completos, persistência, reset |
| Ações | seleção, nota, arquivo/restauração, exclusão, captura | Feedback, confirmação/desfazer conforme contrato; nenhuma duplicação |
| Operações | offline, falha, fila, restart, sync sem OAuth e com conta de teste | Texto local preservado, status honesto, retry seguro |
| Movimento | normal, escala 0, interrupções, IME, Back, navegação rápida | FolioMotion consistente, sem salto, flicker, jank observado, atraso artificial ou foco perdido; escala 0 remove movimentos customizados |
| Vidro seletivo (Vitro) | API 33+ (AGSL), API 31–32 (blur aproximado), claro/escuro, `reduceTransparency` | Contraste AA e paleta oliva preservados em dock e toolbar; `Glass.Identity`/Material opaco quando transparência reduzida ou sem backdrop; sem jank/vazamento de vidro em cards ou corpo do artigo |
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

### ME-04 / ME-05 — Release 37 (18/12/2026)

- Código validado: `a491191f7ec19368cf4b70820ffa807d469cd2a7`; release [`material-37-1`](https://github.com/felipeolimadev/Folio-MD/releases/tag/material-37-1).
- CI [50360584518](https://github.com/felipeolimadev/Folio-MD/actions/runs/50360584518): `validate`, `android-regression` e `publish` concluídos com sucesso.
- `validate`: compile, testes Compose/Robolectric e gravação Roborazzi, galeria HTML, `lintRelease`, `assembleRelease`, `apksigner verify`, `applicationId` e upload dos artefatos aprovados.
- `android-regression`: regressão ICU instrumentada aprovada no emulador API 35.
- ME-04: `isHorizontalRuleText` aceita apenas runs uniformes de pelo menos três marcadores (_, - ou *), com espaços/tabs opcionais. O tratamento ocorre em blocos/parágrafos e blockquotes, nunca no caminho inline. Escapes, code spans, fenced code e marcadores mistos permanecem literais. `MarkdownSeparatorTest` e `MarkdownSeparatorRenderingTest` cobrem classificador e renderização real, incluindo cinco divisores em claro/escuro.
- ME-05: família tipográfica renomeada para “Com serifa”/“Sem serifa”; labels de presets, família e espaçamento não são truncados em largura compacta. `ReaderAppearancePreviewTest` verifica estado selecionado e preview 320dp/200%; `FolioMarkdownSelectionTest` cobre o dock contextual em 320dp/200%, com nota, destaque, remoção e cópia.
- APK: `1.0.19-ci.37.1`, versionCode `37001`, package `com.felipeolimadev.folio.materialexpressive`, 12.309.406 bytes. SHA-256 `1d43ddcbf1de711646c5a72e2e61a68af9338748803632a3ec12eacf13e711dc`.
- Assinatura: APK Signature Scheme v2 verificada; certificate SHA-256 `02d28def3e3756a7f61c6cd98e9511f8c7c80fca9cb81e6606d89c350c21a48d`; certificate SHA-1 `1dba0d71f2a48fb747a7a1821e0d383181296994`. SHA256SUMS e signing.txt publicados na release.
- Limitação conhecida: `MATERIAL_GOOGLE_WEB_CLIENT_ID` não está configurado; a release é offline-only e não oferece login/sync Google Drive.
- Smoke físico no POCO não executado nesta sessão porque o conector do dispositivo não estava disponível. Não inferir validação física a partir do emulador.


### Release 44 — ME-09 / estado verificado em 23/12/2026

- HEAD: `ae0e8e047856c674330fd07c098763a2ba76847c`; release [material-44-1](https://github.com/felipeolimadev/Folio-MD/releases/tag/material-44-1).
- CI [50814568124](https://github.com/felipeolimadev/Folio-MD/actions/runs/50814568124): `validate`, `android-regression` e `publish` success. O job instrumentado executou a regressão ICU no emulador API 35 e concluiu com sucesso.
- `validate` aprovou compile, testes JVM/Compose/Robolectric, gravação Roborazzi, galeria HTML, lintRelease e APK assinado. O relatório HTML extraído do artefato registra **483 testes, 0 falhas e 0 ignorados**; galeria com **91 PNGs**. APK 12.325.798 bytes; SHA-256 `99737e970aba1cc8dab94e8efad4152bdd2af601503a49e493519ece6a1ad678`. Previews ZIP 1.194.759 bytes; signing.txt e SHA256SUMS publicados.
- A implementação ME-09 incluída no release contém paleta oliva sem dynamic color por padrão, FolioMotion centralizado, empty states editoriais, dock compacto com estado selecionado explícito e fade de canvas reforçado (56dp/92%), cards da Biblioteca com intervalo vertical de 8dp e bottom sheets wrap-content.
- **Não validado fisicamente nesta revisão:** instalação/upgrade no POCO, comparação visual clara/escura no aparelho, lista com último artigo totalmente acessível acima do dock, busca com IME/Back, Notas/Arquivo, Ajustes, leitor, navegação rápida/interrupções e escala de animação zero. Tentativas de chamar o conector POCO nesta sessão retornaram erro interno antes de fornecer dados; nenhuma alteração foi feita no dispositivo.
- **Não alegar:** fluidez/jank, frame pacing, consumo/performance ou aprovação física com base apenas em CI, emulador ou previews estáticas. Para fechar ME-09, registrar modelo/API, versão instalada, estados, capturas e resultado de cada fluxo no dispositivo real.
- Limitação independente: sem `MATERIAL_GOOGLE_WEB_CLIENT_ID`, a release é offline-only e login/sync Google Drive não pode ser aprovado.


#### Inspeção amostral das imagens Roborazzi da Release 44 (23/12/2026)

- Artefato `material-validation` do run 50814568124 extraído; galeria de 91 PNGs.
- Conferidas: `library-destination-light.png`, `library-destination-dark.png`, `notes-empty-dark.png`, `archive-empty-dark.png`, `dock-morph-navigation-light.png`, `dock-morph-transition-light.png` e `material-foundation-light.png`.
- Resultado amostral: paleta oliva coerente em claro/escuro, empty states legíveis e dock/fade presentes. A preview da Biblioteca deixa parte do terceiro card atrás do dock na posição inicial; o código usa 128dp de padding inferior nas listas, mas somente o teste de rolagem física confirma que o último item fica integralmente acessível.
- As capturas de morph/dock são estados estáticos e não comprovam a fluidez, continuidade quadro a quadro ou jank. Esses critérios continuam pendentes de inspeção no POCO.
