# Changelog — Material Expressive

Registro factual e incremental. As entradas anteriores à revisão normativa de 18/12/2026 foram preservadas por rastreabilidade, inclusive referências históricas ao upstream; elas não são instruções de design vigentes. Consulte [DESIGN](docs/DESIGN.md) e [TODO](TODO.md) para a direção atual.

<!-- NOUS-CHANGELOG-ENTRIES -->

### 23/12/2026 — expansão visual da busca do dock

- Corrigido o fundo opaco da lupa com Vitro.
- A lupa se alarga até formar uma barra antes de abrir a busca oficial em tela cheia. A redução de movimento mantém a abertura sem animação.
- Adicionados previews dos estados recolhido, intermediário e expandido em claro e escuro, além de teste de abertura com movimento reduzido.

### 23/12/2026 — Vitro nas ações superiores do leitor

- Voltar, Tipografia, Lido e Mais opções passam a usar Vitro individualmente quando habilitado, com fallback Material e transparência reduzida.
- Adicionados previews claro/escuro e testes de interação. Validação completa e publicação dependem do CI.
- [material-expressive-me09-library-density-20261218-04] [main] **Validado por CI:** reduz o espaço inferior entre cards editoriais da Biblioteca de 12dp para 8dp, preservando o padding interno e a composição. CI 50381705059 passou; ainda aguarda smoke físico no POCO. Não publicado.
- [material-expressive-me09-dock-fade-20261218-03] [main] **Em validação:** aplica fade vertical com o canvas semântico atrás do dock flutuante, mantendo as cápsulas separadas e evitando que títulos da lista apareçam nos intervalos transparentes. CI 50381705059 aprovou o fade inicial de 44dp/72%; variante reforçada de 56dp/92% em 9aa5950 aguarda nova CI. Não publicado.
- [material-expressive-me09-dock-sheet-20261218-02] [main] **Em validação:** dock usa altura compacta prevista e cores selecionadas oliva explícitas; folhas pequenas passam a envolver o conteúdo, com altura máxima e teste Roborazzi de formulário de link em claro/escuro. CI 50378975290 aprovado para HEAD 76ba689; fade adicional do dock em aa286345 aguarda CI. Não publicado.
- [material-expressive-me09-visual-motion-20261218-01] [main] **Em andamento — acabamento visual e movimento:** restaura a paleta oliva original do Folio como padrão Material 3 (dynamic color deixa de substituir a identidade por padrão), centraliza transições customizadas em FolioMotion com suporte a reduce motion e melhora estados vazios editoriais. Inclui testes de valores semânticos da paleta. Validação Android/Roborazzi/CI pendente; não publicado.
- [material-expressive-me05-20261218-01] [main] **Tipografia e seleção:** substitui nomes incorretos/internos das fontes por “Com serifa” e “Sem serifa”; permite que títulos, presets, família tipográfica e espaçamento entre linhas quebrem linha em vez de truncar; adiciona estado selecionado verificável para família e interlinha. Novos cenários 320dp/200% cobrem a folha tipográfica e o dock contextual (nota, destaque, remover destaque e copiar). Não altera persistência nem redesenha o leitor. CI `50360584518` aprovou testes, Roborazzi, lint, APK assinado, regressão Android e publicação em `material-37-1`. OAuth Web client ausente: build offline-only.
- [material-expressive-me04-hardening-20261218-01] [main] **Correções:** endurece o fallback do separador Markdown para runs uniformes de três ou mais marcadores, com espaços/tabs opcionais; preserva escapes e code spans; cobre parágrafos e blockquotes; adiciona testes e previews Roborazzi claro/escuro. CI `50360584518` aprovou validate + android-regression + publish; incluído na Release `material-37-1`.
- [material-expressive-preserve-folio-20261218-01] [main] **Direção aprovada:** cancela redesign visual do leitor, restaura no código a composição original da Biblioteca (cabeçalho compacto, dock flutuante Material, busca full-screen acionada pelo dock, cards editoriais, filtros compactos), reserva espaço inferior em Notas/Arquivo e adapta testes/previews. Commits bd99927, 7292862, 225e753, 9958763. CI e APK validados/publicados na Release `material-37-1`; smoke físico desta revisão não executado (dispositivo indisponível nesta sessão).

- [material-expressive-me02-me03-20261218-01] [main] **Navegação e Biblioteca:** Substitui o dock flutuante das telas principais por TopAppBar/NavigationBar oficiais; adiciona busca state-based com ExpandedFullScreenSearchBar, retorno à aba de origem e suporte a Back; reorganiza artigos em ListItem Expressive, FilterChip com contagens, filtros de coleções/tags e menu de ordenação; atualiza previews e adiciona teste de navegação a 200% em 320dp. compileDebugKotlin local aprovado; testes, lint, galeria, release assinada e smoke test físico aguardam CI/dispositivo.

- [material-expressive-foundation-20261218-01] [main] **Design:** Substitui a paleta herdada por MaterialExpressiveTheme com cores dinâmicas e fallback claro/escuro acessível; isola as cores de destaque do leitor, aplica tokens oficiais de formas e tipografia, centraliza o MotionScheme e remove recursos cromáticos de template sem uso. Validação local e CI #17 (`50305044709`) aprovadas: 460/460 testes, `lintRelease`, assinatura v2 e `applicationId` conferidos; galeria HTML com 77 previews. Release [material-17-1](https://github.com/felipeolimadev/material-expressive/releases/tag/material-17-1) publicada com APK de 12,1 MB e fingerprints. Regressão Android ICU API 35 permanece em execução paralela.

- [material-expressive-docs-20261218-01] [main] **Design:** Reescreve a documentação normativa e o vault de referência para a segunda migração Material 3 Expressive, com especificações de telas, movimento, acessibilidade, validação e roadmap. Nenhuma alteração no aplicativo ou APK nesta revisão.

- [material-expressive-validation-20261218-01] [main] **Release validado:** CI #16 (`50296530462`) publicou `material-16-1`: APK 12,1 MB, `applicationId` conferido, assinatura v2 verificada (SHA-1 `1dba0d71f2a48fb747a7a1821e0d383181296994`), 456/456 testes JVM/Robolectric, lint aprovado e galeria HTML com 75 previews. Regressão instrumentada ICU API 35 continua em execução paralela; Drive OAuth permanece offline até configurar `MATERIAL_GOOGLE_WEB_CLIENT_ID`.

- [material-expressive-previews-20261218-02] [main] **Previews:** Força a execução de `recordRoborazziDebug` para evitar capturas omitidas por cache `UP-TO-DATE` e inclui também os screenshots de teste como fallback da galeria HTML. Validado no CI 50296530462: 75 PNGs, galeria HTML e ZIP publicados.

- [material-expressive-android-icu-20261218-04] [main] **CI Android:** Executa a regressão ICU em paralelo, sem bloquear a publicação do APK validado por JVM/Robolectric, lint e assinatura; usa imagem `default` menor e timeout ampliado. CI 50296530462 publicou o APK após validação principal; regressão instrumentada continua em execução paralela.

- [material-expressive-android-icu-20261218-03] [main] **CI Android:** Aplica explicitamente `packages: platform-tools` ao setup do job de emulador, evitando a instalação obsoleta do pacote SDK `tools`. Setup `platform-tools` concluído com sucesso no CI 50296530462; teste instrumentado continua em execução.

- [material-expressive-android-icu-20261218-02] [main] **CI Android:** Corrige a instalação do SDK no job instrumentado, deixando o `android-emulator-runner` gerenciar a imagem API 35 e instalando apenas `platform-tools` no setup base. Setup do SDK validado no CI 50296530462; teste instrumentado continua em execução.

- [material-expressive-android-icu-20261218-01] [main] **Compatibilidade Android:** Escapa chaves literais na regex de âncoras explícitas Markdown para evitar falha do ICU Android e executa uma regressão instrumentada em emulador API 35 antes de publicar; o job limita o setup do SDK a `platform-tools` e deixa o runner instalar a imagem do emulador. Regex corrigida e compilada; teste instrumentado Android API 35 continua em execução no CI 50296530462.

