# Folio - MD — Contexto Mestre Vivo

> Memória operacional compartilhada entre agentes. Criado em 18/12/2026. Atualizar a cada etapa relevante, antes de encerrar uma sessão ou transferir trabalho. Não é necessário criar handoffs separados.
>
> Main contém apenas commits documentais posteriores à Release 44; o HEAD de código validado/publicado: `ae0e8e047856c674330fd07c098763a2ba76847c`. Último APK publicado: [Release 44, `material-44-1`](https://github.com/felipeolimadev/Folio-MD/releases/tag/material-44-1), construído do HEAD de código validado; CI `50814568124` aprovou validate, android-regression e publish. O código visual ME-09 mais recente (`9aa59503`) está incluído e passou nos gates de CI. Smoke físico pós-Release 44 continua pendente.

## 1. Retomada em menos de um minuto

- **Decisões expressas de Felipe, 18/12/2026:** manter a composição e as interações originais do Folio com Material 3 Expressive oficial; o leitor aprovado não deve receber redesign estrutural. Nova prioridade: trabalhar primeiro no acabamento visual e nas animações (ME-09), antes de ME-06/07/08. Restaurar a paleta oliva original; desativar dynamic color por padrão, pois o esquema dinâmico do POCO tornou o app preto/cinza.
- Trabalhar exclusivamente em [felipeolimadev/Folio-MD](https://github.com/felipeolimadev/Folio-MD), branch main. Não tocar no Folio upstream.
- **Checkpoint atual em 23/12/2026:** main remoto `ae0e8e0`; Release 44 (`material-44-1`) publicada, com APK assinado, galeria Roborazzi/HTML, SHA256SUMS e signing.txt. O CI atual passou em validate, android-regression e publish. Consultar o diário abaixo para limites de validação física.
- ME-02/03 revisados: commits bd99927, 7292862, 225e753 e 9958763 restauram o cabeçalho compacto Folio, filtros/ordenação em uma linha, cards com títulos à esquerda e miniatura à direita, dock flutuante Material com busca oficial full-screen acionada pelo dock e morphing existente para o progresso. Espaço inferior da lista de notas/arquivo reservado; testes/previews atualizados. Não houve redesign de ArticleScreen/ReaderTopActions/ReadingProgressIndicator.
- **CI 22 (run 50328107719, sha 08499e7):** jobs `validate` e `publish` aprovados; `android-regression` falhou. Causa raiz confirmada no log de 50321058454: `android-emulator-runner` detectava ambiente sem aceleração de hardware, passava `-accel off`, e o emulador 37.3.10 abortava com `Software CPU emulation (-accel off) is not supported... (or set ANDROID_I_WANT_MY_TCG=yes)`; seguia timeout de 600s no boot.
- **Correção de CI validada (run 50331739452, commit f8fb982):** workflow ganhou step `Enable KVM` (regra udev canônica), `emulator-boot-timeout: 900`, `timeout-minutes: 40` e input de dispatch `publish` (default true). O run terminou `completed/success`: `validate` success, `android-regression` success (log: `disable Linux hardware acceleration: false`, `Boot completed in 27823 ms`, `Running tests on devices: test(AVD) - 15`, `BUILD SUCCESSFUL in 3m 43s`), `publish` corretamente skipped por `publish=false`. Regressão Android instrumentada passou a executar de fato no CI.
- **ME-04 concluído:** renderer de separadores endurecido para runs uniformes, com preservação de escapes, code spans, fenced code e blockquotes; testes de classificação e renderização real em claro/escuro aprovados no CI.
- **ME-05 concluído:** rótulos de tipografia corrigidos, wrap responsivo 320dp/200%, estados selecionados e regressão do dock de seleção em escala ampliada. Nenhuma mudança na persistência ou no desenho aprovado do leitor.
- **Smoke físico da Release 22 no POCO X8 Pro (18/12/2026):** instalada por atualização sobre a Release 20 (versionName `1.0.19-ci.22.1`, versionCode 22001), cinco artigos preservados. Validados: Biblioteca restaurada (cabeçalho "Folio" + "5 para ler", +/ajustes, linha "Todos · 5"/"Recentes", cards editoriais com miniatura, status e metadados, dock Biblioteca/Notas/Arquivo + botão de busca), rolagem até os últimos artigos (quarto e quinto renderizados; quinto parcialmente encoberto pelo dock na parada capturada — cobertura total do último item ainda não confirmada), Notas (busca + vazio "Nenhuma anotação encontrada."), Arquivo (vazio "Nenhum artigo arquivado"), busca full-screen com filtro Tudo, digitação "Neuralink" → "1 resultado", Back em dois passos fechando IME depois overlay, abertura do artigo Neuralink no leitor (site, data, título, autor, tempo de leitura, contagem de imagens offline, barra com Voltar/Aa/Lido) e retorno, tema claro após force-stop/relançamento e fonte 200% após force-stop/relançamento. Configurações do dispositivo restauradas para `font_scale=0.9` e `cmd uimode night yes`. Logcat filtrado não mostrou `FATAL EXCEPTION`/`AndroidRuntime`; não é prova global de ausência de ANR. Não foram testados nesta revisão: estado LIDO, exclusão, organização, ajustes, captura, Drive/OAuth.
- **CI Release 26:** run 50353899042 passou em validate, android-regression e publish para o commit 5517bb0. Main avançou depois até 6b30aa4; o follow-up atual precisa de nova validação antes de Release 27.

## 2. Missão, escopo e decisões permanentes

- Projeto dirigido por Felipe Oliveira Lima. O fork tem pacote independente, mas deve preservar a composição visual e interações do Folio original.
- Upstream `felipeolimadev/Folio-by-NOUS`, baseline histórica `b222a498c0400b359de5742577b0a4f141d586e8`. Não editar upstream, seu design system, releases, assinatura ou dados.
- Não criar branches sem autorização expressa. Não reverter trabalho concorrente. Conferir HEAD e diff antes de qualquer escrita; nunca force-push.
- UI: AndroidX Jetpack Compose, Material 3 Expressive oficial. Foundation para layout é permitido. Não reintroduzir Artefact, NOUS DS, Haze, shaders decorativos avulsos ou biblioteca de componentes externa. **Exceção autorizada por Felipe em 23/12/2026:** **[Vitro](https://github.com/itshedimisawi/vitro)** (`io.github.itshedimisawi:vitro:0.1.0`, Apache-2.0) para vidro seletivo em controles flutuantes (ver [docs/VITRO-INTEGRATION.md](docs/VITRO-INTEGRATION.md)), opt-in por componente e sem substituir a identidade Material 3 Expressive nem a paleta oliva. Bibliotecas não-UI (Klead, JetBrains Markdown, Coil, Room etc.) permanecem. Nomes e parâmetros legados podem ainda existir como compatibilidade; não confundir com dependência real.
- Preservar composição, hierarquia, navegação e movimento aprovados; trocar componentes por equivalentes Material oficiais, corrigindo problemas concretos. Usar colorScheme, shapes, typography e MotionScheme oficiais; a paleta oliva original é a identidade padrão e dynamic color não pode substituí-la automaticamente. Manter contraste AA, alvos >=48dp, layouts 320dp e escala de fonte 200%. Respeitar insets, IME, Back e redução de movimento.
- Preservar todas as funções: captura, leitura offline, variantes Markdown, cache, favoritos, arquivo, notas e destaques, busca, coleções/tags, maior progresso e posição exata, índice, links, TTS, mídia, backup/restauração, Drive Sync. Não modificar contratos de armazenamento por aparência.
- Application ID: `com.felipeolimadev.folio.materialexpressive`; namespace Kotlin histórico `com.felipeserver.nous_readitlater` é intencional. Não alterar package ou chave de distribuição.
- Preferência de revisão: previews reais Roborazzi claro/escuro, galeria HTML com imagens; apresentar imagens reais quando acessíveis (não substituir por mockup ou PDF). Publicar APK diretamente em GitHub Releases, não somente ZIP de artefato. Instalar por cima da versão anterior quando disponível, sem desinstalar/limpar dados.

## 3. Autoridade documental e mapa de código

Ler `AGENTS.md` e este arquivo em toda retomada. `TODO.md` define prioridades; `docs/DESIGN.md`, `docs/SCREEN-SPEC.md` e `docs/MOTION.md` definem design alvo; `docs/VALIDATION.md` define gates; `CHANGELOG.md` registra mudanças. Este contexto consolida fatos e localização do trabalho, não substitui regras normativas. Em caso de discrepância, verificar Git/testes/CI e corrigir o documento desatualizado, sem inventar aprovação.

| Área | Referência |
|---|---|
| App Android | `app/`, Gradle Kotlin DSL, `gradlew`, `gradle.properties` |
| Telas e navegação | `app/src/main/java/com/felipeserver/nous_readitlater/MainActivity.kt` |
| Tema e movimento | `FolioMaterialTheme.kt`, `FolioMotion.kt`, `FolioEmptyState.kt`, `MaterialComponents.kt`, `ReaderColorTokens.kt` no pacote principal |
| Ações do leitor | `FolioReaderActions.kt` |
| Modelos e persistência | `data/CaptureModels.kt`, `data/ArticleRepository.kt`, camada Room |
| Markdown, captura, sync | pacotes de processamento e sync; buscar símbolos no código antes de alterar |
| Testes JVM | `app/src/test/`, incluindo `ui/FolioReaderDestinationPreviewTest.kt` e teste MaterialNavigationTest (localizar caminho atual) |
| Testes Android | `app/src/androidTest/`, `ReaderAnchorAndroidTest` |
| Pipeline | `.github/workflows/material-android.yml` |
| Galeria | `tools/build_preview_gallery.py` e saídas Roborazzi |
| Contratos | `docs/CORE-RELIABILITY.md`, `docs/DRIVE-SYNC.md`, documentação MATERIAL-SIGNING e RELEASE-CHANGELOG |

## 4. Roadmap vigente

| ID | Entrega | Situação no checkpoint de 18/12 |
|---|---|---|
| ME-01 | Fundação Material Expressive | Publicada; regressão Android API 35 aprovada em CI |
| ME-02 | Navegação e scaffold | Release 22 aprovada em smoke físico para fluxos principais; regressão Android API 35 aprovada em CI |
| ME-03 | Biblioteca | Release 22 aprovada parcialmente em smoke físico; confirmar acesso integral ao último item sob o dock na revisão atual |
| ME-04 | Leitor | Concluído e publicado na Release 37 |
| ME-05 | Tipografia e seleção | Concluído e publicado na Release 37 |
| ME-06 | Notas e Arquivo | Adiado até concluir ME-09; alterações de cabeçalho/busca já chegaram ao main, sem release |
| ME-07 | Ajustes e operação | Adiado até concluir ME-09 |
| ME-08 | Captura, adicionar link e organização | Adiado até concluir ME-09 |
| ME-09 | Acabamento visual, animações e responsividade | Implementação e CI aprovados na Release 44; smoke físico e inspeção de movimento ainda pendentes |
| ME-10 | Validação e distribuição | Contínuo |

Não tratar o número de itens concluídos como porcentagem de esforço. Não criar fila paralela que contradiga TODO. Atualizar status e evidência conforme evolução.

## 5. Histórico e evidências

### Fundação e estabilização anteriores

- Release 9 passou JVM/previews/lint, mas apresentou PatternSyntaxException do ICU Android real. Correção `e3d4716`, regressão adicionada `c810835`. Release 12 publicada manualmente após HTTP 403, e artigo Neuralink abriu sem reproduzir o crash no POCO; isso não equivale ao teste instrumentado.
- Release 16: 456/456 JVM/Robolectric, lint e assinatura aprovados, 75 PNGs na galeria. Independência visual, créditos offline e validação OAuth; cliente OAuth do fork ainda não confirmado em login real.
- ME-01, release [17](https://github.com/felipeolimadev/Folio-MD/releases/tag/material-17-1), [CI 17](https://github.com/felipeolimadev/Folio-MD/actions/runs/50305044709): tema MaterialExpressiveTheme, dynamic color/fallback, tokens semânticos, sépia separado, tipografia/shapes e MotionScheme centralizados. 460 testes aprovados, 77 previews, lint e APK assinado aprovados. Registros anteriores em CHANGELOG e VALIDATION preservados.

### ME-02/03 — navegação e biblioteca

- Commit `4178db4b151266ac6778dcb3319c0ec2c937dd6d`: TopAppBar por destino, NavigationBar oficial (Biblioteca, Notas, Arquivo), busca state-based com ExpandedFullScreenSearchBar, filtros e retorno à origem. ListItem Expressive, contagens, FilterChip/AssistChip, organização por coleções/tags, ordenação, teste de navegação a 200%/320dp e atualização de previews.
- [CI 18](https://github.com/felipeolimadev/Folio-MD/actions/runs/50317195699): validate e publish aprovados; 461/461 testes JVM, lint, assinatura, pacote, galeria HTML. Job android-regression falhou por timeout de boot do emulador (emulator-5554 not found), sem executar regressão; status global failure apesar do APK publicado.
- [Release 18](https://github.com/felipeolimadev/Folio-MD/releases/tag/material-18-1): 1.0.19-ci.18.1, ~12,4 MB. SHA-1 do certificado `1dba0d71f2a48fb747a7a1821e0d383181296994`. Instalada por atualização sobre a anterior no POCO.
- Smoke físico 18: Biblioteca com cinco artigos preservados, troca Biblioteca/Notas/Arquivo, busca em tela cheia, digitar Neuralink retorna um resultado, Back fecha IME depois fecha busca, abrir artigo e retornar mantém consulta, filtros de estado (Lidos 0 exibe vazio; Todos restaura lista), sheet de coleções/tags, ordenação A-Z e retorno a Recentes. Artigo Neuralink abriu e renderizou. Não houve crash visível. Consulta logcat pelo backend app retornou vazio, logo não prova ausência global de ANR/crash. Tema claro, notas com conteúdo, exclusão, login, captura e demais fluxos não foram cobertos integralmente neste smoke.
- Defeito encontrado: metadados site + autor na mesma linha comprimiam e cortavam LIDO/NÃO LIDO (especialmente theguardian.com e ourworldindata.org).
- Commit `2818278c8f7b9f4d0508382ddb3cfe0cf05711e0`: separa host em Article.source e autor em Article.detail, concede weight(1f) ao site, preserva autor na busca Tudo e status na linha. Revisão publicada na release 20; clipping confirmado na Biblioteca em tema escuro no POCO (ver diário). Em filtro Sites, só host é pesquisado; Tudo inclui título, site e autor.
- Commits posteriores `a12da6ddfc373ada3f89e7b63d9cb6f4cc4a53f7` (MaterialLibraryDestinationPreview), `cb081d6154412e5486ecf17661dc93cd4f1e135f` (testes claros/escuros de biblioteca), `6972b9e3baa48f62aa85f6bb1e41442fdd5c8aca` (corrige quebras de linha do fixture). Usam cinco artigos de demonstração, um lido, fallback cromático determinístico e a composição real. Testes ainda não confirmados no CI. Possível ponto de atenção: assertExists() para vários nós com o mesmo texto NÃO LIDO pode exigir assertCountEquals/onAllNodes, e itens LazyColumn podem não estar compostos fora da viewport; investigar se falhar, não suprimir teste para publicar. Verificar também as imports e manter fixtures fora do fluxo produtivo.

### CI Android — diagnóstico atual

- Workflow manual (`workflow_dispatch`), jobs validate, android-regression e publish; follow-up local altera publish para depender de ambos os jobs, aguardando validação no CI.
- CI 17 e 18: regressão falhou ao iniciar emulador API 35, timeout esperando boot. Não atribuir automaticamente a código Kotlin.
- `94300f8652008e3deecc97456d4bb48339ead7f8`: adiciona pacotes do emulador/SDK e verificação explícita. [CI 19](https://github.com/felipeolimadev/Folio-MD/actions/runs/50320392134): validate aprovado, regressão falhou no setup (a lista YAML multilinha foi passada como um único argumento), publish falhou; não considerar release 19 existente sem consultar.
- `a69e1ad5df3ed84f01a80345aae2a6c1fd52e160`: lista de packages separada por espaços para setup-android. [CI 20](https://github.com/felipeolimadev/Folio-MD/actions/runs/50321058454): validate e publish aprovados; setup e verificação do SDK no job instrumentado aprovados, regressão inicialmente in_progress; posteriormente terminou com falha na etapa instrumentada. Consultar logs finais para confirmar a causa.
- Última release publicada [26](https://github.com/felipeolimadev/Folio-MD/releases/tag/material-26-1), APK assinado, SHA256SUMS.txt e ZIP de previews; run 50353899042 aprovou validate + android-regression + publish no commit 5517bb0. Release 22 continua como última versão com smoke físico confirmado.
- **Causa raiz da falha de `android-regression` (log do run 50321058454):** o runner não tem aceleração de hardware disponível para o `android-emulator-runner`, que passa `-accel off`; o emulador 37.3.10 recusa emulação de CPU por software sem a variável `ANDROID_I_WANT_MY_TCG=yes` e encerra imediatamente, resultando em `adb: device 'emulator-5554' not found` e timeout de 600s no boot. Não é falha de código Kotlin.
- **Correção verificada em `f8fb982` (run [50331739452](https://github.com/felipeolimadev/Folio-MD/actions/runs/50331739452)):** step `Enable KVM` antes do emulador + `emulator-boot-timeout: 900` + `timeout-minutes: 40` + input de dispatch `publish`. Resultado: `validate` success, `android-regression` success (boot em 27,8 s sob KVM, `connectedDebugAndroidTest` para `ReaderAnchorAndroidTest` em AVD API 35, `BUILD SUCCESSFUL`), `publish` skipped via `publish=false`. Próximos dispatches de release devem manter `publish=true` (default) para publicar.
- HEAD remoto atual 6b30aa4; Release 26 corresponde ao commit 5517bb0 e passou em validate/android-regression/publish. Release 22 permanece a última versão com smoke físico confirmado no POCO.

## 6. Como executar, testar e publicar

1. Ler instruções e contexto, verificar git status, HEAD remoto, commits/CI/release desde o último checkpoint. Usar GitHub MCP e SentinelX se disponíveis; trabalhar só no repo correto. Não assumir disponibilidade de checkout, permissões de VM ou keystore.
2. Conferir docs normativos e código real; definir escopo e critérios. Alterações estreitas e reversíveis, sem descarte de trabalho concorrente. Para API experimental, verificar versão resolvida do Material3 no Gradle.
3. Compilar com `bash gradlew --no-configuration-cache :app:compileDebugKotlin :app:compileDebugUnitTestKotlin`.
4. Testar e gerar capturas com `bash gradlew --no-configuration-cache --rerun-tasks :app:recordRoborazziDebug`. Galeria via script oficial do repo. Validar claro/escuro, telas compactas, texto longo e acessibilidade.
5. Regresso Android: `bash gradlew --no-configuration-cache :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.felipeserver.nous_readitlater.ReaderAnchorAndroidTest`. Requer emulador ou dispositivo conectado e autorizado. Registrar resultado separado de JVM.
6. Distribuição: `bash gradlew --no-configuration-cache :app:lintRelease :app:assembleRelease` com assinatura própria configurada pelo CI; conferir apksigner e applicationId. Não solicitar/expor valores de segredos, não gerar nova chave incompatível.
7. CI pelo SentinelX, se o conector e gh autenticado estiverem disponíveis: `gh workflow run material-android.yml --repo felipeolimadev/Folio-MD --ref main`. Verificar URL e SHA retornado; consultar jobs individualmente. Nunca marcar teste aprovado por mera execução. Não disparar build para alteração exclusivamente documental.
8. Releases: APK direto, fingerprints, SHA256 e ZIP da galeria HTML. Smoke no POCO por MCP quando possível. Se assinatura incompatível, parar e investigar sem desinstalar. Se o logcat estiver limitado, registrar limitação. Não tocar em dados reais sem necessidade; testes destrutivos só com fixtures/ambiente isolado.
9. Atualizar TODO/CHANGELOG/VALIDATION conforme necessário e ESTE ARQUIVO, preservando histórico. Não repetir execução já aprovada para o mesmo código sem justificativa.

## 7. Plano de retomada detalhado

### Gate imediato — ME-09 acabamento visual e movimento

- O CI da Release 37 passou em validate, android-regression e publish. A rodada visual atual precisa validar a paleta oliva, o helper FolioMotion e previews claro/escuro; não publicar até os gates passarem.
- ME-04/05 estão concluídos. Finalizar ME-09 antes de retomar ME-06: revisar paleta, superfícies, hierarquia, vazios e transições no POCO; depois executar JVM, Roborazzi, lint, regressão Android e APK assinado.
- Verificar acesso integral ao último item da Biblioteca sob o dock flutuante (o quinto artigo apareceu parcialmente encoberto na parada capturada) e o estado LIDO, não cobertos no smoke da Release 22.
- Registrar evidência com SHA, release, CI, device e casos. Não declarar validação antes de teste.

### ME-04 — manutenção do leitor aprovado

- Não redesenhar ArticleScreen, header editorial, barra de ações, barra de progresso, índice ou interações de leitura. Material 3 1.5.0, MaterialExpressiveTheme e LinearWavyProgressIndicator já estão presentes; wrappers em MaterialComponents.kt encapsulam componentes oficiais. A barra contextual é composição própria sobre Card Material; não há dependência NOUS DS/Haze/Artefact no Gradle.
- Limpar parâmetros/comentários ópticos legados apenas quando seguro e sem mudar aparência, corrigir separador Markdown literal e bugs demonstrados, validar acessibilidade e preservar todos os contratos. Não substituir renderer Markdown.
- ME-05 e seguintes: preservar layout e comportamento original, migrar somente componentes ainda não oficiais e corrigir bugs. Não adotar redesign antigo como autorização.

### Débitos independentes
- OAuth do fork com cliente Web/Android próprio: conexão Drive apareceu indisponível em auditoria anterior. Validar configuração e login com conta de teste; não inventar credenciais nem copiar chaves do upstream.
- Testar backup/restauração, Drive Sync entre instalações, mídia offline, captura em fila, reinício, migrações, TTS, seleção, desempenho e movimento. Evidências de desempenho precisam de medição, não impressão.
- Auditar wrappers/comentários de UI legada gradualmente; remover só após verificar referências. Não confundir nomes legados com efeito renderizado.

## 8. Protocolo permanente de continuidade (obrigatório)

Este documento deve sobreviver à troca de chat/agente. Ao iniciar:
- Leia AGENTS.md, este documento e os documentos normativos da etapa.
- Revalide HEAD, releases e runs; o checkpoint é referência, não garantia de estado em tempo real.
- Não pergunte novamente fatos já documentados. Se houver conflito, examine Git, preserve concorrência e registre a decisão.

Ao encerrar uma unidade de trabalho ou interromper:
- Atualize o resumo de retomada, data, SHA de código observado e release, estado do roadmap e próximo passo executável.
- Acrescente registro cronológico conciso com objetivo, alterações, arquivos/commits, decisões, testes executados e resultados exatos, links de CI/release/preview, evidência física, bloqueios, hipóteses e trabalho ainda não validado.
- Registre mudanças não commitadas e localização apenas se realmente existirem; não guardar trabalho unicamente em checkout temporário. Se não houver acesso, registrar limitação em vez de alegar execução.
- Use estados distintos: proposto, implementado, compilado, testado, publicado, validado fisicamente, bloqueado. Nunca confundir.
- Preserve histórico e atualize resumos que ficaram obsoletos. Não duplicar integralmente changelog ou logs enormes; referenciar evidência. Nunca gravar tokens, senhas, keystores ou dados pessoais desnecessários.
- Documento puro não dispara build. Qualquer código novo deve passar pelos gates e ter APK publicado conforme AGENTS.

## 9. Diário de sessões

### 2026-12-18 — checkpoint consolidado
- Contexto recuperado e HEAD 4178db4 preservado. CI 18 validado e release 18 instalada; smoke conforme seção 5.
- Correção clipping em 2818278; preparação CI em 94300f8 e a69e1ad; release 20 publicada e regressão em execução no último check. Previews/testes novos a12da6d, cb081d6, 6972b9e sem validação confirmada.
- Próximo agente deve iniciar na seção 7 e atualizar este registro. Não há necessidade de handoff separado.

### 2026-12-18 — validação física da Release 20
- CI 20 terminou: validate e publish aprovados; android-regression falhou na etapa Run Android ICU anchor regression on emulator. Causa específica deve ser confirmada nos logs finais.
- POCO X8 Pro: versão instalada 1.0.19-ci.20.1 (versionCode 20001), confirmada via lista de apps. Abertura da Biblioteca aprovada em tema escuro; cinco artigos preservados, nomes dos autores abaixo dos títulos, indicadores NÃO LIDO completos nos quatro itens visíveis, inclusive domínios longos. Correção de clipping confirmada nesse cenário. Não foram testados tema claro, fonte ampliada, busca por autor ou indicador LIDO nesta versão; o MCP voltou à própria tela antes de prosseguir.
- Observação visual: linha adicional de autor aumenta a altura dos cards; verificar densidade em ME-03/ME-09. Próximo gate: novas previews pós-release 20 e diagnóstico da regressão Android.

### 2026-12-18 — complemento do smoke físico da Release 20
- Busca global Tudo por Emma Beddington: exatamente 1 resultado, artigo correto, autora e NÃO LIDO completos. Filtro Sites com o mesmo nome: 0 resultados, conforme contrato. Filtro Sites por theguardian.com: exatamente 2 resultados, ambos com metadados corretos. Back duas vezes fecha IME e overlay, retornando à Biblioteca com cinco artigos. Filtro de busca restaurado para Tudo. Nenhum crash observado durante esse fluxo. Tema claro, escala ampliada e estado LIDO ainda não testados nesta revisão.

### 2026-12-18 — mudança de direção aprovada pelo proprietário

- Felipe aprovou visualmente o leitor atual e esclareceu que a tela principal também deveria permanecer como era no Folio, usando componentes oficiais Material Expressive, sem redesign.
- Implementação: bd99927 (MainActivity: cabeçalho, dock, cards e controles originais), 7292862 (espaço inferior Notas), 225e753 (previews claro/escuro), 9958763 (teste dock 320dp/200%). Preservado overlay de busca oficial full-screen já validado, acionado pelo dock. Não modificado o código visual do leitor, mas transição shell deve ser validada.
- AGENTS, DESIGN, SCREEN-SPEC, MOTION, TODO e CHANGELOG revisados. CI/APK desta revisão ainda não verificados.

### Modelo de próxima entrada

```
Data / sessão:
HEAD inicial → HEAD de código final:
Objetivo / ME-ID:
Implementação e arquivos:
Decisões e motivos:
Commits / CI / release / previews:
Testes JVM / Android / lint / assinatura:
Smoke físico (versão, casos, resultado):
Pendências e bloqueios:
Próxima ação concreta:
```

### 2026-12-18 — renomeação
- Repositório renomeado para Folio-MD por solicitação de Felipe, preservando ID 1501419299, histórico e pacote Android. Nome do aplicativo ainda não alterado nesta etapa.

### 2026-12-18 — Release 22, smoke físico e diagnóstico da regressão Android

Data / sessão: 18/12/2026
HEAD inicial → HEAD de código final: 08499e7 → 08499e7 (árvore limpa; alterações desta sessão são documentais e de workflow)
Objetivo / ME-ID: validar Release 22 (restauração ME-02/03) no POCO e diagnosticar falha de CI
Implementação e arquivos: nenhuma alteração de código de aplicação nesta sessão. Diagnóstico de CI em `material-android.yml`
Decisões e motivos: causa raiz do job `android-regression` é ausência de aceleração no runner; corrigir habilitando KVM e mantendo o teste real sem mascarar falhas
Commits / CI / release / previews:
- Releases 21 e 22 publicadas pelos runs 50327518066 e 50328107719; validate e publish success; android-regression failure na etapa "Run Android ICU anchor regression on emulator".
- Release 22 assets: APK 12.342.174 B (SHA256 `1c13ed1e16bd82652426a076e4ac099d7b6dabcf23a41ce0912ae26410dcfbbd`), `Material-Expressive-Previews.zip` (79 PNGs), assinatura e SHA256SUMS.txt.
- Previews claro/escuro da Biblioteca conferidas e compatíveis com a composição restaurada.
Testes JVM / Android / lint / assinatura: aprovados no CI 50328107719 (validate/publish). Regressão Android instrumentada não executou por falha de infraestrutura do emulador.
Smoke físico (versão, casos, resultado):
- POCO X8 Pro `PZLNMRJNQSBER88T`; atualização sobre 1.0.19-ci.20.1 para 1.0.19-ci.22.1 (versionCode 22001), dados preservados (5 artigos).
- Aprovados: cabeçalho compacto "Folio"/"5 para ler" com +/ajustes; linha "Todos · 5"/"Recentes"; cards editoriais com miniatura à direita, autor/site, status NÃO LIDO e tempo/data; dock flutuante Biblioteca/Notas/Arquivo e botão de busca separado; rolagem até o ponto em que o quinto artigo aparece parcialmente sob o dock; aba Notas com busca e vazio "Nenhuma anotação encontrada."; aba Arquivo com vazio "Nenhum artigo arquivado"; busca full-screen com filtro Tudo, digitação "Neuralink" → "1 resultado", Back fechando IME e depois overlay; abertura do artigo Neuralink no leitor (site, data, título, autor, tempo de leitura, imagens offline, barra Voltar/Aa/Lido) e retorno; tema claro e fonte 200% após force-stop/relançamento.
- Configurações restauradas: `font_scale=0.9`, `cmd uimode night yes`. Logcat sem `FATAL EXCEPTION`/`AndroidRuntime` nas últimas 400 linhas; não prova ausência global de ANR.
- Não coberto: visibilidade integral do último item acima do dock, estado LIDO, exclusão, organização, ajustes, captura, Drive/OAuth.
Pendências e bloqueios:
- Infraestrutura android-regression corrigida e validada no run 50331739452; Release 26 passou novamente no run 50353899042. O follow-up local ainda não foi testado.
- `docs/VALIDATION.md` atualizado para exigir sucesso de validate e android-regression antes de publish.
Próxima ação concreta: validar a rodada visual ME-09 (paleta oliva, empty states e FolioMotion) com previews e CI; instalar a build no POCO, revisar claro/escuro e transições. ME-06/07/08 permanecem adiadas até o proprietário reavaliar.

### 2026-12-18 — fechamento do CI e início do ME-04

Data / sessão: 18/12/2026
HEAD inicial → HEAD de código final: 08499e7 → f8fb982 (workflow + documentação; código de app inalterado)
Objetivo / ME-ID: validar correção do job `android-regression` e preparar ME-04
Commits / CI / release / previews:
- Run [50331739452](https://github.com/felipeolimadev/Folio-MD/actions/runs/50331739452) em `f8fb982` (`workflow_dispatch`, `publish=false`): `validate` success (compilação, testes JVM/previews, lintRelease, APK assinado), `android-regression` success (`disable Linux hardware acceleration: false`, `Boot completed in 27823 ms`, `Running tests on devices: test(AVD) - 15`, `BUILD SUCCESSFUL in 3m 43s`), `publish` skipped. Nenhuma release nova criada; Release 22 segue como Latest.
Decisões e motivos: manter o job instrumentado real sem `continue-on-error`; `publish=false` evita release redundante de código inalterado.
Pendências e bloqueios: nenhum bloqueio de CI conhecido. Avisos de depreciação (`actions/setup-java@v4`, Node 20) não falham o run.
Próxima ação concreta: validar o follow-up de renderer e previews no CI, publicar Release 27 apenas após validate + android-regression e, quando o dispositivo estiver disponível, fazer smoke físico sem limpar dados.

### 2026-12-18 — execução ME-04 (leitor aprovado)

Data / sessão: 18/12/2026
HEAD inicial → HEAD de código final: f8fb982 → 5517bb0 (commit publicado na main)
Objetivo / ME-ID: ME-04 — limpeza de legado Haze/glass/Artefact sem mudança visual; correção de separador Markdown (`___` exibido literal)

Implementação e arquivos:
- MaterialComponents.kt: removido `blur` de FolioCard; `solid` de FolioIconButton; `immediate` de FolioBackButton; parâmetros órfãos `selectedSurface`/`selectedInk`/`selectedTintAlpha`/`opaqueSelection`/`selectedBlur`/`selectedRestingLens` de FolioNavigationBar (mantido `labelReveal`)
- MainActivity.kt: removido enum `SurfaceLevel`; variáveis `glassRefractionPercent`/`glassReadabilityPercent`; simplificado `FloatingMaterialContainer` (só `modifier`/`shape`/`border`/`content`); `ReadingProgressIndicator` (removido `useHaze`/`darkTheme`/`refractionPercent`/`readabilityPercent`/`speechPlaying`); `UndoActionBar` (parâmetros legacy removidos); `FolioSnackbar` (parâmetros legacy removidos); `ReaderSearchField` (parâmetros legacy removidos); `SearchFieldOverlay` (sem chamador externo — removido); `SettingsScreen` (parâmetros `reduceTransparency`/`onReduceTransparencyChange` removidos da assinatura; chave `glass_reduce_transparency` mantida em ShareOverlayActivity.kt)
- FolioMaterialTheme.kt: removidas constantes no-op `FolioRefractionPercent`/`FolioReadabilityPercent`; parâmetro `reduceTransparency` de `FolioTheme` removido
- Chamadores ajustados: FolioReaderActions.kt (blur, solid), FolioTextContextMenu.kt (blur), ReaderNavigation.kt (parâmetros órfãos), ShareOverlayActivity.kt (reduceTransparency mantido na lógica, removido da chamada FolioTheme), todos os arquivos de preview/teste com FolioTheme
- markdown/MaterialMarkdown.kt: adicionada `isHorizontalRuleText()` e tratamento no `inline()` e `Render` para texto que consiste apenas em `_`/`-`/`*` (renderiza HorizontalDivider; não afeta AST/âncoras/persistência)

Decisões e motivos:
- Remover apenas parâmetros/constantes/tipos órfãos sem efeito na renderização, preservando aparência e interações aprovadas
- Não alterar `ReaderColorTokens`/`ReaderContentTheme` (ativos); não mudar cores/dimensões/espaçamentos/textos/semântica/insets/layout
- Não remover dependências Gradle (JetBrains Markdown/Klead necessárias); não unificar bifurcação `useHaze`/`useRealGlass`
- Correção do separador é defensiva: texto de 3+ caracteres `_`/`-`/`*` vira HorizontalDivider; underscores em palavras não são afetados

Commits / CI / release / previews:
- Commit [5517bb0](https://github.com/felipeolimadev/Folio-MD/commit/5517bb0) publicado na `main` (31 arquivos, 222 inserções, 239 deleções + MarkdownSeparatorTest.kt novo)
- Run [50352595690](https://github.com/felipeolimadev/Folio-MD/actions/runs/50352595690) (`publish=false`): `validate` success, `android-regression` success, `publish` skipped — CI aprovado na nuvem (compilação, testes JVM, lintRelease, previews Roborazzi, regressão Android instrumentada)
- Run [50353899042](https://github.com/felipeolimadev/Folio-MD/actions/runs/50353899042) (`publish=true`): **concluído com sucesso** — `validate` success, `android-regression` success, `publish` success. Release `material-26-1` publicada com assets: `Material-Expressive.apk` (12.309.406 B), `Material-Expressive-Previews.zip` (1.000.549 B), `Material-Expressive-signing.txt` (1.039 B), `SHA256SUMS.txt` (287 B)
- APK release assinado: gerado e publicado na nuvem pelo CI (keystore disponível); não gerado localmente

Testes JVM / Android / lint / assinatura:
- Testes de lógica pura aprovados localmente: ReaderNavigationContentTest, ReaderToolsTest, ReaderAstDiskCacheTest, MarkdownSeparatorTest (novo, 6 testes: `___`, `---`, `***`, `<hr>` não separador, `\___` escape, underscores legítimos)
- Testes de Compose UI (FolioActionBarTest, FolioMarkdownSelectionTest, MaterialNavigationTest): falham com `UnsatisfiedLinkError` no ambiente local (mesma falha do baseline, não regressão de código); aprovados no CI via `validate`
- `:app:lintRelease` aprovado no CI

Smoke físico: não executado (sem dispositivo POCO conectado nesta sessão).

Pendências e bloqueios:
- Comparação visual de previews: aprovada no CI (run 50352595690)
- Regressão Android instrumentada: aprovada no CI (run 50352595690, `android-regression` success)
- APK release assinado: aprovado na nuvem via CI run 50353899042 (release `material-26-1` publicada)
- Smoke físico no POCO: não executado nesta sessão (dispositivo não conectado)

Próxima ação concreta: instalar a Release 26 no POCO por atualização sobre a Release 22 e validar o artigo Neuralink. O conector Poco_X8_Pro não estava disponível nesta sessão; smoke físico permanece pendente.

### 2026-12-18 — ME-04 e ME-05 concluídos; Release 37 publicada

HEAD de código/testes: `a491191f7ec19368cf4b70820ffa807d469cd2a7` (main).

Release e CI:
- Release [`material-37-1`](https://github.com/felipeolimadev/Folio-MD/releases/tag/material-37-1), criada do HEAD acima.
- Run [50360584518](https://github.com/felipeolimadev/Folio-MD/actions/runs/50360584518): `validate`, `android-regression` e `publish` aprovados.
- Compile, testes Compose/Robolectric, Roborazzi, galeria HTML, lintRelease, assembleRelease, apksigner v2 e applicationId conferidos.
- Android ICU instrumentado passou em emulador API 35.
- APK: `1.0.19-ci.37.1`, versionCode `37001`, package `com.felipeolimadev.folio.materialexpressive`, SHA-256 `1d43ddcbf1de711646c5a72e2e61a68af9338748803632a3ec12eacf13e711dc`.
- Certificado v2 SHA-1 `1dba0d71f2a48fb747a7a1821e0d383181296994`, igual ao das releases anteriores do fork; atualização por cima da instalação existente mantém compatibilidade de assinatura.
- Limitação: `MATERIAL_GOOGLE_WEB_CLIENT_ID` não configurado. Release offline-only; Google Drive login/sync indisponível até configurar o OAuth Web client ID.
- Smoke físico POCO não executado: conector de dispositivo indisponível nesta sessão.

ME-04:
- Classificador Markdown reconhece apenas runs uniformes de três ou mais marcadores, com espaços/tabs opcionais.
- Renderização cobre parágrafos, blockquotes e nós de regra; inline escapes, code spans e fenced code continuam literais.
- Testes de unidade e renderização real cobrem cinco divisores, blockquote, marcadores mistos, escapes e code spans; previews claro/escuro incluídos.

ME-05:
- “Editorial (Fraunces)” e “Moderna (ReaderSansFont)” foram substituídos por “Com serifa” e “Sem serifa”, correspondentes às famílias reais do sistema.
- Presets, família, tamanho e espaçamento podem quebrar linha sem truncamento em layouts compactos.
- Testes verificam estado selecionado de família/interlinha e folha tipográfica em 320dp/200%.
- Teste de seleção em 320dp/200% cobre dock contextual, salvar nota, destacar, remover destaque e copiar. A revisão de código confirmou ações Compose acessíveis e preservou o comportamento existente.

Próxima etapa — ME-09 (acabamento visual e animações):
- Restaurar e validar a paleta oliva original em claro/escuro, sem dynamic color automático.
- Revisar Biblioteca, Notas, Arquivo, Ajustes, busca, folhas, leitor aprovado e estados vazios; corrigir hierarquia, contraste, superfícies, densidade e consistência sem redesenhar o leitor.
- Consolidar transições em FolioMotion, testar navegação rápida, dock/progresso, busca, captura, seleção, Back, IME e escala de animação zero.
- Só depois retomar ME-06/07/08. Trabalhar apenas em `main`, sem branch e sem alterar banco ou contratos de sync.


### 2026-12-18 — ME-09 prioridade visual e movimento (em andamento)

- Prioridade expressa de Felipe: pausar ME-06/07/08 e trabalhar primeiro no acabamento visual e nas animações; não redesenhar estruturalmente o leitor aprovado.
- Causa cromática confirmada: FolioTheme usava dynamicColor=true por padrão e o esquema dinâmico do POCO substituía a paleta de marca por tons quase monocromáticos; o fallback do fork também era azul/índigo.
- Paleta oliva original recuperada do histórico do próprio repositório (commit histórico 33fe7b4 / FolioColorTokens): claro primary #58664C, canvas #F4F1E9, surface #FBF9F4; escuro primary #B8C99F, canvas #20231E, surface #292D26. MaterialTheme.colorScheme continua sendo a fonte semântica; dynamic color passa a ser opt-in.
- Código ME-09 já enviado ao main: FolioMaterialTheme restaura a paleta; FolioMotion centraliza timings/transições; LocalReaderReduceMotion duplicado removido; FolioEmptyState melhora vazios; MaterialComponents dá altura compacta ao dock, aplica seleção oliva e faz FolioBottomSheet envolver conteúdo curto com limite máximo. ReaderNavigation adiciona fade de canvas atrás do dock para não expor texto sob os intervalos; ArticleRow reduz o intervalo vertical dos cards de 12dp para 8dp. Teste de layout claro/escuro do sheet adicionado.
- Documentação normativa atualizada para priorizar ME-09 e adiar ME-06/07/08.
- Validação: git diff --check aprovado. CI 50377101174 passou no primeiro passe de paleta/motion/empty states. CI 50378975290 passou em compile, testes, Roborazzi, lint, APK assinado e regressão Android para dock/altura do dock/bottom sheet (HEAD 76ba689). O fade do dock foi adicionado em aa286345 e a densidade dos cards foi reduzida em b06d264. CI 50380959754 falhou apenas por import ausente de androidx.compose.foundation.background; corrigido. CI 50381705059 aprovou compile, JVM/Roborazzi, lint, APK assinado e regressão Android para a versão de fade 44dp. O fade foi reforçado para 56dp/92% em 9aa5950 e aguarda nova validação. Gradle local não chega à compilação porque host SentinelX não possui Android SDK completo. Nenhuma release nova publicada. O conector MCP Poco_X8_Pro ficou indisponível durante esta rodada; smoke físico e instalação no POCO permanecem pendentes.
- Estado de trabalho: main remoto em 42baabd; o checkout local tem histórico de commits divergente por falha transitória do Git transport, mas os arquivos foram espelhados no main via GitHub MCP. Próxima ação: dispatch publish=false para HEAD 42baabd, corrigir falhas, inspecionar previews novos, depois publicar APK validado e testar no POCO.


### 23/12/2026 — sincronização documental da Release 44 / ME-09

- Corrigida a autoridade documental: TODO e contexto mestre agora apontam para Release 44 e CI 50814568124, em vez de Release 37 / estado de 18/12.
- HEAD remoto: `ae0e8e047856c674330fd07c098763a2ba76847c`. Código ME-09: paleta oliva, FolioMotion, empty states, dock compacto com seleção explícita e fade de 56dp/92%, cards da Biblioteca com espaçamento de 8dp e bottom sheets wrap-content.
- CI 50814568124: jobs `validate`, `android-regression` e `publish` success. Regressão ICU instrumentada executada em emulador API 35. Release [material-44-1](https://github.com/felipeolimadev/Folio-MD/releases/tag/material-44-1) contém APK de 12.325.798 bytes, previews ZIP de 1.194.759 bytes, signing.txt e SHA256SUMS. APK SHA-256 `99737e970aba1cc8dab94e8efad4152bdd2af601503a49e493519ece6a1ad678`.
- Tentativa de inspeção do POCO X8 Pro: chamadas de estado e shell do conector falharam internamente, sem retorno do estado do dispositivo. Nenhuma instalação ou interação física foi realizada nesta sessão. Não confundir CI/emulador com smoke físico.
- ME-09 permanece aberto exclusivamente para inspeção real no dispositivo e comparação visual das variantes atuais; não há evidência de jank/frame pacing. Não declarar performance ou transições físicas aprovadas a partir de screenshots estáticos.
- Limitação operacional mantida: `MATERIAL_GOOGLE_WEB_CLIENT_ID` ausente; Google Drive login/sync indisponível nesta release offline-only.
- Próxima ação: quando o POCO voltar a responder, confirmar pacote/versão e dados existentes; instalar Release 44 como atualização sem limpar dados; executar checklist físico descrito em `docs/VALIDATION.md`. Depois retomar ME-06, sem criar branch e sem alterar o Folio original.


### 23/12/2026 — inspeção das previews Release 44

- Baixado o artefato `material-validation` do run 50814568124 e extraído em ambiente temporário para inspeção; galeria contém 91 PNGs.
- Inspeção visual amostral de `library-destination-light/dark`, `notes-empty-dark`, `archive-empty-dark`, `dock-morph-navigation-light`, `dock-morph-transition-light` e `material-foundation-light`: paleta oliva consistente em claro/escuro, estados vazios legíveis, dock e fade presentes.
- A preview da Biblioteca mostra o terceiro card parcialmente atrás do dock na posição inicial. Código das listas define `contentPadding.bottom = 128dp`, mas a acessibilidade integral do último item ainda deve ser confirmada no POCO por rolagem até o fim.
- Relatório de testes do artefato: 483 testes JVM/Robolectric, 0 falhas, 0 ignorados; 91 previews PNG. Isso é evidência de testes e screenshots estáticas, não de movimento/performance real.


- HEAD documental final desta sessão: main atualizado com os registros desta rodada. As alterações desta sessão são somente documentação; não houve mudança de código de aplicação, portanto não foi disparado novo build nem nova release. O código de aplicação permanece no commit validado/publicado `ae0e8e047856c674330fd07c098763a2ba76847c`.


## 7.1 Vitro — vidro seletivo (23/12/2026)

- O plano anterior baseado em MaterialGlass (`docs/MATERIALGLASS-INTEGRATION.md`, commit documental `1478fa006ee0ec7bec927dcff5758b02286d24ea`) foi substituído por **Vitro** (`https://github.com/itshedimisawi/vitro`, Apache-2.0, `io.github.itshedimisawi:vitro:0.1.0`).
- `docs/VITRO-INTEGRATION.md`, `AGENTS.md`, `docs/DESIGN.md`, `docs/SCREEN-SPEC.md`, `docs/MOTION.md`, `docs/VALIDATION.md`, `TODO.md` e `THIRD_PARTY.md` foram atualizados para autorizar e documentar o vidro seletivo via Vitro nos controles flutuantes (`ReaderFloatingNavigationBar` e `ReaderToolbarActionGroup`), preservando Material 3 Expressive e a paleta oliva.

### 23/12/2026 — ações superiores do leitor com Vitro

- Base `e236eb61f4d5d0dd689e149843824eff6cbe308c`, Release 47 e CI 51411500309 aprovados. A versão instalada no POCO correspondeu ao SHA-256 do APK publicado. Biblioteca, Notas, Arquivo, busca e leitor foram inspecionados no aparelho, com animações e tema restaurados. Medições de desempenho e rotação continuam pendentes.
- Implementados Vitro nos botões separados Voltar, Tipografia, Lido e Mais opções, respeitando `useRealGlass`, fundo disponível e transparência reduzida. Mantidos alvos de 48dp e callbacks. Previews claro/escuro e teste de fallback adicionados.
- Compilação Kotlin local passou. O conector expirou durante os testes locais; a validação completa e os renders ainda precisam de confirmação. Próxima ação concreta — executar o CI com publicação condicionada aos gates e inspecionar a galeria antes do smoke físico desta alteração.

### 23/12/2026 — expansão visual da busca do dock

- O checkpoint anterior `da4ba58574a4e3362e160601f400226367a0ce88` passou no CI 51422893945 e foi publicado na Release 48. O APK foi instalado por atualização no POCO sem limpar dados. A tela do leitor foi inspecionada. O teste físico dos cliques de Tipografia e menu foi inconclusivo.
- Corrigido o fundo opaco da lupa com Vitro. O botão se expande visualmente antes de abrir a busca Material em tela cheia. A transição respeita movimento reduzido.
- Previews claro/escuro e teste de abertura adicionados. Compilação Kotlin local passou. Testes, galeria, CI e smoke desta alteração ainda precisam de confirmação.
- Próxima ação concreta — concluir a compilação dos testes, executar o CI com publicação condicionada aos gates e inspecionar a expansão no dispositivo.
- CI 51427119767 aprovou a regressão Android e falhou em um teste de teclado com movimento reduzido. A abertura sem animação agora chama a navegação imediatamente. Adicionado teste da abertura após a animação normal. Revalidar no CI antes de publicar.

### 23/12/2026 — Release 50, busca do dock validada em CI

- Código publicado em `922fb56032058886e0349a65ffb9680c26fa628b` na `main`. [CI 51428457663](https://github.com/felipeolimadev/Folio-MD/actions/runs/51428457663) aprovou validate, android-regression e publish. [Release 50](https://github.com/felipeolimadev/Folio-MD/releases/tag/material-50-1) publicada com APK assinado e galeria.
- Inspecionados os seis PNGs Roborazzi da busca, recolhida, intermediária e expandida, em claro e escuro. O botão transparente e a barra aparecem nas capturas. Os previews são quadros estáticos e não comprovam fluidez.
- O CLI compose-preview falhou ao resolver os identificadores dos previews. Os quadros foram gerados pelo teste Roborazzi no CI e inspecionados na galeria publicada.
- O POCO não estava conectado ao ADB durante a tentativa de atualização, e o conector retornou erro interno. Nenhuma instalação da Release 50 foi feita. Próxima ação concreta — instalar por atualização quando o aparelho estiver disponível e testar expansão, teclado, Back e movimento reduzido.
