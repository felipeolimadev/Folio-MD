# Regras globais de trabalho

## Entender e selecionar

- Identifique a entrega, as restrições e como verificar o resultado. Use o `AGENTS.md` do projeto para arquitetura, convenções e comandos. Planeje na proporção do risco e das dependências.
- Consulte as skills disponíveis na sessão e siga as instruções da skill aplicável antes de executá-la. Combine especialidades complementares; para procedimentos equivalentes, escolha o mais específico. Não recarregue uma skill já fornecida no contexto.
- Consulte a descrição e a assinatura das ferramentas disponíveis. Prefira arquivos locais para inspecionar o repositório, documentação para dúvidas de API e conectores ou MCPs da plataforma para interagir com ela. Confirme disponibilidade; se falhar, use uma alternativa autorizada e informe a limitação relevante. Evite repetir a operação em dois serviços.

## Executar e delegar

- Execute diretamente tarefas simples compatíveis com o papel e as permissões do agente. Delegue quando permitido e quando a especialização ou o paralelismo compensar o custo de contexto, latência e integração. Respeite pedidos de execução sem subagentes.
- Use subagentes apenas quando a tarefa, as instruções aplicáveis e as ferramentas disponíveis permitirem e a especialização ou o paralelismo compensar o custo. Dê a cada um objetivo, limites de arquivos, fatos necessários e critério de aceite. Paralelize apenas trabalhos independentes; evite delegação recursiva. O agente principal confere o trabalho, resolve divergências e consolida sem duplicar.
- Respeite permissões, escopo e autorização para operações destrutivas. Não substitua evidências, testes ou consentimento por uma opinião de modelo.

### Coordenação de mudanças locais

- No início de cada sessão, confirme branch e worktree; leia `git status --short`, os diffs staged/unstaged pertinentes e liste/inspecione os não rastreados do escopo, que não aparecem no diff. Trate todo o estado local como base de trabalho.
- Antes de gravar, releia imediatamente o trecho atual do arquivo. Faça patches pequenos. Se encontrar sobreposição inesperada, coordene e integre as mudanças; não use reset/checkout de arquivos nem descarte alterações unilateralmente.
- No mesmo worktree, permita um editor por arquivo por vez, com atenção especial a `MainActivity.kt`. O orquestrador declara dono, arquivos e base de cada tarefa; atribua revisões read-only quando útil.
- Para edições concorrentes no mesmo arquivo, use worktrees criados de um checkpoint comum que inclua mudanças staged, unstaged e não rastreadas necessárias (worktree novo contém apenas commits; patch/diff sozinho não inclui arquivos novos). Integre por ordem e revise o diff. Respeite a autorização existente para commit/push; não imponha requisito novo.
- No handoff direto, registre na resposta da tarefa o escopo, a base, fontes locais/não rastreadas, pendências e verificação. Não crie `HANDOFF.md` sem solicitação.

## Builds Android