- [material-expressive-previews-20261218-01] [main] **Previews:** Gera uma galeria HTML a partir das capturas Robolectric e publica `Material-Expressive-Previews.zip` junto ao APK e aos fingerprints. Validado no CI 50296530462: 75 capturas Robolectric e ZIP da galeria anexado ao release.

- [material-expressive-signing-20261218-01] [main] **Correções:** Exige o keystore Material apenas em tarefas que geram ou distribuem APK/AAB; compilação, testes JVM e previews não dependem da chave. Validado no CI 50296530462: APK Release 12,1 MB, assinatura v2 verificada e pacote conferido.

- [material-expressive-cleanup-20261218-01] [main] **Independência:** Remove assets e ferramentas de UI herdados e não utilizados, atualiza créditos, identidade visual, OAuth para o applicationId independente e exige a chave própria de assinatura nos builds distribuíveis. Validado no CI 50296530462: 456/456 testes JVM/Robolectric, lint Release e publicação concluídos.

- [material-expressive-diagnostic-20261218-01] [main] **Testes:** Adiciona rastreamento temporário da rota de links internos e da árvore semântica da navegação para isolar as cinco falhas Robolectric remanescentes. Diagnóstico temporário; validação CI pendente.

- [material-expressive-20261218-01] [main] **Correções:** Adiciona teste isolado do renderer Markdown no host de seleção e melhora a semântica das abas; a barra final foi consolidada em `NavigationBar`/`NavigationBarItem` no commit seguinte. Validado no CI 50296530462: renderer e semântica de navegação aprovados na suíte de 456 testes.

- [folio-capture-098] [main] **Biblioteca:** Amplia a área de atribuição de coleções e tags para a linha inteira, com semântica única de checkbox; mantém renomear/excluir como ações independentes e desativa a atribuição durante edição. Validação CI pendente.

- [folio-capture-097] [main] **Acessibilidade:** Expõe foco de teclado explícito nos controles de busca e ações do leitor; amplia cobertura para ativação por Enter e Espaço. Validação CI pendente.

- [folio-capture-096] [main] **Testes:** Inclui os testes de timeline e MediaSession no escopo JVM do leitor e associa as fontes de narração ao grupo reader. Validado no CI 50038842239 (41/41 no escopo, 11/11 testes de narração/MediaSession); a suíte full do push 50038456128 teve 10 falhas em outras frentes. Validação física permanece pendente.

- [folio-capture-095] [main] **Anotações:** Adiciona cor semântica persistida e sincronizada aos destaques, com migração Room 15→16 e compatibilidade com payloads antigos; alterações de cor preservam citação e comentário associado.

- [folio-capture-094] [main] **Biblioteca:** Expõe ReadingFilter para a sheet modular e alinha seleção visual de chips e edição de rótulos aos contratos GlassChip/GlassTextField do Design System. Validação pendente.

- [folio-capture-093] [main] **Biblioteca:** Adiciona gestão global e por artigo de coleções/tags, filtros combináveis e acesso contextual na lista. Validação pendente.

- [folio-capture-092] [main] **Testes:** Tipagem explícita do fixture de busca de biblioteca grande para compatibilidade com o compilador Kotlin 2.2. CI pendente.

- [folio-reader-text-004] [main] **Leitor:** Adiciona pesquisa de definição e handoff de tradução ao dock de seleção, com envio explícito apenas do trecho, limites de tamanho e preservação do original. Validado no CI 50027100192 (4/4 JVM; previews claro/escuro).

- [folio-capture-090] [main] **Busca:** Adiciona índice local SQLite FTS4 para artigos, notas e destaques, com migração 14→15, atualização transacional, snippets, ranking por relevância e reconstrução do índice. Validação CI pendente; interface global/navegação serão fase seguinte.

- [folio-capture-089] [main] **Leitor:** Alinha a paleta semântica Folio ao tema Sépia em claro/escuro, incluindo superfícies, texto e materiais de vidro; preset Editorial passa a corresponder ao padrão de 17sp. Validação pendente.

- [folio-capture-088] [main] **Leitor:** Adiciona presets tipográficos Editorial/Compacto/Relaxado e tema de leitura Sistema/Sépia persistido separadamente do tema global, com paleta adaptativa claro/escuro e controles acessíveis/roláveis. Validação pendente.

- [folio-capture-087] [main] **Testes:** Reconstrói fixtures de migração Room v5–v11 removendo apenas colunas introduzidas depois da versão-alvo, preservando dados e mantendo migrations de produção estritas. Validado no CI 50012720023 (32/32) e na suíte completa 50013249544 (326/326 JVM).

- [folio-capture-086] [main] **Biblioteca:** Persiste favoritos no Room (migração 12→13), sincroniza isFavorite como campo independente e substitui o estado efêmero no leitor. Validado na suíte completa 50013249544 (326/326 JVM).

- [folio-capture-085] [main] **Confiabilidade:** Limita o cache AST Markdown a 128 entradas e 32 MiB; substitui listFiles+sort global por seleção streaming top-K com memória O(128), sem seguir symlinks. Validado no CI 50009484463 (14/14 JVM).

- [folio-capture-084] [main] **Confiabilidade:** Adiciona revisões monotônicas locais ao artigo e a cada variante processada para rejeitar mutações ABA durante reprocessamento; migração Room 11→12 preserva dados existentes. CI pendente.

- [folio-capture-083] [main] **Segurança:** Gera nonce OIDC aleatório por tentativa de login, envia ao Credential Manager e exige correspondência exata no ID Token após verificar RS256, bloqueando replay entre tentativas. Validado no CI 50007322492 (316/316 JVM, zero falhas/erros/skips).

- [folio-capture-082] [main] **Segurança:** Verifica a assinatura RS256 do Google ID Token antes dos claims; usa JWKS HTTPS fixo, cache em memória limitado por Cache-Control/Age, refresh de kid desconhecido e transporte sem redirects/credenciais. ID Token não é persistido. Validado no CI 50004914864 (310/310), 50005219395 (313/313) e full CI 50007322492 (316/316 JVM).

- [folio-capture-081] [main] **Validação:** Fase26 picture/srcset aprovada na suíte JVM completa 50004914864 (310/310, zero falhas/erros/skips); preservação de raw keys e resolução HTTPS verificadas. Validação física ainda pendente.

- [folio-capture-080] [main] **Confiabilidade:** Preserva o contexto picture entre nós HTML da AST e mantém a referência original como chave de armazenamento/sincronização, verificando separadamente a URL absoluta de fetch. CI pendente.

- [folio-capture-079] [main] **Segurança:** Restringe source[srcset] ao contexto picture e rejeita descritores srcset de largura/densidade zero, evitando capturar fontes HTML fora do contexto de imagem. Validação CI pendente.

- [folio-capture-078] [main] **Confiabilidade:** Remove o marcador de retry quando o fetch de preview é cancelado e preserva a decodificação única de entidades HTML em meta/img[src], permitindo nova tentativa no mesmo artigo. Validado no CI 50001048439 (292/292 JVM).

- [folio-capture-077] [main] **Segurança:** Protege o download de previews OG com o fetcher HTTPS/DNS público limitado, valida MIME/bytes, reencoda capas em JPEG de até 512 px/512 KiB e mantém COVER_REF raster-only no Drive V2. Validado no CI 50000370324 (291/291 JVM).

- [folio-capture-076] [main] **Segurança:** Estende o fail-closed do rasterizador SVG para dimensões root zero/negativas mesmo quando o eixo oposto é percentual; usa viewBox para dimensões percentuais, preserva a proporção nativa para dimensões numéricas e corrige o import do teste de viewport. Validado no CI 50000370324 (291/291 JVM).

- [folio-capture-075] [main] **Segurança:** Rejeita viewport SVG com dimensão explicitamente zero mesmo quando há viewBox válido; adiciona cobertura de escala integral do bitmap. Validado no CI 50000370324 (291/291 JVM).

- [folio-capture-073] [main] **Offline:** Rasteriza SVG estático remoto para PNG limitado, normaliza o viewport para ocupar o bitmap sem alterar a proporção, preserva a referência Markdown original e bloqueia SVG bruto/MIME falsificado em todas as entradas do media store V2. AndroidSVG 1.4 (Apache-2.0); gate raster-only validado no CI 49996490761 (269/269 JVM) e rasterização/viewport no CI 50000370324 (291/291 JVM).

