# Roadmap — segunda migração Material 3 Expressive

Escopo revisado por Felipe em 18/12/2026: manter a composição e as interações originais do Folio e substituir somente componentes por equivalentes oficiais Material 3 Expressive. Release 37 (`material-37-1`, commit `a491191`) é o APK mais recente publicado e validado por CI. ME-04 e ME-05 concluídos. Nova prioridade expressa do proprietário: executar ME-09 (acabamento visual e animações) antes de ME-06/07/08, restaurando a paleta oliva original. O build atual é offline-only porque `MATERIAL_GOOGLE_WEB_CLIENT_ID` não está configurado.

| Ordem | ID | Entrega | Estado | Critérios |
|---|---|---|---|---|
| P0 | ME-01 | Fundação: FolioMaterialTheme, ReaderColorTokens e MaterialComponents | **Concluído e publicado em `material-17-1`; regressão Android pendente** | Paleta oliva original, papéis semânticos, contraste AA, tema sépia isolado, shapes/typography oficiais; 460/460 testes, lintRelease aprovado e 77 previews geradas |
| P0 | ME-02 | Scaffold, barras e navegação | **Publicado em `material-22-1` e aprovado em smoke físico; regressão Android pendente de CI** | Dock flutuante Material, cabeçalho compacto, busca full-screen acionada pelo dock, Back/IME, morphing para leitor e teste 200%/320dp |
| P1 | ME-03 | Biblioteca | **Publicado em `material-22-1` e aprovado em smoke físico; verificar último item sob o dock** | Card Material, miniatura à direita, filtros/ordenação em uma linha, agrupamento e ações originais |
| P1 | ME-04 | Leitor | **Concluído e publicado em `material-37-1`** | Preservar aparência/interações; fallback de separadores em parágrafos/blockquotes; escapes, code spans e blocos de código literais; testes de renderização claro/escuro |
| P1 | ME-05 | Tipografia e seleção | **Concluído e publicado em `material-37-1`** | Rótulos verdadeiros Com serifa/Sem serifa; wrap em 320dp/200%; estado selecionado; regressão do dock de seleção e ações de nota/destaque/cópia |
| P0 | ME-09 | Acabamento visual, animações e responsividade | **Prioridade atual — em andamento**: paleta oliva original em claro/escuro, vazios editoriais, dock com seleção/altura corretas e fade de conteúdo, cards da Biblioteca mais compactos, bottom sheets wrap-content, superfícies e hierarquia consistentes, correções visuais por tela, MotionScheme/FolioMotion unificados, interrupção e reduce motion, Back, IME, dispositivos compactos/largos |
| P1 | ME-06 | Notas e Arquivo | **Adiada até concluir ME-09 — auditoria concluída; implementação pendente** | Cabeçalho próprio por destino; busca no Arquivo; vazios distintos para coleção vazia/sem resultados; manter restauração, confirmação e ações acessíveis |
| P1 | ME-07 | Ajustes e operação | **Adiada até concluir ME-09** — ListItem agrupado, status de fila/offline/Drive, backup, sobre e licenças; OAuth indisponível explícito |
| P1 | ME-08 | Captura, adicionar link e organização | **Adiada até concluir ME-09** — Sheets compactas/roláveis, formulário IME, fila e confirmação transitória, seleção clara |
| P0 contínuo | ME-10 | Validação e distribuição | **CI `50360584518`: validate + android-regression + publish aprovados; Release `material-37-1` publicada** | Roborazzi HTML, testes JVM/Android, lint, assinatura, smoke test físico no POCO quando o dispositivo estiver conectado e release |

## Débitos técnicos independentes do redesign
- Verificar OAuth com cliente Android + Web OAuth próprios e conta de teste. No POCO a conexão apareceu indisponível.
- Validar regressão Android ICU e migrações/upgrades reais; não inferir sucesso de JVM.
- Validar captura/backup/restore/sync em duas instalações e mídia offline após reinício; proteger estado e formatos.
- Validar seleção de texto, narração, gestos e animações; não alegar melhoria de performance sem medida.
- CI de publicação: preservar galeria, assinatura, hashes; HTTP 403 requer diagnóstico de permissões/recuperação do artefato validado, não recompilação arbitrária.

## Execução
Realizar em etapas coerentes, preservar concorrência e main. Em cada etapa: leitura do código, preview antes/depois, testes, revisão física quando possível, changelog e release somente de APK validado. Documentação de referência não é fila paralela; este arquivo é a fonte de prioridade. Contratos técnicos em docs/CORE-RELIABILITY.md e docs/DRIVE-SYNC.md.


> Revisão normativa de 18/12/2026. [Documento anterior no histórico Git](https://github.com/felipeolimadev/material-expressive/blob/1c91de510b1aee8b2e891de73aefbda6568a9418/TODO.md). As propostas anteriores não são instruções ativas.


## Checkpoint 18/12/2026 — Release 37

- Main: `a491191f7ec19368cf4b70820ffa807d469cd2a7`.
- CI: [50360584518](https://github.com/felipeolimadev/Folio-MD/actions/runs/50360584518), jobs `validate`, `android-regression` e `publish` aprovados.
- Release: [material-37-1](https://github.com/felipeolimadev/Folio-MD/releases/tag/material-37-1); APK assinado, galeria HTML/Roborazzi, signing.txt e SHA256SUMS publicados.
- APK `1.0.19-ci.37.1`, versionCode `37001`, package `com.felipeolimadev.folio.materialexpressive`; SHA-256 `1d43ddcbf1de711646c5a72e2e61a68af9338748803632a3ec12eacf13e711dc`.
- Assinatura v2 confirmada; certificate SHA-1 `1dba0d71f2a48fb747a7a1821e0d383181296994` (compatível com as releases anteriores do fork).
- Limitação: `MATERIAL_GOOGLE_WEB_CLIENT_ID` ausente; esta release funciona offline, sem login/sync Google Drive. Smoke físico não executado nesta sessão por indisponibilidade do conector POCO.
- Próxima ação: concluir ME-09 em `main`: restaurar paleta oliva, revisar telas/estados em claro/escuro, consolidar transições e redução de movimento; só depois retomar ME-06.