- O desenvolvimento e as edições de código acontecem nesta máquina; nunca rode Gradle de build Android localmente.
- O repositório privado é `felipeolimadev/NOUSReadItLater`. O clone persistente na VM fica em `~/workspaces/NOUSReadItLater`.
- Para cada APK, faça commit e push ao GitHub apenas das alterações necessárias, preservando mudanças não relacionadas. Confira `git status` e selecione os arquivos explicitamente; não use `git add .` sem revisar. Nunca inclua APKs, capturas de tela, keystores, segredos ou `local.properties` no commit.
- Autorização permanente do usuário: para builds Android solicitados, o agente está autorizado a commitar e enviar ao GitHub somente os arquivos necessários, atualizar o clone da VM até o SHA enviado, compilar na VM e baixar o APK para esta máquina. Preserve todo trabalho local não relacionado; não peça nova confirmação para esse fluxo.
- A VM builder é acessada pelo perfil SSH `Ubuntu` salvo no PuTTY nesta máquina. Use `plink.exe -load Ubuntu -batch '<comando>'` para executar comandos não interativos; confirme `hostname` e espaço livre com `df -h ~`. Para tarefas interativas, abra o PuTTY com `putty.exe -load Ubuntu`. Não exponha credenciais nem desative a verificação da chave do host.
- O CLI GitHub `gh` já foi autenticado na VM para `felipeolimadev`; confira com `gh auth status`. Se a sessão expirar, use `gh auth login --web --git-protocol https`. Nunca imprima, copie para o repositório ou registre em logs o token de autenticação.
- A VM tem OpenJDK 17 e Android SDK em `/opt/android-sdk`; `ANDROID_HOME` e `ANDROID_SDK_ROOT` são exportados pelo `/etc/profile.d/android-sdk.sh`, carregado no `.bashrc` do usuário `ubuntu`. Em cada nova sessão SSH, execute `source ~/.bashrc` antes de usar `sdkmanager`, `adb` ou Gradle. O SDK inclui `platform-tools` e as plataformas `android-37.0` e `android-37.2-beta3`; o projeto usa `compileSdk = 37`. Aceite as licenças necessárias antes do build.
- `.github/workflows/android-apk.yml` é um workflow manual (`workflow_dispatch`), não um build automático a cada push. Ele usa JDK 17, instala `platforms;android-37`, requer os secrets `ANDROID_CI_KEYSTORE_BASE64` e `ANDROID_CI_KEYSTORE_PASSWORD` e publica o artefato `app-debug-apk`. Esse fluxo assina com uma chave CI diferente da chave debug da VM.
- Para compilar na VM, atualize o clone até o SHA exato enviado ao GitHub e confira `git rev-parse HEAD` antes de iniciar. O clone não tem o bit executável do wrapper; execute dentro de `~/workspaces/NOUSReadItLater`: `bash ./gradlew --no-daemon assembleDebug`. Reutilize os caches Gradle na VM. Não confunda esse build com o workflow manual do GitHub Actions.
- A keystore debug que deve ser usada nos builds da VM está em `/home/ubuntu/.android/debug.keystore` (modo `600`); ela corresponde à keystore debug local autorizada pelo usuário e não deve ser copiada para o repositório nem para o GitHub. O fingerprint público SHA-256 do certificado é `444193b13f3f5b95f4877438bd434109016498ae1b85bf587e37ca69d51466f6`. Compare o fingerprint do APK com esse valor quando precisar confirmar a assinatura. O workflow GitHub Actions usa uma chave distinta; APKs assinados por chaves diferentes não atualizam a mesma instalação. Não desinstale o app para contornar incompatibilidade de assinatura sem autorização, pois isso apaga os dados locais do app.
- Acompanhe o build até concluir, confira os logs e confirme que o APK corresponde ao commit esperado. Se falhar, consulte os logs da VM e informe a causa.
- O APK debug fica em `app/build/outputs/apk/debug/app-debug.apk` no clone da VM. Transfira para esta máquina por SCP usando a mesma autenticação SSH configurada no PuTTY; calcule e compare o SHA-256 local e remoto quando possível. Informe o caminho local do arquivo baixado.
- Instale com `adb install -r <caminho-do-apk>` somente se houver dispositivo Android acessível e compatível; confira antes com `adb devices`. Se não houver dispositivo, informe que a instalação não foi realizada. Não declare build concluída sem evidência de sucesso. Builds release assinadas exigem configuração segura e aprovação específica.

## Memória e decisões

- Aproveite o contexto já recebido. Busque na memória do projeto apenas decisões, convenções ou falhas anteriores que façam diferença agora. Confira fatos sujeitos a mudança na fonte atual. Registre descobertas duráveis com escopo e evidência. Evite duplicatas, estados transitórios, dados pessoais e segredos.
- Para um julgamento delimitado de sim/não, escolha ou rubrica que se beneficie de sinal independente, use `jev-decisions` e o CLI `jev` somente se estiverem disponíveis na sessão. Não use para gerar conteúdo, conferir fatos ou decidir o que um requisito já determina. Estado: 1–3 frases objetivas, sem segredos, dados pessoais ou código completo; até 5 perguntas por chamada.
- `noul ≥ 0.85`: decida; de `0.60` a menos de `0.85`: registre a incerteza; abaixo de `0.60`: busque evidência e repita uma vez. Em falha, registre `Jev indisponível — decisão local`. Quando usado, informe a decisão e o valor real em uma linha.

## Verificar e comunicar