- [folio-capture-072] [main] **Offline:** Captura imagens HTML com data-srcset, preservando descritores e promovendo o conjunto para srcset apenas quando todas as variantes estão persistidas localmente. CI direcionado 49993793856 SUCCESS (34/34) e suíte JVM completa 49993858839 SUCCESS (267/267, zero falhas/erros/skips).

- [folio-capture-071] [main] **Validação:** Confirma definições reference-style multiline e em blockquotes, com fences por profundidade e preservação de hyperlinks compartilhados. CI 49990128608 aprovado (263/263 JVM).

- [folio-capture-070] [main] **Markdown:** Suporta definições reference-style multiline e dentro de blockquotes com resolução quote-depth-aware. Validado no CI 49990128608 (263/263 JVM).
- [folio-capture-069] [main] **Sync:** Recupera conflitos permanentes de IDs reservados de mídia tardia sem sobrescrever objetos remotos; verifica ID/nome/MIME/bytes antes de aceitar 409 como idempotente. Validado no CI 49989492500 (261/261 JVM).
- [folio-capture-068] [main] **Storage:** Retém recibos terminais pelo período definido e remove até 32 marcadores zero-byte expirados por varredura, sem seguir symlinks ou apagar recibos saudáveis. Validado no CI 49989492500 (261/261 JVM).
- [folio-capture-067] [main] **Offline:** Captura imagens HTML img[data-src], substituindo o src placeholder ou promovendo data-src para src somente quando há cópia local; preserva a referência lazy original para storage e sync. Validado no CI 49989492500 (261/261 JVM).
- [folio-capture-066] [main] **Segurança:** Confirma ID, nome, MIME e bytes dos objetos do Drive antes de aceitar um 409 como publicação idempotente; colisões de metadados preservam o objeto remoto e rotacionam o ID. Validado no CI 49989492500 (261/261 JVM).

- [folio-capture-065] [main] **Offline:** Captura somente video[poster] como imagem offline; exclui video[src]/srcset e fontes internas do vídeo, preservando source[srcset] em picture. Validado no CI 49986018229 (251/251 JVM).

- [folio-capture-064] [main] **Validação:** Decodificação de character references HTML em URLs offline aprovada no CI 49984100555 (250/250 JVM), incluindo preservação da chave raw e sincronização entre bibliotecas.

- [folio-capture-063] [main] **Offline:** Decodifica character references HTML na URL de fetch, mantendo a referência original como chave local e de sincronização. Validação pendente.

- [folio-capture-061] [main] **Validação:** Captura HTML img/src e srcset, incluindo source em picture, validada com 249/249 testes JVM; parser ignora código e preserva descritores/atributos.
- [folio-capture-062] [main] **Correções:** Corrige o cursor mutável do tokenizer HTML antes da validação JVM completa da captura HTML.

- [folio-capture-060] [main] **Offline:** Captura imagens HTML img/src e srcset de img/source em picture, preservando descritores e atributos durante a substituição local. Validação pendente.

- [folio-capture-059] [main] **Offline:** Suporta imagens Markdown reference-style (full/collapsed/shortcut), preservando definições compartilhadas com links e títulos na renderização local. Validado no CI 49978611076 (247/247 JVM).

- [folio-capture-058] [main] **Compatibilidade:** Preserva a leitura de mídia tardia com URL absoluta HTTPS quando o artigo não possui URL base. Validado no CI 49977493248 (245/245 JVM).

- [folio-capture-057] [main] **Segurança:** Impede exportar cache Coil arbitrário para imagens web relativas; somente capturas persistidas pelo fetcher limitado entram no sync. Validado no CI 49976961274 (244/244 JVM).

- [folio-capture-056] [main] **Offline:** Resolve imagens Markdown inline relativas com base HTTPS do artigo, preservando a referência original para storage e sync; inclui descritores tardios e revalidação no receptor. Validado no CI 49976412344 (243/243 JVM).

- [folio-capture-055] [main] **Offline:** Reconhece títulos comuns em imagens Markdown inline sem contaminar a URL; mantém política de rede e limites atuais. Validado no CI 49973948649 (238/238 JVM).

- [folio-capture-053] [main] **Segurança:** Valida o formato do OAuth Web client ID antes da distribuição, sem revelar o segredo; configuração ausente permanece offline-only. Validado no CI 49972290384 (237/237 JVM + 7 testes Python).
- [folio-capture-054] [main] **Validação:** Adiciona verificação manual opt-in do segredo OAuth via Bitwarden no pipeline JVM, sem APK; segredo recuperado e formato confirmado no CI 49972715933, com 20/20 testes sync.
- [folio-capture-052] [main] **Validação:** Quarentena limitada de stages de mídia corrompidos aprovada no CI 49967360259 (235/235 JVM).

- [folio-capture-051] [main] **Desempenho:** Compacta recibos de descritor com gzip somente quando reduz o tamanho; mantém leitura de JSON legado e limita a expansão na leitura. Validado no CI 49968524366 (237/237 JVM).

- [folio-capture-049] [main] **Validação:** Limpeza de retry markers órfãos de mídia aprovada no CI 49966287614 (232/232 JVM).
- [folio-capture-050] [main] **Recuperação:** Preserva stages de mídia corrompidos em quarentena limitada e permite reconstrução pelo outbox, sem descartar bytes. Validado no CI 49967360259 (235/235 JVM).

- [folio-capture-048] [main] **Recuperação:** Recolhe retry markers órfãos de mídia após o backoff em lotes limitados, preservando marcadores associados a stages ativos e pendentes. Validado no CI 49966287614 (232/232 JVM).

- [folio-capture-046] [main] **Validação:** Enumeração de snapshots órfãos com memória limitada aprovada no CI 49964442734 (226/226 JVM).
- [folio-capture-047] [main] **Desempenho:** Limita páginas de inbox/recibos e stages de mídia tardia a top-K em memória, preservando cursores e retenção. Validado no CI 49965402018 (229/229 JVM).

- [folio-capture-045] [main] **Validação:** Hardening DNS/redirect da captura aprovado no CI 49963589525 (225/225 JVM).

- [folio-capture-044] [main] **Desempenho:** Limita a memória da enumeração de snapshots órfãos a uma página de 256 nomes com DirectoryStream e heap, preservando cursor e revalidação transacional. Validado no CI 49964442734 (226/226 JVM).

- [folio-capture-043] [main] **Segurança:** Restringe a captura HTTP(S) a destinos DNS públicos, valida cada redirect, bloqueia downgrade HTTPS e não envia cookies, credenciais ou referrer. Limita redirecionamentos e corpo HTML. Validado no CI 49963589525 (225/225 JVM).

- [folio-capture-042] [main] **Correções:** Usa Base64 URL-safe do Java no parser e nas fixtures de Google ID token, eliminando dependência de API Android em testes JVM. Validação pendente.

- [folio-capture-040] [main] **Validação:** Recuperação de upload parcial e download interrompido aprovada no CI 49960262615 (209/209 JVM).
- [folio-capture-041] [main] **Segurança:** Valida consistência dos claims do Google ID token antes de vincular subject/email; não persiste o token e não declara verificação criptográfica da assinatura. Validação pendente.

- [folio-capture-039] [main] **Testes:** Acrescenta cenários de recuperação após upload parcial e download interrompido, recriando o engine com journal e estado persistidos. Validação pendente.

- [folio-capture-038] [main] **Testes:** Acrescenta regressões integradas de sincronização entre dois dispositivos, convergência de campos independentes, tombstone contra edição offline de revisão superior e isolamento de outboxes por conta. Validação pendente.

- [folio-capture-037] [main] **Correções:** Corrige a referência de LaunchedEffect no fluxo de primeiro acesso Google, bloqueada pela compilação Kotlin. Validação pendente.

- [folio-capture-036] [main] **Correções:** Vincula o consentimento Google à tentativa e geração de sessão que o iniciou; tarefas antigas do WorkManager e commits de sincronização são rejeitados após troca ou reconexão de conta. Validação pendente.

- [hybrid-changelog-v1] [main] **Melhorias:** O histórico de mudanças combina notas registradas pelos agentes e commits não documentados, organizado por categoria na release e no Updates.
- [manual-consumer-sync-v1] [main] **Melhorias:** A publicação do Design System não dispara mais builds nem atualiza automaticamente a dependência; compilações automáticas ficam restritas a alterações relevantes do aplicativo.

