# Roadmap — segunda migração Material 3 Expressive

Escopo revisado por Felipe em 18/12/2026: manter a composição e as interações originais do Folio e substituir somente componentes por equivalentes oficiais Material 3 Expressive. Release 44 (`material-44-1`, commit `ae0e8e0`) é o APK mais recente publicado e validado por CI. ME-04 e ME-05 concluídos. Nova prioridade expressa do proprietário: executar ME-09 (acabamento visual e animações) antes de ME-06/07/08, restaurando a paleta oliva original. O build atual é offline-only porque `MATERIAL_GOOGLE_WEB_CLIENT_ID` não está configurado.

| Ordem | ID | Entrega | Estado | Critérios |
|---|---|---|---|---|
| P0 | ME-01 | Fundação: FolioMaterialTheme, ReaderColorTokens e MaterialComponents | **Concluído; regressão Android aprovada no CI API 35** | Paleta oliva original, papéis semânticos, contraste AA, tema sépia isolado, shapes/typography oficiais; 460/460 testes, lintRelease aprovado e 77 previews geradas |
| P0 | ME-02 | Scaffold, barras e navegação | **Publicado; smoke físico da Release 22 aprovado para fluxos principais; regressão Android aprovada no CI API 35** | Dock flutuante Material, cabeçalho compacto, busca full-screen acionada pelo dock, Back/IME, morphing para leitor e teste 200%/320dp |
| P1 | ME-03 | Biblioteca | **Publicado; smoke físico da Release 22 aprovado parcialmente; acesso integral ao último item sob o dock ainda requer confirmação na revisão atual** | Card Material, miniatura à direita, filtros/ordenação em uma linha, agrupamento e ações originais |
| P1 | ME-04 | Leitor | **Concluído e publicado em `material-37-1`** | Preservar aparência/interações; fallback de separadores em parágrafos/blockquotes; escapes, code spans e blocos de código literais; testes de renderização claro/escuro |
| P1 | ME-05 | Tipografia e seleção | **Concluído e publicado em `material-37-1`** | Rótulos verdadeiros Com serifa/Sem serifa; wrap em 320dp/200%; estado selecionado; regressão do dock de seleção e ações de nota/destaque/cópia |
| P0 | ME-09 | Acabamento visual, animações e responsividade | **Prioridade atual — implementação e CI aprovados na Release 44; revisão física ainda pendente**: paleta oliva original em claro/escuro, vazios editoriais, dock com seleção/altura corretas e fade de conteúdo, cards da Biblioteca mais compactos, bottom sheets wrap-content, superfícies e hierarquia consistentes, correções visuais por tela, MotionScheme/FolioMotion unificados, interrupção e reduce motion, Back, IME, dispositivos compactos/largos |
| P1 | ME-09V | Vidro seletivo com Vitro | **Em andamento** — dependência `io.github.itshedimisawi:vitro:0.1.0` (Apache-2.0) e integração opt-in em `ReaderFloatingNavigationBar` e `ReaderToolbarActionGroup` com fallback Material; ver `docs/VITRO-INTEGRATION.md` |
| P1 | ME-06 | Notas e Arquivo | **Adiada até concluir ME-09 — auditoria concluída; implementação pendente** | Cabeçalho próprio por destino; busca no Arquivo; vazios distintos para coleção vazia/sem resultados; manter restauração, confirmação e ações acessíveis |
| P1 | ME-07 | Ajustes e operação | **Adiada até concluir ME-09** — ListItem agrupado, status de fila/offline/Drive, backup, sobre e licenças; OAuth indisponível explícito |
| P1 | ME-08 | Captura, adicionar link e organização | **Adiada até concluir ME-09** — Sheets compactas/roláveis, formulário IME, fila e confirmação transitória, seleção clara |
| P0 contínuo | ME-10 | Validação e distribuição | **CI `50814568124`: validate + android-regression + publish aprovados; Release `material-44-1` publicada** | Roborazzi HTML, testes JVM/Android, lint, assinatura, smoke test físico no POCO quando o dispositivo estiver conectado e release |

## Débitos técnicos independentes do redesign
- Verificar OAuth com cliente Android + Web OAuth próprios e conta de teste. No POCO a conexão apareceu indisponível.
- Validar regressão Android ICU e migrações/upgrades reais; não inferir sucesso de JVM.
- Validar captura/backup/restore/sync em duas instalações e mídia offline após reinício; proteger estado e formatos.
- Validar seleção de texto, narração, gestos e animações; não alegar melhoria de performance sem medida.
- CI de publicação: preservar galeria, assinatura, hashes; HTTP 403 requer diagnóstico de permissões/recuperação do artefato validado, não recompilação arbitrária.

## Execução
Realizar em etapas coerentes, preservar concorrência e main. Em cada etapa: leitura do código, preview antes/depois, testes, revisão física quando possível, changelog e release somente de APK validado. Documentação de referência não é fila paralela; este arquivo é a fonte de prioridade. Contratos técnicos em docs/CORE-RELIABILITY.md e docs/DRIVE-SYNC.md.