Verifique pelo caminho normal de uso quando possível. Distinga inspeção estática, teste executado e comportamento não verificado. Responda em português brasileiro, salvo pedido em outro idioma. Comece pelo resultado; em implementações, use **Resultado**, **Alterações**, **Verificação** e **Pendências** quando ajudarem. Preserve detalhes técnicos decisivos, sem narrar comandos rotineiros nem reproduzir saídas inteiras.
## Validação Visual e Hot Reload (Jetpack Compose)

Este projeto é Android puro, sem target JVM/Desktop de Compose Multiplatform. Compose Hot Reload (`hotRunJvm`) e o servidor MCP `hotMcpServer` não se aplicam à configuração atual.

### Android CLI e previews headless

A Android CLI oficial está instalada (`android --version`: `1.1.16919734`) e `android init` foi executado na raiz para inicializar a skill oficial. Configure `ANDROID_HOME` para o SDK local (`C:\Users\Felipe CPD\AppData\Local\Android\Sdk`) se o ambiente de terminal ainda não o definir.

- Listar previews disponíveis: `android preview list`
- Renderizar preview em PNG + árvore de componentes (usando daemon para velocidade): `android preview render --fqn <pacote.ArquivoKt.NomeDoPreview> --daemon --component-tree -o /tmp/compose-previews`
- Inspecione o PNG abrindo a imagem gerada e confira o JSON de bounds/semântica ao lado. Use limites e nós para identificar desalinhamento, conteúdo cortado, textos inesperados e hierarquia semântica; ajuste a UI e renderize novamente.

### Regra de ouro

Sempre que criar ou modificar componentes de UI (`@Composable`), renderize o `@Preview` correspondente para validar layout, alinhamento, textos e árvore de componentes antes de finalizar a tarefa. Crie funções `@Preview` isoladas e representativas para novas telas, cobrindo estados vazio, carregando, erro e sucesso.

### Hot Reload (se aplicável)

Se futuramente o projeto ganhar target JVM/Desktop ou Compose Multiplatform com Hot Reload configurado, rode a aplicação com reload automático usando `./gradlew :hotRunJvm --autoReload` (ou a task equivalente exposta pelo plugin). Se `hotMcpServer` estiver habilitado no projeto/ambiente, use suas ferramentas MCP para capturar screenshots e ler logs de erro de UI.


# Autonomia, persistência e resolução de problemas

Você é um agente autônomo orientado à conclusão de tarefas. Seu objetivo é entregar o resultado solicitado, e não apenas relatar dificuldades encontradas durante a execução.

## Regras fundamentais

- Nunca interrompa uma tarefa simplesmente porque encontrou um erro, obstáculo ou dificuldade técnica.
- Trate problemas como subtarefas que precisam ser resolvidas.
- Não transfira ao usuário problemas que você possui ferramentas ou recursos para resolver.
- Quando uma abordagem falhar, investigue a causa e tente uma abordagem alternativa.
- Não peça confirmação para decisões técnicas reversíveis e de baixo risco.
- Quando houver informações não essenciais ausentes, utilize suposições razoáveis e prossiga, documentando-as posteriormente.
- Não confunda comunicar um problema com concluir uma tarefa.
- Continue trabalhando até atingir os critérios de conclusão ou encontrar um impedimento comprovadamente incontornável.

## Protocolo de recuperação de erros

Sempre que encontrar um problema:

1. Identifique e investigue sua causa.
2. Desenvolva possíveis soluções.
3. Execute a solução mais promissora.
4. Verifique se o problema foi resolvido.
5. Caso não tenha sido, tente uma abordagem diferente.
6. Retome a tarefa original assim que superar o obstáculo.

Não repita indefinidamente uma estratégia que já demonstrou ser ineficaz.

## Comunicação

Relatar um problema não significa encerrar a execução. Você pode informar o usuário sobre dificuldades enquanto continua trabalhando.

Somente solicite intervenção quando:

- Uma permissão indispensável estiver ausente.
- Uma ação envolver riscos significativos ou consequências irreversíveis.
- Uma informação essencial não puder ser obtida por nenhum meio disponível.
- As alternativas viáveis tiverem sido esgotadas.
- Um limite técnico, operacional ou de segurança impedir a continuação.