- [folio-main-ds-policy-001] [main] **Melhorias:** Atualiza as instruções do consumidor para usar a main oficial do NOUS Design System e versões Maven imutáveis, preservando pins legados até migração deliberada e bloqueando builds cruzados automáticos.
- [folio-artefact-001] [experiment/artefact-foundation] **Design:** Migração experimental dos componentes NOUS antigos para a fundação Artefact: novo tema, motor óptico Backdrop, menus ancorados, controles, sliders, cards e barras de vidro. Dependência Maven experimental fixa e build separado, preservando identidade e assinatura do Folio.
- [folio-artefact-002] [experiment/artefact-foundation] **Correções:** Fallback opaco composto com a cor pública do novo tema, sem depender de API interna da biblioteca.
- [folio-artefact-003] [experiment/artefact-foundation] **Correções:** Preservado o escopo BoxScope nas camadas do GlassStage, permitindo alinhamento da barra flutuante na prévia.
- [folio-artefact-004] [experiment/artefact-foundation] **Correções:** Removida a resolução automática Foojay na branch experimental; o workflow instala o JDK 25 exigido pela configuração do daemon Gradle.
- [folio-artefact-005] [experiment/artefact-foundation] **Design:** Restaurada a paleta original do Folio, clara e escura, com os valores exatos da dependência anterior. Fundo neutro original, cores semânticas e vidro adaptados ao tema editorial oliva, mantendo Backdrop, refração e animações Artefact.
- [folio-artefact-006] [experiment/artefact-foundation] **Design:** Substituídas barras, abas, busca, filtros, cards, sheets, diálogos, campos de texto, controles tipográficos e ações de onboarding/sincronização pelos componentes nativos Artefact, preservando a paleta Folio e as rotinas do aplicativo. Dependência experimental atualizada para 0.1.0-artefact.2.
- [folio-artefact-007] [experiment/artefact-foundation] **Melhorias:** Publicação automática de cada APK experimental compilado e com assinatura verificada no GitHub Releases, em pré-release única vinculada ao commit, preservando a versão principal.
- [folio-artefact-008] [experiment/artefact-foundation] **Design:** Barra superior, filtro e ordenação passam a compartilhar o token de raio de 18 dp dos cards, aplicado diretamente ao motor de vidro da biblioteca 0.1.0-artefact.3. Dock inferior preservado.
- [folio-artefact-009] [experiment/artefact-foundation] **Design:** Configuração do material oliva para menus, diálogos e sheets, com 82% de opacidade, desfoque de 24 dp, bordas suaves, raio compartilhado de 18 dp e destaque semântico das seleções. Alterações locais sem build, conforme solicitado.
- [folio-artefact-010] [experiment/artefact-foundation] **Correções:** Campos das buscas transparentes dentro da própria barra de vidro. Restaurado o download automático dos cinco artigos iniciais independentemente da configuração OAuth, com progresso persistente, novas tentativas de falhas e proteção contra duplicatas e recriação de artigos excluídos. Teste de regressão adicionado; sem build.
- [folio-artefact-011] [experiment/artefact-foundation] **Melhorias:** Fixada a versão experimental 0.1.0-artefact.4 para validar e distribuir as correções acumuladas de materiais, busca e artigos iniciais.
- [folio-artefact-012] [experiment/artefact-foundation] **Design:** Curvatura relativa de 16% compartilhada por cards e controles superiores; seleção do dock com vidro translúcido, lente em repouso e desfoque maior. Refração fixada em 100% e legibilidade em 12%, removidos os controles manuais de vidro e preservada a redução de transparência. Reflexo de borda suave (25%), contorno adaptativo desativado.
- [folio-artefact-013] [experiment/artefact-foundation] **Design:** Seletor de quatro contornos em Ajustes, com prévias nativas, escolha persistente e aplicação nos materiais do Folio. Mantidos os valores fixos de vidro e a opção de reduzir transparência. Dependência experimental 0.1.0-artefact.6.
- [folio-artefact-014] [experiment/artefact-foundation] **Design:** Escala de cantos por categoria: filtros 12 dp, barra superior 16 dp, cards e menus 20 dp, diálogos e sheets 24 dp. Squircle nos diálogos de geometria estável, preservados cantos circulares em superfícies móveis e cápsula/círculo da navegação e busca. Biblioteca 0.1.0-artefact.7.
- [folio-artefact-015] [experiment/artefact-foundation] **Correções:** Ajustes agora é destino independente, sem dock da biblioteca, com cabeçalho fixo e voltar explícito para a origem. Troca de tema recria as camadas ópticas de Ajustes, preserva o scroll e usa superfícies editoriais opacas com reflexo configurável para evitar a mistura temporária de paletas.
- [folio-artefact-016] [experiment/artefact-foundation] **Desempenho:** Habilitada gravação de cache de tarefas Gradle nas builds manuais confiáveis da branch, removida atualização forçada de dependências imutáveis e ajustados heap e paralelismo à memória/CPU do runner. Verificação remota do pin, assinatura e publicação preservadas; ganho ainda não medido.
- [folio-artefact-017] [experiment/artefact-foundation] **Desempenho:** Adicionado perfil manual probe para testar reutilização estrita de Configuration Cache em duas invocações autenticadas no mesmo runner, com criptografia obrigatória, cache remoto somente leitura e sem publicar APK de diagnóstico.
- [folio-artefact-018] [experiment/artefact-foundation] **Desempenho:** Integrado motor adaptativo NOUS 0.1.0-artefact.8 à rolagem, navegação e leitura, com pré-aquecimento de shaders e seletor persistente Qualidade/Adaptativo/Desempenho. Adaptativo padrão; ganho físico ainda não medido.
- [folio-artefact-019] [experiment/artefact-foundation] **Design:** Dock compacta e expande continuamente em 280 ms, com altura, ícones e rótulos sincronizados e histerese na rolagem. Removido card Continuar leitura e seu overlay; o artigo volta à lista normal sem perder progresso salvo. Biblioteca 0.1.0-artefact.9.
- [folio-artefact-020] [experiment/artefact-foundation] **Design:** Tipografia unificada em Outfit para interface e leitura moderna, Fraunces para marca e leitura editorial (variantes ópticas de texto e display). Pesos da marca 500, cards 600 e título do leitor 700; tamanho e espaçamento de leitura preservados. Código mantém fonte monoespaçada. Biblioteca 0.1.0-artefact.10.
- [folio-artefact-021] [experiment/artefact-foundation] **Novidades:** Dock do leitor expansível por toque, recolhido por padrão e durante rolagem; ações de narração TTS, índice com leitura de seções, notas locais e compartilhamento. Seleção nativa preservada; grifos ancorados, tradução e sincronização de notas ainda pendentes.
- [folio-artefact-022] [experiment/artefact-foundation] **Motion:** dock do leitor usa GlassMotion.shape/shapeBack e Fluid.rise/dismiss/fade; respeita redução de movimento e limita raio/rotação ao intervalo válido. Corrigido escape Kotlin inválido no texto TTS. Menu contextual customizado fora do escopo por decisão do proprietário.

- [folio-fast-feedback-001] [experiment/artefact-foundation] **Desempenho:** Separada a validação Kotlin/JVM da entrega APK, com cache Gradle, Robolectric/Roborazzi e teste visual e interativo do seletor de desempenho; assinatura permanece obrigatória para distribuição.

- [folio-visual-artifacts-001] [experiment/artefact-foundation] **Melhorias:** Entrega obrigatória de previews reais como arquivos anexados à conversa para facilitar a inspeção no celular.

- [folio-visual-html-001] [experiment/artefact-foundation] **Melhorias:** Padronizada a entrega de previews em um único HTML autocontido, sem PDF ou ZIP.

- [folio-action-bar-jvm-001] [experiment/artefact-foundation] **Melhorias:** Testes JVM da barra superior e dock de leitura, com captura clara/escura e interação de leitura, tipografia, narração e painéis.