> Revisão normativa de 18/12/2026. [Documento anterior no histórico Git](https://github.com/felipeolimadev/material-expressive/blob/1c91de510b1aee8b2e891de73aefbda6568a9418/TODO.md). As propostas anteriores não são instruções ativas.


## Checkpoint histórico 18/12/2026 — Release 37

- Main: `a491191f7ec19368cf4b70820ffa807d469cd2a7`.
- CI: [50360584518](https://github.com/felipeolimadev/Folio-MD/actions/runs/50360584518), jobs `validate`, `android-regression` e `publish` aprovados.
- Release: [material-37-1](https://github.com/felipeolimadev/Folio-MD/releases/tag/material-37-1); APK assinado, galeria HTML/Roborazzi, signing.txt e SHA256SUMS publicados.
- APK `1.0.19-ci.37.1`, versionCode `37001`, package `com.felipeolimadev.folio.materialexpressive`; SHA-256 `1d43ddcbf1de711646c5a72e2e61a68af9338748803632a3ec12eacf13e711dc`.
- Assinatura v2 confirmada; certificate SHA-1 `1dba0d71f2a48fb747a7a1821e0d383181296994` (compatível com as releases anteriores do fork).
- Limitação: `MATERIAL_GOOGLE_WEB_CLIENT_ID` ausente; esta release funciona offline, sem login/sync Google Drive. Smoke físico não executado nesta sessão por indisponibilidade do conector POCO.
- Próxima ação: concluir ME-09 em `main`: restaurar paleta oliva, revisar telas/estados em claro/escuro, consolidar transições e redução de movimento; só depois retomar ME-06.


## Checkpoint 23/12/2026 — Release 44 / ME-09

- Main / source validado: `ae0e8e047856c674330fd07c098763a2ba76847c`; código funcional ME-09 mais recente inclui `9aa59503` (fade do dock reforçado para 56dp/92%).
- CI [50814568124](https://github.com/felipeolimadev/Folio-MD/actions/runs/50814568124): `validate`, `android-regression` e `publish` concluídos com sucesso. A regressão ICU instrumentada passou no emulador API 35; validate passou compilação, testes, Roborazzi/previews, galeria HTML, lintRelease e APK assinado.
- Release [material-44-1](https://github.com/felipeolimadev/Folio-MD/releases/tag/material-44-1) publicada em 21/12/2026, originada do commit acima. Assets: APK assinado (12.325.798 bytes), galeria `Material-Expressive-Previews.zip` (1.194.759 bytes), signing.txt e SHA256SUMS.
- APK SHA-256: `99737e970aba1cc8dab94e8efad4152bdd2af601503a49e493519ece6a1ad678`.
- ME-09 implementado no código: paleta oliva estática, FolioMotion, empty states, dock compacto/seleção explícita/fade, cards mais densos e bottom sheets wrap-content. O commit funcional mais recente do fade passou no CI da Release 44.
- Smoke físico pós-Release 44 não executado: as chamadas ao conector Poco X8 Pro falharam internamente nesta sessão antes de retornar estado do aparelho. Não instalar, limpar dados ou declarar aprovação física sem nova conexão e verificação da versão instalada.
- Bloqueios remanescentes ME-09: comparar previews atuais em claro/escuro; smoke físico da Release 44 incluindo lista/dock, busca/IME/Back, Notas/Arquivo, ajustes, leitor, movimento e escala de animação zero. Roborazzi/CI não substituem essa revisão física.
- Google Drive segue offline-only: `MATERIAL_GOOGLE_WEB_CLIENT_ID` ausente; configuração OAuth requer credenciais próprias e teste de login real.
- Próxima ação: assim que o POCO estiver acessível, instalar Release 44 como atualização (sem desinstalar nem limpar dados), executar matriz física e fechar ME-09 apenas com evidência. Depois retomar ME-06; ME-07/08 continuam adiadas.


### Inspeção amostral das previews da Release 44 (23/12/2026)

- Artefato `material-validation` do CI 50814568124 baixado e inspecionado localmente; galeria contém 91 PNGs.
- Conferidas imagens reais Roborazzi `library-destination-light/dark`, `notes-empty-dark`, `archive-empty-dark`, `dock-morph-navigation-light`, `dock-morph-transition-light` e `material-foundation-light`.
- A paleta oliva e a hierarquia editorial aparecem consistentes nas variantes claras/escuras; estados vazios de Notas/Arquivo têm conteúdo e contraste legíveis. O dock e o fade são visíveis nas capturas estáticas.
- A captura da Biblioteca mostra um card parcialmente sob a área do dock no estado inicial; as duas listas usam `contentPadding.bottom = 128dp`, mas o alcance completo do último artigo continua sem confirmação física. Previews não demonstram a trajetória animada nem jank.