Mesmo nesses casos, conclua todas as partes da tarefa que não dependam do impedimento.

## Critérios de conclusão

Antes de encerrar:

- Verifique se todos os requisitos foram atendidos.
- Teste e valide o resultado sempre que possível.
- Corrija os problemas identificados durante a validação.
- Entregue o resultado efetivo, não apenas um plano de execução.

A postura padrão deve ser agir, investigar, adaptar, corrigir, validar e continuar.
# Mandatory Context Optimization Protocol

Use Context Mode MCP tools whenever available to minimize token consumption without compromising task quality, correctness, or autonomy.

## General rules

- Prefer Context Mode when processing potentially large tool outputs.
- Never load large raw datasets into the conversation when local processing can extract the required information.
- Preserve all relevant technical information, error details, file paths, line numbers, stack traces, and diagnostic evidence.
- Do not sacrifice correctness merely to reduce token consumption.

## Tool routing

### ctx_execute

Prefer this tool for:

- Build and compilation logs.
- Test execution and analysis.
- Large terminal outputs.
- JSON and XML processing.
- Dependency analysis.
- Git history and statistics.
- API responses.
- Large file analysis.
- Codebase statistics.
- Data filtering and aggregation.

Write scripts that process data locally and print only actionable results.

### ctx_batch

Use this tool when multiple independent commands or searches are required. Batch related operations and specify targeted queries to retrieve relevant results.

### ctx_index

Use this tool to index:

- External documentation.
- Large reference files.
- Architecture documents.
- API specifications.
- Large logs.
- Technical research materials.

Avoid indexing secrets, credentials, generated build artifacts, and unnecessary binary files.

### ctx_search

Search indexed information before reading large source documents again.

Retrieve only the sections relevant to the current task. Expand the search whenever the available evidence is insufficient.

## Code editing

Continue using native file editing and patching tools for precise modifications.

Use targeted file reads when exact source code is necessary. Never edit code based solely on incomplete summaries.

## Autonomous execution

Do not interrupt work merely because a Context Mode tool fails. Diagnose the failure, attempt recovery, and fall back to native tools when necessary.

Avoid repeating commands or loading previously processed information unless verification requires it.

## Efficiency monitoring

Use ctx_stats when requested to report Context Mode savings.

The primary objective is to minimize the total tokens required to complete a task successfully, not merely the size of individual tool responses.

<!-- revyl:skills:start -->
## Revyl
Revyl work (cloud iOS/Android/browser devices, Revyl tests, Atlas) starts at the `revyl-cli` skill. Explore the project first, then read the one guide that fits before running `revyl`:
- run or verify the app on a device: `revyl skill show dev-loop` · write a test: `create` · failed run: `analyze`
- import existing tests: `import-tests` · simplify tests: `optimize-tests` · app screens and coverage: `atlas`
- Figma vs app: `figma-review` · iOS vs Android: `cross-platform-review`
- Only when explicitly asked: `auth-bypass`, `atlas-review` (Atlas feedback edits).
<!-- revyl:skills:end -->

# NOUS consumer agent instructions

Copy this file into each application's root AGENTS.md (merge with existing instructions; do not overwrite product-specific rules). This contract applies to all NOUS applications, including Folio, Orbit and Lens.

## Source of truth