- [folio-action-bar-jvm-002] [experiment/artefact-foundation] **Correções:** Filtro Gradle --tests reconhecido pelo guard de assinatura; bootstrap visual exige revisão antes de aprovação do CI.

- [folio-action-bar-jvm-003] [experiment/artefact-foundation] **Melhorias:** Seis referências visuais reais da Action Bar aprovadas pelo proprietário e versionadas; CI volta à verificação estrita sem gravação automática.

- [folio-reader-resume-001] [experiment/artefact-foundation] **Correções:** Progresso máximo monotônico local e na aplicação de sync, posição de leitura independente persistida por artigo e reabertura do leitor ativo; SVG inline decorativo removido da apresentação sem alterar Markdown original. Testes de regressão adicionados.

- [folio-perf-reader-001] [experiment/artefact-foundation] **Desempenho:** Progresso exato isolado do escopo global de composição; dock observa apenas porcentagem inteira, persistência de posição limitada durante rolagem com flush final, estilo Markdown e handler reutilizados; redução de movimento respeitada no progresso. Validação integrada pendente.

- [folio-perf-reader-002] [experiment/artefact-foundation] **Desempenho:** Isola a animação de progresso na fase de desenho, atualiza textos apenas quando seu conteúdo muda e evita gravações idênticas da posição de leitura. Validação pendente.

- [folio-perf-markdown-002] [experiment/artefact-foundation] **Desempenho:** Reutiliza estilos tipográficos dos dois renderizadores Markdown por tema e preferências de leitura, sem alterar a formatação. Validação pendente.

- [folio-perf-diagnostic-001] [experiment/artefact-foundation] **Desempenho:** Acrescenta perfil manual de diagnóstico com APK assinado pelo fluxo existente, digest verificado e benchmark isolado, sem criar release. Execução pendente.

- [folio-perf-reader-proof-001] [experiment/artefact-foundation] **Desempenho:** Registra referência Perfetto e acrescenta teste de atualização dos rótulos de progresso; arredonda a largura desenhada como no layout anterior. Validação pendente.

- [folio-performance-lab-001] [experiment/artefact-foundation] **Novidades:** Integra Performance Lab aos ajustes, com gravação manual, três testes A/B independentes, trace opcional e exportação ZIP. Perfil de compilação lab não publica release.

- [folio-performance-lab-schema2] [experiment/artefact-foundation] **Correções:** Atualiza biblioteca para .12 com identificação VSync, callbacks brutos e diagnóstico de prazos contraditórios; prepara comparações A/B em dispositivo físico.
- [folio-reader-compose-001] [experiment/artefact-foundation] **Desempenho:** Klead passa a ser o único extrator de novos artigos, Compose MP o único renderizador. Cache limitado de árvores sintáticas em memória, parsing assíncrono, restauração aguarda documento, estilos editoriais explícitos e backup do Markdown principal preservado. Virtualização e cache persistente de AST ainda pendentes.
- [folio-reader-compose-002] [experiment/artefact-foundation] **Desempenho:** Leitor em lista virtualizada única, incluindo cabeçalho, blocos Markdown e reserva inferior; preparo de texto e resolução de mídia assíncronos, posição por bloco e offset, migração proporcional da posição antiga e prévias com parser real. Desempenho e aparência em dispositivo ainda não medidos.
- [folio-reader-compose-003] [experiment/artefact-foundation] **Desempenho:** Cache descartável de AST em disco, versionado e limitado, com verificação de integridade, reconstrução de referências e pré-aquecimento assíncrono de capturas novas em fila limitada. O backup continua com Markdown portável; restauração em outro dispositivo pode reconstruir a AST sem extrair HTML. Validação física pendente.
- [folio-credits-001] [experiment/artefact-foundation] **Melhorias:** Ajustes → Sobre → Licenças e créditos, com versão do Folio, bibliotecas, recursos NOUS e avisos originais dos SDKs Google disponíveis offline; README e inventário atualizados para Klead + Compose MP.

- [folio-reader-tools-001] [experiment/artefact-foundation] **Novidades:** Índice pela AST com navegação direta; busca interna substitui Ações; narração com idioma automático ou manual, voz, velocidade, tonalidade, pausa, navegação por trechos e temporizador; anotações estruturadas no Room e Sync V2 por ID, migração das notas legadas, biblioteca de destaques e marcação de blocos. Interface composta com primitivas Artefact e paleta Folio. Validação física pendente.
- [folio-credits-ci-002] [experiment/artefact-foundation] **Correções:** Permite relatório Gradle dependencies no fluxo JVM-only sem exigir chave de assinatura; APKs permanecem sujeitos à assinatura unificada.
- [folio-credits-ci-003] [experiment/artefact-foundation] **Correções:** Reconhece a invocação isolada do relatório debugRuntimeClasspath, incluindo os argumentos Gradle, no fluxo JVM; tarefas de APK continuam exigindo assinatura unificada.
- [folio-reader-tools-002] [experiment/artefact-foundation] **Correções:** Corrige a expressão regular de normalização de citações e usa o token HORIZONTAL_RULE da API JetBrains Markdown para o índice e a busca.
- [folio-reader-tools-003] [experiment/artefact-foundation] **Correções:** Atualiza apenas as referências visuais expandidas da barra de leitura após revisão das capturas reais do CI (claro/escuro), refletindo a substituição aprovada de Ações por Buscar. Mantém a verificação visual e os demais testes ativos.
- [folio-reader-tools-004] [experiment/artefact-foundation] **Correções:** Usa LocalLocale observável no painel de narração, preservando atualização de idioma e eliminando o erro NonObservableLocale do Android Lint.
- [folio-reader-tools-005] [experiment/artefact-foundation] **Melhorias:** Índice inclui títulos editoriais numerados e rótulos confirmados por links de sumário no Markdown, preservando âncoras do corpo. Busca do leitor migra para tela cheia com cápsula expansível do dock, e Notas vira destino permanente entre Biblioteca e Arquivo. Previews Roborazzi separados em claro/escuro e testes de navegação, busca e títulos editoriais.
- [folio-reader-tools-006] [experiment/artefact-foundation] **Melhorias:** Navegação por índice, busca e notas usa animateScrollToItem com espaço para a barra superior e respeita movimento reduzido. Busca em tela cheia recebe backdrop próprio, sem amostrar imagens do artigo oculto. Menu nativo da seleção Compose MP ganha Salvar como nota, enviando o texto selecionado ao editor Artefact sem clipboard; painel de notas deixa de exigir digitação manual. Testes de seleção e âncora entre blocos.
- [folio-reader-tools-007] [experiment/artefact-foundation] **Testes:** Isola somente a lupa óptica nativa no teste Robolectric de seleção, pois a superfície do Magnifier não é criada nesse ambiente. Mantém long press, menu contextual e asserção do texto real selecionado. Nenhuma alteração no comportamento da lupa em produção.

- [folio-reader-tools-008] [experiment/artefact-foundation] **Design:** Menu contextual próprio do Folio sobre o Markdown, com primitivas Artefact, posicionamento adaptativo e ações Copiar, Destacar, Nota e Ouvir trecho; preserva seleção Compose e registro de anotações Room/Sync. Previews e testes JVM adicionados; validação física pendente.

- [folio-reader-tools-009] [experiment/artefact-foundation] **Design:** Refina o menu contextual após revisão dos PNGs JVM: remove a folga de 100 px reservada pelo Compose ao toolbar nativo, usa distância própria das alças e reúne as ações em uma barra compacta que se adapta à largura. Teste de proximidade adicionado.

- [folio-reader-tools-010] [experiment/artefact-foundation] **Design:** A barra inferior de progresso assume as ações contextuais de seleção do Markdown, sem menu sobre o texto; mantém progresso, alças, copiar, destacar, nota, ouvir, seleção e cancelamento. Transição no mesmo cartão de vidro, respeitando movimento reduzido.
- [folio-nous-main-001] [experiment/artefact-foundation] **Melhorias:** Folio passa a consumir a fundação Artefact oficial da main do NOUS, versão imutável .13; a verificação mantém a proveniência da publicação original e compara as árvores da biblioteca promovida.

