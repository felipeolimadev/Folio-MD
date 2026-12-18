# Folio - MD — Contexto Mestre Vivo

> Memória operacional compartilhada entre agentes. Criado em 18/12/2026. Atualizar a cada etapa relevante, antes de encerrar uma sessão ou transferir trabalho. Não é necessário criar handoffs separados.
>
> Último estado de código observado na criação: `6972b9e3baa48f62aa85f6bb1e41442fdd5c8aca`. Este documento e atualizações documentais posteriores não invalidam o APK desse mesmo código, mas nenhuma validação deve ser atribuída a alterações de código não testadas.

## 1. Retomada em menos de um minuto

- **Decisão expressa de Felipe, 18/12/2026:** o fork deve manter a composição e interações do Folio original, substituindo os componentes visuais por Material 3 Expressive oficial. O leitor atual da Release 20 foi aprovado; cancelar seu redesign (ME-04), limitar mudanças a bugs, limpeza de legado e validação. Não usar o plano de redesign anterior como instrução.
- Trabalhar exclusivamente em [felipeolimadev/Folio-MD](https://github.com/felipeolimadev/Folio-MD), branch main. Não tocar no Folio upstream.
- Última release confirmada antes desta alteração: [material-20-1](https://github.com/felipeolimadev/Folio-MD/releases/tag/material-20-1), instalada no POCO; clipping e busca por autor/domínio validados. CI validate/publish aprovados, regressão instrumentada falhou.
- ME-02/03 revisados: commits bd99927, 7292862, 225e753 e 9958763 restauram o cabeçalho compacto Folio, filtros/ordenação em uma linha, cards com títulos à esquerda e miniatura à direita, dock flutuante Material com busca oficial full-screen acionada pelo dock e morphing existente para o progresso. Espaço inferior da lista de notas/arquivo reservado; testes/previews atualizados. Não houve redesign de ArticleScreen/ReaderTopActions/ReadingProgressIndicator. Mudanças no shell precisam de verificação física da transição.
- Próxima ação: confirmar HEAD e CI mais recentes, compilar/testar a revisão de restauração; verificar previews reais e instalar APK assinado no POCO preservando dados. Testar navegação, compactação, IME/Back, filtros, ordem, último item acessível, notas/arquivo, leitor sem regressão, status e metadados em 320dp/200% de fonte. Comparar com composição anterior ao commit 4178db4 (baseline Material 3ab83ad) e upstream histórico b222a498. Não repetir testes de revisão anterior como se fossem novos.
- Após validar esta restauração, limpar legado do leitor sem redesign. Próximas fases conforme TODO atualizado. Busca global full-screen foi preservada por já ter sido validada; é escolha desta implementação e não restauração do campo inline antigo.

## 2. Missão, escopo e decisões permanentes

- Projeto dirigido por Felipe Oliveira Lima. O fork tem pacote independente, mas deve preservar a composição visual e interações do Folio original.
- Upstream `felipeolimadev/Folio-by-NOUS`, baseline histórica `b222a498c0400b359de5742577b0a4f141d586e8`. Não editar upstream, seu design system, releases, assinatura ou dados.
- Não criar branches sem autorização expressa. Não reverter trabalho concorrente. Conferir HEAD e diff antes de qualquer escrita; nunca force-push.
- UI: AndroidX Jetpack Compose, Material 3 Expressive oficial. Foundation para layout é permitido. Não reintroduzir Artefact, NOUS DS, Haze, liquid glass, shaders decorativos ou biblioteca de componentes externa. Bibliotecas não-UI (Klead, JetBrains Markdown, Coil, Room etc.) permanecem. Nomes e parâmetros legados podem ainda existir como compatibilidade; não confundir com dependência real.
- Preservar composição, hierarquia, navegação e movimento aprovados; trocar componentes por equivalentes Material oficiais, corrigindo apenas problemas concretos. Usar colorScheme, shapes, typography e MotionScheme oficiais, cores dinâmicas com fallback, contraste AA, alvos >=48dp, layouts 320dp e escala de fonte 200%. Respeitar insets, IME, Back e redução de movimento.
- Preservar todas as funções: captura, leitura offline, variantes Markdown, cache, favoritos, arquivo, notas e destaques, busca, coleções/tags, maior progresso e posição exata, índice, links, TTS, mídia, backup/restauração, Drive Sync. Não modificar contratos de armazenamento por aparência.
- Application ID: `com.felipeolimadev.folio.materialexpressive`; namespace Kotlin histórico `com.felipeserver.nous_readitlater` é intencional. Não alterar package ou chave de distribuição.
- Preferência de revisão: previews reais Roborazzi claro/escuro, galeria HTML com imagens; apresentar imagens reais quando acessíveis (não substituir por mockup ou PDF). Publicar APK diretamente em GitHub Releases, não somente ZIP de artefato. Instalar por cima da versão anterior quando disponível, sem desinstalar/limpar dados.

## 3. Autoridade documental e mapa de código

Ler `AGENTS.md` e este arquivo em toda retomada. `TODO.md` define prioridades; `docs/DESIGN.md`, `docs/SCREEN-SPEC.md` e `docs/MOTION.md` definem design alvo; `docs/VALIDATION.md` define gates; `CHANGELOG.md` registra mudanças. Este contexto consolida fatos e localização do trabalho, não substitui regras normativas. Em caso de discrepância, verificar Git/testes/CI e corrigir o documento desatualizado, sem inventar aprovação.

| Área | Referência |
|---|---|
| App Android | `app/`, Gradle Kotlin DSL, `gradlew`, `gradle.properties` |
| Telas e navegação | `app/src/main/java/com/felipeserver/nous_readitlater/MainActivity.kt` |
| Tema e componentes de transição | `FolioMaterialTheme.kt`, `MaterialComponents.kt`, `ReaderColorTokens.kt` no pacote principal (conferir árvore atual) |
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
| ME-01 | Fundação Material Expressive | Publicada na 17; regressão Android não comprovada |
| ME-02 | Navegação e scaffold | Dock e cabeçalho originais restaurados no código; CI/POCO pendentes |
| ME-03 | Biblioteca | Cards editoriais e controles compactos restaurados no código; CI/POCO pendentes |
| ME-04 | Leitor | Redesign cancelado; aparência aprovada na 20; limpeza e validação pendentes |
| ME-05 | Tipografia e seleção | Pendente |
| ME-06 | Notas e Arquivo | Redesign específico pendente (navegação básica já funcional) |
| ME-07 | Ajustes e operação | Pendente |
| ME-08 | Captura, adicionar link e organização | Redesign específico pendente |
| ME-09 | Motion e responsividade | Pendente; validar também etapas anteriores |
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

- Workflow manual (`workflow_dispatch`), jobs validate, android-regression e publish; publish depende de validate, não do job de emulador. Não alterar essa política silenciosamente.
- CI 17 e 18: regressão falhou ao iniciar emulador API 35, timeout esperando boot. Não atribuir automaticamente a código Kotlin.
- `94300f8652008e3deecc97456d4bb48339ead7f8`: adiciona pacotes do emulador/SDK e verificação explícita. [CI 19](https://github.com/felipeolimadev/Folio-MD/actions/runs/50320392134): validate aprovado, regressão falhou no setup (a lista YAML multilinha foi passada como um único argumento), publish falhou; não considerar release 19 existente sem consultar.
- `a69e1ad5df3ed84f01a80345aae2a6c1fd52e160`: lista de packages separada por espaços para setup-android. [CI 20](https://github.com/felipeolimadev/Folio-MD/actions/runs/50321058454): validate e publish aprovados; setup e verificação do SDK no job instrumentado aprovados, regressão inicialmente in_progress; posteriormente terminou com falha na etapa instrumentada. Consultar logs finais para confirmar a causa.
- Última release confirmada [20](https://github.com/felipeolimadev/Folio-MD/releases/tag/material-20-1), com APK, assinatura, SHA256SUMS.txt e ZIP de previews. [APK 20](https://github.com/felipeolimadev/Folio-MD/releases/download/material-20-1/Material-Expressive.apk).
- HEAD de código posterior às releases: 6972b9e. Nenhum APK validado para essas três alterações de preview foi verificado neste checkpoint.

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

### Gate imediato — ME-02/03 restaurados

- Verificar CI da revisão atual; corrigir testes e problemas concretos sem voltar ao redesign. Inspecionar galeria HTML real clara/escura, testar POCO e comparar com a composição original. Garantir que dock não encobre último item, cabeçalho compacto não corta contador, tabs e busca acionáveis a 320dp/200%, transição ao leitor sem regressão.
- Buscar causa da falha de CI Android 20 nos logs e resolver sem ocultar falhas.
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