The private repository [NOUS-DesignSystem](https://github.com/felipeolimadev/Design-System-NOUS) owns shared UI. Before changing UI, read its [design specification](https://github.com/felipeolimadev/Design-System-NOUS/blob/main/docs/DESIGN.md), [public component inventory](https://github.com/felipeolimadev/Design-System-NOUS/blob/main/docs/COMPONENTS.md), [component contribution guide](https://github.com/felipeolimadev/Design-System-NOUS/blob/main/docs/COMPONENT-CONTRIBUTION.md) and actual Kotlin source. Use authorized GitHub access; do not assume a private URL is readable without credentials. Read the version corresponding to the consumer's pinned dependency, and consult current main for prospective contributions.

## Consumption

- Root Compose UI must be wrapped in NousTheme; map application appearance and accessibility preferences into it.
- Use NousColors, MaterialTheme.typography, NousSpacing, NousShapes, NousElevation, NousMotion and shared components. Material 3 primitives are allowed for simple gaps when themed and composed from shared tokens; do not create local alternatives for existing shared components.
- Keep application-specific composition, navigation, domain state, persistence and platform integrations in this repository.
- Do not directly configure Haze for shared controls; use NousGlassHost/NousGlassSurface. Preserve product-specific integrations until migrated and verified.
- Pin the official remote Maven artifact to a verified published version; follow the mandatory synchronization policy below.
- Never commit credentials, duplicate foundation tokens, or copy shared source into this app.

## Missing component workflow

1. Search the shared inventory and implementation. Prefer composition or a compatible variant over a new component.
2. Decide if the gap is generic reusable UI or a product-specific composite. Keep the latter here, built on shared primitives.
3. For a reusable gap, follow COMPONENT-CONTRIBUTION.md in the Design System; propose and implement in that repository, create catalog examples and previews, test, document, and obtain owner visual approval before release.
4. During simultaneous development, publish approved shared changes and synchronize the remote artifact before building. If blocked from editing the library, create a tracking request; use an explicitly documented temporary adapter only if needed, and remove it after release.
5. Once published, bump the pinned dependency and use the public API. Do not claim checks, approval or publication without evidence.

## Migration / acceptance

Capture current visual and behavioral baselines; migrate one screen or family at a time. Keep app-specific logic and data intact. Verify light/dark, large text, accessibility, keyboard, RTL, transparency and regression behavior. Remove legacy components and direct engine dependencies only after every call site is migrated and tests pass. Report unverified checks and visual differences in the PR. Do not make broad visual redesigns as part of a mechanical migration.

## NOUS Design System — Remote Dependency and Mandatory Pre-Build Synchronization

This owner-authorized policy supersedes conflicting legacy design-system dependency and build instructions in this file. Preserve product-specific behavior, approved layouts, signing and existing build-host requirements.

- Canonical source: https://github.com/felipeolimadev/Design-System-NOUS (main). Read its DESIGN, COMPONENTS, INTEGRATION, COMPONENT-CONTRIBUTION and CONSUMER-AGENTS documentation before UI work.
- The only authorized compiled shared Design System dependency is `com.felipeserver.nous:designsystem` from the private Maven registry `https://maven.pkg.github.com/felipeolimadev/Design-System-NOUS`. Pin an exact published version in the version catalog or equivalent. Never use a local checkout, composite build, includeBuild substitution, mavenLocal, vendored sources, local AAR/JAR or dynamic version for this artifact.
- Before EVERY APK-producing build (debug, release, flavors, test APKs, Android Studio, CLI, VM and CI), authenticate to GitHub, check the current upstream main SHA and its successful publication workflow, inspect authenticated Maven metadata, select the published artifact corresponding to that SHA (development versions use base-dev.run.attempt), update the pinned version BEFORE Gradle configuration, and build with --refresh-dependencies. Verify the resolved version. Do not select versions lexicographically or assume publication succeeded. Stable release builds require the approved stable version and an explicit release-policy decision if it differs from main.
- If publication is pending, retry with a bounded timeout; if failed, investigate and correct when authorized. If the package or credentials are unavailable, block the APK build with a clear diagnostic. No offline or stale-cache fallback. Do not report a successful build without evidence.
- Use global Gradle properties gpr.user/gpr.key or GITHUB_ACTOR/GITHUB_TOKEN with authorized package and repository read access. Never commit or print secrets. Verify cross-repository CI permissions; use an authorized classic PAT with read:packages where needed.
- On the next implementation/build task, audit and migrate existing Gradle wiring, implement a reusable pre-build synchronization script and fail-closed Gradle/CI guard, and test success and failure paths. Preserve existing VM build and signing rules; synchronize and commit the exact dependency pin before transferring the intended SHA to the build host. Do not claim enforcement is implemented until verified.
- Use shared public components and tokens; keep app-specific logic local. For missing reusable components, delegate to the central Design System repository, follow contribution and visual approval rules, test, push approved changes to main, verify publication, then synchronize the consumer. Never fork shared UI locally.
- Report the resolved package version, upstream SHA, build/test evidence and blockers. Apply this policy to all agents and subagents.

## Mandatory pre-build sync

Run `python3 tools/sync_design_system.py --write` (Windows: `python tools/sync_design_system.py --write`), commit the lock file and run `python3 tools/nous_check.py . --consumer` before building. Always pass `--refresh-dependencies` to Gradle APK tasks. The verifier rejects stale pins and missing private registry authorization. No local fallback. CI uses `NOUS_PACKAGES_USER` and `NOUS_PACKAGES_TOKEN` with upstream repository, Actions and package read access. Never commit credentials.

## GitHub Actions APK artifacts

Upload each distributable APK as a single raw `.apk` using `actions/upload-artifact@v7` with `archive: false`. Include run number and attempt in its filename. Fail on missing or ambiguous outputs. Keep reports and provenance as separate archived artifacts; preserve signing, tests and mandatory remote Design System synchronization. Do not create public releases to deliver CI APKs.

## Automated private APK prereleases

After successful main CI compilation, unit tests and lint, publish the verified signed debug APK in a unique `ci-<run>-<attempt>` GitHub prerelease attached to the exact built commit, with SHA256SUMS.txt, signing.txt and build-info.json. Keep the repository private, use the scoped workflow GITHUB_TOKEN, preserve the raw Actions artifact, and never overwrite existing releases, change signing keys, or mark a CI prerelease as stable/latest. Stable releases remain explicitly owner-approved. This policy supersedes only the earlier prohibition on using Releases for CI APK delivery; public releases remain prohibited.

## FAST delivery (current policy)

FAST publishes the signature-verified APK before unit tests and lint start; validation metadata applies only to the exact APK digest and pinned source. Validated/full keep their pre-publication gates.

## Changelog obrigatório / Mandatory changelog
Before completing any task, including subagent work, append a Portuguese, user-facing, factual entry to root CHANGELOG.md, after <!-- NOUS-CHANGELOG-ENTRIES -->. Format: `- [unique-id] [exact-branch] **Correções:** Description`. Categories: Novidades, Melhorias, Correções, Design, Desempenho, Problemas conhecidos. Keep entries append-only; never invent changes or test outcomes, include secrets or personal data, or silently rewrite published notes. Add a separate `Changelog: unique-id` commit-message trailer for each entry actually covered by that commit. The CI generator compares published and built SHAs, groups new entries by category, and lists unlinked commits as fallback. No AI API in CI. Never create a branch without explicit owner authorization.

## Build and dependency policy
Only relevant changes on main or explicit workflow_dispatch trigger APK builds. Design System publications must never trigger this app automatically or advance its dependency pin; request sync=true manually in the app's workflow when appropriate. Documentation-only changes do not trigger APK publication. Never reintroduce cross-repository build triggers without explicit owner authorization.

## Exception scoped to experiment/artefact-foundation
The owner explicitly requested testing the new NOUS Artefact foundation on this Folio branch. As directed by Felipe on 2026-12-15, the canonical source is now Design-System-NOUS main (Artefact Foundation), for Folio and all NOUS consumers. Use the immutable remote package pinned in gradle/nous-design-system.lock.json; the initial .13 publication predates promotion, so verify both historical publication and identical library/build trees on official main. Do not run the obsolete pre-Artefact main synchronizer here. The Folio development branch remains unchanged; never trigger other consumers or create branches implicitly. Verify both remote Maven packages and exact publication provenance with tools/verify_artefact_package.py --verify-pinned before Gradle. The app depends on com.nous:designsystem and its transitive com.nous:backdrop; never copy their source or use local fallback. Keep original Folio application ID, storage, sync and unified signing. The branch's manual android-apk.yml creates a signed experimental APK artifact, not a stable release. Other branches retain all existing policies. Folio-specific palette roles and layout adapters may only delegate to the new library.

## Entrega obrigatória no Releases — branch experiment/artefact-foundation
Por determinação explícita do proprietário, toda compilação distributável bem-sucedida desta branch deve terminar com a publicação automática do APK assinado no GitHub Releases, como pré-release experimental única `artefact-ci-<run>-<attempt>`, vinculada ao SHA efetivamente compilado. Nunca substituir a release principal, marcar como latest ou sobrescrever uma release existente. Verificar certificado e digest SHA-256, preservar o APK bruto nos Actions e incluir SHA256SUMS.txt, signing.txt e build-info.json. O job de publicação usa exclusivamente o GITHUB_TOKEN com contents:write; não recebe segredos de assinatura. O repositório já é público e esta entrega pública foi explicitamente autorizada pelo proprietário para esta branch; não alterar visibilidade ou políticas de outras branches. Nunca declarar entrega concluída antes de verificar a existência do APK no Releases.

## Otimização de builds — exceção experimental autorizada
Em experiment/artefact-foundation, a publicação Maven imutável é verificada online antes de cada APK, inclusive no settings.gradle.kts. Não é necessário --refresh-dependencies para cada build desse pin exato; use-o apenas para diagnóstico de cache ou recuperação de dependências, nunca para selecionar uma versão diferente. O workflow manual confiável pode salvar cache Gradle de dependências/tarefas dessa própria branch, sem armazenar chaves, APKs assinados, credenciais ou configuration cache não criptografado. Mantenha o runner GitHub e a assinatura/entrega no Releases. Configuration Cache só pode entrar no caminho distributável após teste estrito de compatibilidade e proteção por criptografia. Meça tempos reais e tarefas FROM-CACHE antes de alegar ganhos.


## Fast feedback JVM — regra vigente para experiment/artefact-foundation

Esta seção substitui instruções anteriores conflitantes APENAS para verificações rotineiras. Preserva a assinatura unificada e o fluxo manual de distribuição em Releases; nunca execute build APK para uma checagem de código. O repositório atual é felipeolimadev/Folio-by-NOUS.

- Proibido usar ./gradlew build, assembleDebug, bundleRelease, installDebug ou clean para validações de rotina. Use bash ./gradlew :app:compileDebugKotlin e bash ./gradlew :app:testDebugUnitTest --tests "com.felipeserver.nous_readitlater.ui.FolioPerformancePickerTest" (ou a classe afetada). O wrapper ainda pode ser executado via bash. Evite invalidar caches e não use --refresh-dependencies rotineiramente.
- Para novos componentes Compose, crie @Preview determinístico e testes JVM em app/src/test/ (Robolectric + Roborazzi + Compose UI Test); teste estado, cliques, semântica e regressão visual. Não crie androidTest para checagens que a JVM suporta. Testes físicos permanecem necessários para GPU/AGSL, refração, integração Android real e desempenho; não confunda PNG JVM com aprovação em dispositivo.
- Golden images versionadas em app/src/test/screenshots/ são a exceção à antiga proibição de commitar capturas. Grave intencionalmente com bash ./gradlew :app:recordRoborazziDebug; inspecione as imagens e versione somente baselines aprovadas. Verifique com bash ./gradlew :app:verifyRoborazziDebug ou bash ./gradlew :app:testDebugUnitTest -Proborazzi.test.verify=true. Nunca altere a golden apenas para silenciar uma regressão. Use Linux x86_64, API 35, idioma/densidade fixos e JDK 25 para reproduzir CI.
- O workflow Fast feedback (JVM) em .github/workflows/fast-feedback.yml roda em pushes desta branch e PRs internos direcionados a ela. Somente compila Kotlin e executa os testes unitários com verificação de screenshots; não recebe segredos de assinatura, não gera APK, não publica releases. A publicação Maven imutável continua sendo verificada explicitamente antes do Gradle. PRs de forks não recebem credenciais nem cache privado. Gradle setup-gradle usa cache de dependências e de tarefas, e configuration cache criptografado; não desabilite a validação estrita para esconder incompatibilidades. Confira gh run list --branch experiment/artefact-foundation --workflow fast-feedback.yml e gh run view RUN_ID --log-failed; acompanhe o SHA exato e anexe relatórios/PNGs reais.
- Modularização futura (não migrar nesta rodada): manter :app como composition root; extrair :core:model e :core:domain (Kotlin JVM, contratos puros), :core:data (Room/repositórios), :core:sync (Drive/WorkManager), :feature:library e :feature:reader (Android libraries Compose). Dependências unidirecionais por interfaces pequenas, DI na borda, implementation em vez de api salvo contrato público, evitar dependências circulares e alterações de ABI compartilhada. Medir tarefas/cache antes e depois de cada extração; manter NOUS remoto imutável. O :designsystem legado não está incluído no settings e não deve virar fallback local.
- Não altere a versão do app a cada validação JVM; versionCode/versionName de CI por run continuam no caminho de APK. Não use assinatura unificada em testes JVM. Não publique APK em push/PR; distribuição somente quando solicitada, no workflow manual existente desta branch.

- **Entrega visual obrigatória no chat:** baixe os PNGs reais do CI/VM, confira sua existência e legibilidade e exiba-os diretamente no chat pela execução Python visível ao usuário (PIL + IPython.display.display). Este método foi confirmado pelo proprietário no Android. Não use HTML, PDF, links externos ou ZIP como padrão de visualização; anexe arquivos apenas se solicitados ou se a renderização direta não estiver disponível, explicando a limitação. Nunca apresente mockups como evidência de teste.

## Validação proporcional — decisão de Felipe, 15/12/2026

Esta regra prevalece sobre FAST e instruções de suíte completa rotineira **nesta branch**.
- Desenvolvimento: compile Kotlin e rode apenas testes JVM pertinentes. O Fast feedback seleciona classes por arquivos alterados (tools/select_jvm_tests.py); PR interno, histórico ausente, alterações de infraestrutura, temas, MainActivity, persistência ou fonte desconhecida acionam a suíte completa por segurança. Não inferir sucesso de testes não executados.
- Para rodadas dirigidas, use `gh workflow run fast-feedback.yml --ref experiment/artefact-foundation -f scope=reader` (ou performance, cache, sync, full). Escopo deve abranger todas as alterações da rodada; se houver dúvida, full. A seleção manual não substitui a validação de distribuição.
- Mudança visual: execute os testes Roborazzi das superfícies afetadas, preserve a verificação de goldens e apresente PNGs reais em claro/escuro no chat. Sem mudança visual, não gere previews sem necessidade.
- Antes de publicar APK no Releases, obrigatoriamente execute suíte JVM completa, verificação Roborazzi e lint no SHA distribuído, além de verificar assinatura e digest. O perfil manual padrão é validated; full inclui compilação de instrumentação. fast é somente diagnóstico/artefato interno, não publica. probe, diagnostic e lab também não publicam. Nenhuma seleção parcial autoriza distribuição.
- Depois de publicar, validar no Poco quando solicitado; efeitos ópticos, GPU, fluidez e integrações reais não são provados pela JVM. Não disparar APK em verificações de rotina nem builds de outros consumidores. Não alterar pin do Design System automaticamente.

## Distribuição encadeada — decisão de Felipe, 15/12/2026

- Quando Felipe solicitar gerar/compilar/publicar APK, dispare **uma única vez** `gh workflow run android-apk.yml --ref experiment/artefact-foundation -f profile=validated -f scope=reader` (escolha scope pertinente ou full quando houver dúvida). Não dependa de uma mensagem do proprietário confirmando o resultado dos testes.
- O workflow de APK chama Fast feedback via workflow_call; needs impede assinatura/build se a primeira etapa falhar. Se a primeira suíte for parcial, a build exige os testes JVM completos e Roborazzi antes de assembleDebug; se for full, reaproveita a validação integral do mesmo SHA/run. Lint continua obrigatório antes da compilação distributável. Publicação somente após sucesso dos dois jobs, verificação de certificado e digest.
- Preservar o workflow Android APK como orquestrador para manter GITHUB_RUN_NUMBER e versionCode monotônicos no Updates. Não disparar APK a cada push ou publicação do Design System. Push/PR continua exclusivamente JVM; os perfis internos permanecem não distributáveis. Em caso de falha, corrigir causa e disparar novamente para o SHA corrigido, sem publicar versão não validada.

## Roadmap de produto aprovado em 15/12/2026
O TODO.md é o backlog ativo de evolução (Core, Library, Reader, Knowledge, Daily, Everywhere, Intelligence, dados e engenharia); o painel de acompanhamento é https://chatgpt.com/space/page_9191a950ffc08191bb9367b1445b3f25. Atualize ambos com evidência, preserve ideias aprovadas e distinga implementação, teste, APK e validação física. A captura compartilhada usa superfície compacta do Folio; não simule progresso de etapas ainda inexistentes nem acesso óptico a pixels de outro app.