- [folio-reader-tools-011] [experiment/artefact-foundation] **Design:** Barra contextual simplificada para Copiar, Destacar, Nota e Fechar. Destaques persistentes usam o caminho dos caracteres renderizados, sem fundo de parágrafo e sem marcar notas com comentário; anotações têm cards editoriais, toque para editar, pressão longa para ir ao trecho e gesto de excluir com confirmação. Preserva armazenamento e sincronização existentes.

- [folio-reader-tools-012] [experiment/artefact-foundation] **Testes:** Monta a folha de anotações e o diálogo no FolioScene, reproduzindo o host óptico real para os testes de gestos e capturas.

- [folio-reader-tools-013] [experiment/artefact-foundation] **Correções:** Corrige snackbar com altura excessiva, usa o destaque visual como confirmação e permite remover marcações pela seleção com exclusão sincronizada, preservando notas com comentário.
- [folio-reader-dock-morph-001] [experiment/artefact-foundation] **Design:** Unifica o host inferior entre biblioteca e artigo; largura, altura e margem da cápsula interpolam enquanto a busca se contrai, e as ações de leitura assumem o espaço. Mantém abas Artefact, progresso e redução de movimento. Testes de geometria e capturas intermediárias adicionados.

- [folio-reader-dock-morph-002] [experiment/artefact-foundation] **Correções:** Ajusta os testes de geometria do dock e do snackbar para calcular dimensões pelas bordas do DpRect retornado pelo Compose, mantendo as verificações de tamanho.

- [folio-ci-focused-001] [experiment/artefact-foundation] **Desempenho:** Adota feedback JVM por classes afetadas, com seleção automática conservadora e escopos manuais; mantém fallback completo para alterações amplas e exige suíte completa, Roborazzi e lint antes de publicar APK.

- [folio-reader-dock-morph-003] [experiment/artefact-foundation] **Correções:** Mede a geometria da cápsula inferior persistente no teste intermediário de morph, sem depender da presença do conteúdo de leitura antes da troca. Verifica expansão, estado final e retorno.

- [folio-reader-dock-morph-004] [experiment/artefact-foundation] **Correções:** Amostra determinística da geometria intermediária do dock no Roborazzi, independente do relógio pausado da JVM; mantém validação dos estados reais de entrada e retorno com o relógio normal.

- [folio-ci-chain-001] [experiment/artefact-foundation] **Melhorias:** Encadeia Fast Feedback, validação completa/Roborazzi, lint, build assinada e publicação no mesmo workflow de distribuição, sem disparos intermediários manuais. Preserva número de versão, SHA, assinatura, release imutável e fluxo JVM isolado para desenvolvimento.

- [folio-share-capture-001] [experiment/artefact-foundation] **Design:** Substitui overlay compartilhado de altura excessiva por cartão editorial compacto e cápsula de confirmação com morph de geometria, metadados reais, acesso ao artigo já salvo, biblioteca e retry; não simula etapas de rede nem refração de pixels de outro aplicativo. Roadmap de evolução aprovado registrado.

- [folio-main-promotion-001] [main] **Melhorias:** Promove Artefact e todas as entregas do leitor, cache, índice, busca, narração, destaques, anotações sincronizadas, Morphing, Capture Sheet, Performance Lab e roadmap para main. Preserva dados, assinatura e pin .13; distribuição encadeada no canal oficial Folio.apk do NOUS Updates.

- [nous-coordination-v1] [main] **Infraestrutura:** Adota coordenação obrigatória por Issues privadas do Hub e Project #1; nenhuma alteração funcional ou de distribuição.

- [folio-share-capture-002] [main] **Melhorias:** Confirma o salvamento diretamente em cápsula compacta após retorno do repositório, sem exigir escolha de ação. Fecha após 2s ajustados à acessibilidade, com deadline monotônico e encerramento único por captura. Mantém erro e retry; efeitos compartilhados e fila durável pendentes.

- [folio-share-capture-003] [main] **Correções:** Mantém o tempo restante da confirmação quando outra captura, janela ou mudança de configuração interrompe a exibição; conta somente a atividade retomada e ignora encerramentos de observadores antigos. Testes de orçamento e isolamento preparados; validação JVM pendente.

- [folio-share-capture-004] [main] **Melhorias:** Torna toda a cápsula de confirmação um alvo de toque acessível para abrir o artigo salvo, inclusive suas margens internas, sem aumentar sua altura nem introduzir botões adicionais. Preserva processamento sem ação de abertura e erro com retry; teste de toque nas margens e papel Button preparado.

- [folio-share-capture-005] [main] **Correções:** Libera a referência de retry ao conteúdo bruto após salvamento bem-sucedido e exige erro recuperável para repetir a operação. Acrescenta testes controlados de processamento até o retorno do repositório, falha, retry sem duplicação, capturas simultâneas, cancelamento e entradas inválidas. Validação R4 pendente; R2/R3 com 59 testes aprovados cada.

- [folio-capture-queue-001] [main] **Novidades:** Prepara a fundação persistente da fila de captura com migração Room aditiva, recuperação de itens pendentes/interrompidos, tentativa identificada, retry e cancelamento. Confirma o item na mesma transação que salva o artigo, sem duplicar texto ao retomar a operação; remove o payload no sucesso/cancelamento. Testes JVM preparados; scheduler e integração ao card ainda não ativados.

- [folio-capture-queue-002] [main] **Novidades:** Prepara o agendamento persistente da fila com WorkManager, trabalhos únicos por solicitação, rede exigida apenas para links, recuperação paginada na inicialização e periódica, e novas tentativas limitadas com backoff. A fundação da fila passou em 71 testes JVM (7 específicos); novos testes de agendamento pendentes. Card e entrada manual ainda não conectados.

- [folio-capture-queue-003] [main] **Novidades:** Conecta o compartilhamento Android à fila persistente. Se a captura não termina em até 3s após aceite, apresenta uma confirmação neutra de enfileiramento e fecha após o timeout acessível, sem interromper o worker nem afirmar que o artigo foi salvo. Mantém ID por operação, retry e caminho direto para textos grandes. Testes e previews novos pendentes; fase anterior aprovada em 75 testes JVM.

- [folio-capture-queue-004] [main] **Novidades:** Adiciona gerenciador de salvamentos em Ajustes, com contagem, lista paginada de pendências e falhas, nova tentativa e cancelamento confirmado sem apagar artigos já salvos. A lista consulta somente trechos limitados; retry manual substitui trabalho anterior após transição de falha para pendente. Testes e previews preparados. Fase 3 aprovada em 79 testes JVM.

- [folio-capture-queue-005] [main] **Melhorias:** Registra etapas efetivas de download, extração e gravação no journal da captura, preservando a recuperação e proteção por lease. Card e gerenciador refletem os estados reais, sem porcentagens fictícias. Reduz o destaque de cancelar e encurta o botão de repetir após revisão dos previews. Fase 4 aprovada em 82 testes JVM; novos testes e previews pendentes.

- [folio-capture-queue-006] [main] **Melhorias:** Entrada manual de URL usa a mesma fila durável do compartilhamento, conserva ID para novas tentativas e diferencia link enfileirado de artigo salvo. Valida URL individual sem credenciais e não converte entrada inválida em texto. Corrige contraste das ações secundárias do gerenciador. Fase 5 aprovada em 85 testes JVM; fase 6 em validação.

- [folio-capture-queue-007] [main] **Novidades:** Avisos opcionais de falhas tardias da fila, desligados por padrão. Notificação agrupada e discreta, sem títulos ou URLs, abre Ajustes > Salvamentos e acompanha a contagem de falhas. Solicita permissão Android somente quando o usuário habilita a opção. Fase 6 aprovada em 88 testes JVM; fase 7 em validação.

- [folio-capture-queue-008] [main] **Novidades:** Adição manual em lote, até 20 URLs (uma por linha), com validação integral, deduplicação normalizada, registro atômico e despacho recuperável por item. Repetir o mesmo lote preserva IDs e não reabre itens concluídos ou descartados. Confirma registro, não salvamento de todos os artigos. Fase 7 aprovada em 91 testes JVM; fase 8 em validação.

- [folio-capture-queue-009] [main] **Novidades:** Compartilhamento Android de listas explícitas de URLs (text/plain, uma por linha) usa o registro atômico em lote, deduplicação e recuperação existentes. Confirma quantos links foram registrados sem afirmar que os artigos estão salvos. Listas inválidas não são truncadas; prosa e link individual mantêm fluxo anterior. Fase 8 aprovada em 95 testes JVM; fase 9 em validação.

