# Roadmap — segunda migração Material 3 Expressive

Escopo revisado por Felipe em 18/12/2026: manter a composição e as interações originais do Folio e substituir somente componentes por equivalentes oficiais Material 3 Expressive. Release 26 (`5517bb0`) é o último APK validado por JVM/lint e publicado, com regressão Android aprovada no CI (run 50353899042). O leitor está aprovado visualmente e limpo de legado Haze/glass/Artefact.

| Ordem | ID | Entrega | Estado | Critérios |
|---|---|---|---|---|
| P0 | ME-01 | Fundação: FolioMaterialTheme, ReaderColorTokens e MaterialComponents | **Concluído e publicado em `material-17-1`; regressão Android pendente** | Cores dinâmicas e fallback semântico, contraste AA, tema sépia isolado, shapes/typography oficiais; 460/460 testes, lintRelease aprovado e 77 previews geradas |
| P0 | ME-02 | Scaffold, barras e navegação | **Publicado em `material-22-1` e aprovado em smoke físico; regressão Android pendente de CI** | Dock flutuante Material, cabeçalho compacto, busca full-screen acionada pelo dock, Back/IME, morphing para leitor e teste 200%/320dp |
| P1 | ME-03 | Biblioteca | **Publicado em `material-22-1` e aprovado em smoke físico; verificar último item sob o dock** | Card Material, miniatura à direita, filtros/ordenação em uma linha, agrupamento e ações originais |
| P1 | ME-04 | Leitor | **Concluído e publicado em `material-26-1` (CI aprovado: compile/teste/lint/previews/regressão Android)** | Limpeza de legado sem alterar aparência/interações, correção do separador Markdown, validação |
| P1 | ME-05 | Tipografia e seleção | Pendente de validação; não redesenhar sem autorização | Manter aparência e comportamento; corrigir bugs, acessibilidade e componentes não oficiais se encontrados |
| P1 | ME-06 | Notas e Arquivo | Cabeçalho próprio, lista/vazios, busca, restauração, exclusão acessível |
| P1 | ME-07 | Ajustes e operação | ListItem agrupado, status de fila/offline/Drive, backup, sobre e licenças; OAuth indisponível explícito |
| P1 | ME-08 | Captura, adicionar link e organização | Sheets compactas/roláveis, formulário IME, fila e confirmação transitória, seleção clara |
| P2 | ME-09 | Motion e responsividade | MotionScheme, interrupção e reduce motion, Back, IME, dispositivos compactos/largos |
| P0 contínuo | ME-10 | Validação e distribuição | **Regressão Android aprovada no CI (run 50353899042, release `material-26-1` publicada)** | Roborazzi HTML, testes JVM/Android, lint, assinatura, smoke test no POCO e release |

## Débitos técnicos independentes do redesign
- Verificar OAuth com cliente Android + Web OAuth próprios e conta de teste. No POCO a conexão apareceu indisponível.
- Validar regressão Android ICU e migrações/upgrades reais; não inferir sucesso de JVM.
- Validar captura/backup/restore/sync em duas instalações e mídia offline após reinício; proteger estado e formatos.
- Validar seleção de texto, narração, gestos e animações; não alegar melhoria de performance sem medida.
- CI de publicação: preservar galeria, assinatura, hashes; HTTP 403 requer diagnóstico de permissões/recuperação do artefato validado, não recompilação arbitrária.

## Execução
Realizar em etapas coerentes, preservar concorrência e main. Em cada etapa: leitura do código, preview antes/depois, testes, revisão física quando possível, changelog e release somente de APK validado. Documentação de referência não é fila paralela; este arquivo é a fonte de prioridade. Contratos técnicos em docs/CORE-RELIABILITY.md e docs/DRIVE-SYNC.md.


> Revisão normativa de 18/12/2026. [Documento anterior no histórico Git](https://github.com/felipeolimadev/material-expressive/blob/1c91de510b1aee8b2e891de73aefbda6568a9418/TODO.md). As propostas anteriores não são instruções ativas.