- [folio-offline-media-001] [main] **Melhorias:** Prepara descoberta e download limitado de imagens raster HTTPS para leitura offline, reutilizando armazenamento persistente SyncMediaStore e preservando cópias existentes. Valida MIME/dimensões e destinos de rede; não altera Markdown original. Fase de fundação, ainda sem ativação automática. Captura em lote fase 9 aprovada em 98 testes JVM; cinco testes de mídia preparados.

- [folio-offline-media-002] [main] **Correções:** Adapta o resolvedor DNS de mídia à interface da versão OkHttp existente, rejeita respostas mistas e corrige a restrição excessiva de endereços públicos IPv4. Acrescenta teste de contrato; novo CI pendente. Nenhuma dependência alterada nem download automático ativado.

- [folio-offline-media-003] [main] **Novidades:** Agenda imagens elegíveis de novos artigos em segundo plano por tarefa persistente, com rede não tarifada, limite conservador de armazenamento e recuperação após interrupção. O texto é salvo independentemente. Fundação aprovada em 104 testes JVM; integração em validação.

- [folio-motion-feedback-001] [main] **Design:** Integra as primitivas compartilhadas de contorno luminoso em processamento e onda de confirmação após artigo efetivamente salvo, com pin candidato NOUS .50. Mantém cápsula neutra para fila, estado de erro e ciclo de vida acessível existente. O componente transitório compartilhado aguarda modo de lifecycle externo (#27); CI e evidências pendentes.

- [folio-motion-feedback-002] [main] **Correções:** Propaga a preferência de movimento reduzido do card ao contrato de motion do Design System, evitando loop contínuo do contorno quando o movimento deve ser estático. Mantém a animação normal e os testes visuais existentes. CI anterior bloqueado no preflight por AppNotIdleException; revalidação pendente.

- [folio-capture-migration-hotfix-001] [main] **Correções:** Corrige a abertura do Folio ao atualizar instalações que usam o esquema v6 histórico da fila de captura. Migra as solicitações preservando conteúdo, identificadores, tentativas e vínculos com artigos, recupera operações interrompidas e mantém as concluídas/canceladas. Não apaga a biblioteca, notas ou dados de sincronização. Suporta a chave histórica de trabalhos pendentes. Testes de migração dos dois esquemas v6 preparados; validação física pendente.

- [folio-capture-migration-hotfix-002] [main] **Correções:** Reforça a migração histórica com cópia antes de exclusão e verificações de contagem/payload, abortando em caso de discrepância. Fixture SQLite nativa confere os registros antes da migração; revalidação pendente.
- [folio-motion-feedback-003] [main] **Design:** Candidato de morph do card com superfície única, âncora inferior, onda após contração e ponta do feixe mais luminosa. Remove texto redundante. Reprodução fiel dos efeitos originais solicitada ao Design System (#53); evidência visual pendente.

- [coordination-v2-20261216] [main] **Melhorias:** Adota leases temporárias e checkpoints não bloqueantes do NOUS v2, sem alterar aplicativo ou pin.

- [folio-capture-morph-compile-001] [main] **Correções:** Corrige a leitura da altura disponível no card de captura durante a transformação para cápsula, desbloqueando a compilação Kotlin. Revalidação da migração histórica e dos previews pendente.

- [folio-motion-feedback-r6-051] [main] **Design:** Integra os presets Reference e Elegant do Design System .51 ao card de salvamento, com seleção persistente nos Ajustes. Reference conserva paletas originais e tempo da onda; Elegant mantém acento editorial e confirmação curta. Preserva fila, erro, sucesso após commit e acessibilidade. Corrige preparação da fixture histórica de migração sem excluir a proteção de dados. CI e validação física pendentes.

- [folio-motion-feedback-r6-morph-002] [main] **Design:** Substitui animações independentes do card por NousTransientFeedback External, com slots por estado e âncora inferior. Confirmação acessível começa após morph, halo Reference ampliado, onda só em sucesso novo; captura compartilhada aguarda até seis segundos após registro para concluir antes de enfileirar. Mantém preferência Elegant e movimento reduzido. Paleta completa do wrapper solicitada em Hub #109; validação pendente.

- [folio-capture-optical-stability-001] [main] **Correções:** Mantém a qualidade óptica estável na janela breve de captura quando o perfil geral é Adaptativo, evitando alternância de backend e cancelamento da onda por pressão transitória de frames. Preserva o perfil Desempenho explícito, preferências de acessibilidade e política do leitor/biblioteca. Causa provável identificada pela revisão da API .51; validação física pendente.

- [folio-capture-optical-stability-002] [main] **Correções:** Separa a qualidade das animações breves de salvamento dos três perfis de vidro, sem alterar a preferência global ou a acessibilidade. O tempo de confirmação acompanha a duração de ambos os presets, inclusive Elegant em escalas maiores. Adiciona diagnóstico local de perfil, nível óptico e estado sem conteúdo de artigos. Validação física das seis combinações pendente.

- [folio-capture-optical-stability-003] [main] **Correções:** Preserva o texto e a composição visual anterior do seletor de desempenho do vidro. Mantém a independência das animações de salvamento, sem modificar screenshots de referência ou desativar testes.

- [folio-capture-dismissal-001] [main] **Melhorias:** Remove a permanência adicional da confirmação de sucesso após a sequência óptica aprovada. O orçamento acompanha a duração da Waves no preset escolhido, sem margem fixa ou piso de 2s para animações; fila, erro, redução de movimento e extensão acessível permanecem preservados. A biblioteca .51 inicia a onda após o morph, portanto fechar no fim geométrico cortaria o efeito.

- [folio-offline-media-004] [main] **Melhorias:** Recupera imagens faltantes em até três rodadas limitadas de download em segundo plano. Alterna a ordem das referências para que uma imagem indisponível não bloqueie as posteriores, preserva cópias locais e contagens de disponibilidade. O artigo permanece salvo mesmo com mídia parcial. Validação JVM pendente.

- [folio-offline-media-005] [main] **Novidades:** Ajustes ganha recuperação manual de imagens offline por artigo, com lista paginada de mídias parciais e contagens de disponibilidade. Reabre apenas solicitações parciais, mantém cópias existentes e registra a recuperação durável na fila em rede não tarifada. CI e revisão visual pendentes.

- [folio-offline-media-006] [main] **Melhorias:** Limpa mídia offline órfã antiga durante a manutenção periódica, preservando todos os artigos existentes, arquivos recentes e estruturas desconhecidas. Downloads verificam a existência do artigo e o Markdown atual antes de gravar, evitando recriar mídia excluída ou registrar contagens obsoletas. Sem alteração de esquema, sem apagar arquivos do Drive. Validação pendente.

- [folio-offline-media-007] [main] **Novidades:** Mostra no cabeçalho do leitor quantas imagens elegíveis têm cópia local e se a recuperação está na fila. Verifica referências atuais e arquivos fora da thread de interface, sem confundir mídia elegível com disponibilidade integral offline. Validação pendente.

- [folio-offline-media-008] [main] **Correções:** Protege a restauração de imagens do Drive contra exclusão, alteração do artigo ou troca de conta durante o download. Prepara o contrato de mídia independente da revisão do texto para sincronização posterior; transporte incremental ainda não ativado. Validação pendente.

- [folio-offline-media-009] [main] **Melhorias:** Registra imagens persistidas em um journal de sincronização separado do texto, por conta e revisão de conteúdo, com descoberta paginada e deduplicação. Migração Room aditiva preserva artigos e filas existentes. Envio incremental ainda não ativado; validação pendente.

- [folio-offline-media-010] [main] **Melhorias:** Prepara o emissor incremental de imagens com staging durável, retomada de transferência e verificação de objetos por digest. Não altera a revisão do texto. Emissor ainda isolado para testes, sem ativação do protocolo remoto no ciclo de sincronização.

- [folio-offline-media-011] [main] **Melhorias:** Integra o transporte incremental de imagens ao Sync V2, com fila de entrada durável, bootstrap de referências, retomada e proteção contra corpo ausente ou obsoleto. Mantém o texto independente e preserva raster local válido. Validação CI e física pendentes.

- [folio-offline-media-012] [main] **Correções:** Isola pacotes incrementais inválidos sem bloquear o texto, contabiliza chamadas do emissor e adiciona teste de sincronização entre duas bibliotecas independentes com interrupção e retomada. Validação pendente.

- [folio-offline-media-013] [main] **Correções:** Audita registros de mídia incremental concluída e recupera imagens locais perdidas ou inválidas sem reenviar o artigo. Preserva descritores verificados e revalida o conteúdo atual antes da restauração. Validação pendente.

- [folio-offline-media-014] [main] **Correções:** Espaça tentativas de recuperar objetos de mídia ausentes no Drive, sem interromper a sincronização de texto. Compacta recibos obsoletos mantendo a deduplicação; conserva recuperação e diagnóstico de erros de autorização. Validação pendente.

- [folio-offline-media-015] [main] **Correções:** Recupera imagens offline elegíveis de pacotes históricos do Sync V2 a partir dos documentos locais, preservando a revisão do artigo e imagens válidas. Limita a auditoria e adia novas tentativas de reparação quando o pacote não estiver disponível. Validação pendente.

- [folio-offline-media-016] [main] **Correções:** Preserva a fila de restauração inicial dos pacotes históricos do Drive quando houver falhas, com progresso persistente por pacote e tentativas espaçadas. Evita interromper a sincronização de artigos e das demais mídias. Validação pendente.

- [folio-offline-media-017] [main] **Correções:** Isola conflitos de envio de mídia incremental em transferências adiadas, preservando os arquivos preparados e permitindo o avanço das demais imagens. Limita os pacotes adiados e mantém proteção de revisão e autorização. Validação pendente.

- [folio-capture-018] [main] **Correções:** Melhora a decodificação de páginas HTML com BOM, charset HTTP e declaração meta, incluindo codificações ocidentais antigas. Rejeita respostas vazias ou parciais e redirects não navegáveis antes da extração. Mantém Klead e limites de captura. Validação pendente.

- [folio-capture-019] [main] **Correções:** Identifica imagens por nós Markdown reais, preservando exemplos literais em blocos de código e texto alternativo. Compartilha a descoberta entre armazenamento, sincronização e captura offline e acrescenta regressão de extração de tabelas e código pelo Klead. Validação pendente.

- [folio-capture-020] [main] **Correções:** Evita salvar resultados vazios, títulos sem corpo e mensagens isoladas de carregamento/acesso como artigos. Preserva o extrator Klead e acrescenta testes de HTML malformado, páginas sem conteúdo e artigos breves. Validação pendente.

- [folio-capture-021] [main] **Melhorias:** Diferencia páginas sem corpo, carregamento dependente do navegador e bloqueios de acesso; mantém capturas rejeitadas recuperáveis e acrescenta regressão de reconstrução de conteúdo público React streaming SSR pelo Klead. Validação pendente.

- [folio-capture-022] [main] **Correções:** Corrige a fixture de streaming SSR e prepara a captura explícita de texto selecionado que preserva URLs internas sem baixar outra página. Integração ao compartilhamento e validação pendentes.

- [folio-capture-023] [main] **Melhorias:** Prepara persistência da modalidade de texto selecionado na fila de captura, preservando URLs literais e retomada sem rede. Migração Room aditiva mantém as capturas anteriores. Integração ao menu Android e validação pendentes.

- [folio-capture-024] [main] **Novidades:** Integra a opção Salvar no Folio ao menu de seleção de texto do Android, com captura literal pela fila persistente e confirmação no card existente. Validação pendente.

- [folio-capture-025] [main] **Melhorias:** Prepara diagnósticos persistentes de captura sem corpo, dependente de navegador ou com restrição de acesso. Armazena somente códigos locais, preservando a fila e o conteúdo existente. Interface e validação pendentes.

- [folio-capture-026] [main] **Melhorias:** Exibe orientações de falha de captura no card, na adição manual e na fila de salvamentos. Usa ícone de texto para seleção literal. Validação visual pendente.

- [folio-capture-027] [main] **Correções:** Reutiliza artigo salvo quando apenas a caixa da origem ou a porta HTTP(S) padrão difere; preserva caminho, consulta, fragmento, URL original e progresso de leitura. Não mescla duplicatas históricas. Validação pendente.

- [folio-capture-028] [main] **Correções:** Limita a leitura de snapshots HTML comprimidos, trata arquivos ausentes ou corrompidos como indisponíveis e prepara limpeza periódica conservadora de arquivos órfãos, preservando capturas referenciadas. Validação pendente.

- [folio-capture-029] [main] **Correções:** Distribui inspeções de snapshots órfãos em rodadas limitadas, avançando mesmo quando arquivos anteriores não podem ser removidos. Acrescenta regressões de preservação de referências, notas e progresso. Validação pendente.

- [folio-capture-030] [main] **Desempenho:** Adiciona índices não exclusivos para busca exata de links e verificação de referências de snapshots, sem alterar dados ou mesclar duplicatas antigas. Migração aditiva Room e regressão com biblioteca sintética preparadas. Validação pendente.

- [folio-capture-031] [main] **Desempenho:** Reduz o custo das buscas de URLs equivalentes sem relaxar a comparação de caminhos, consultas e fragmentos. Limita a consulta de referências de snapshots à página em manutenção, preservando as verificações antes de excluir. Validação pendente.

- [folio-capture-032] [main] **Correções:** Persiste o cursor de manutenção de snapshots e torna transacional a gravação do reprocessamento, rejeitando resultados obsoletos diante de alterações concorrentes e preservando o progresso. Validação pendente.

- [folio-capture-033] [main] **Correções:** Reprocessamento e seleção do conteúdo principal passam a ser atômicos no leitor, com uma revisão de sincronização para corpo, processador e metadados, evitando uma janela de concorrência. Validação pendente.

- [folio-capture-034] [main] **Correções:** Distingue falhas de rede, autorização e configuração no Worker Drive com diagnósticos locais saneados. Revalida a conta após autorização para evitar iniciar sync de uma sessão desatualizada. Validação pendente.

- [folio-capture-035] [main] **Correções:** Serializa conexão e desconexão do Drive e desativa vínculos inconsistentes após interrupção, preservando biblioteca e operações pendentes; exige reconexão explícita. Validação pendente.

- [material-expressive-20261217] [main] **Design:** Edição independente com Material 3 Expressive, cores dinâmicas, componentes Material, renderizador Markdown nativo e ID de instalação separado.

- [material-expressive-20261218-02] [main] **Correções:** Exercita âncoras e notas de rodapé com documentos suficientemente longos e verifica a entrada e saída dos destinos na área visível. Adota NavigationBar/NavigationBarItem oficiais do Material 3 para investigar a distribuição e acessibilidade das abas; tema Expressive preservado. Validado no CI 50296530462: 456/456 testes JVM/Robolectric; teste ICU instrumentado permanece em execução.


## 2026-12-23 — ME-09 / Release 44 validada em CI

- Atualização da documentação de continuidade: Release 44 (`material-44-1`) é a versão distribuída vigente; corrige referências antigas à Release 37.
- HEAD: `ae0e8e047856c674330fd07c098763a2ba76847c`; código funcional ME-09 mais recente `9aa59503`.
- CI [50814568124](https://github.com/felipeolimadev/Folio-MD/actions/runs/50814568124): validate, android-regression e publish aprovados. Regressão ICU instrumentada passou no emulador API 35; previews Roborazzi/galeria HTML, lintRelease e APK assinado aprovados.
- Release [material-44-1](https://github.com/felipeolimadev/Folio-MD/releases/tag/material-44-1): APK 12.325.798 bytes (SHA-256 `99737e970aba1cc8dab94e8efad4152bdd2af601503a49e493519ece6a1ad678`), previews ZIP, signing.txt e SHA256SUMS.
- ME-09 permanece pendente de smoke físico pós-Release 44. O conector POCO falhou internamente nesta sessão, portanto não houve instalação nem teste no dispositivo. Não declarar movimento/performance física aprovados.
- Google Drive continua indisponível nesta build offline-only enquanto `MATERIAL_GOOGLE_WEB_CLIENT_ID` não estiver configurado.
