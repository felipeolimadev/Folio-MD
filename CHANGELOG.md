# Changelog

Registro contínuo de alterações. Entradas novas devem indicar a branch exata e possuir ID único.

<!-- NOUS-CHANGELOG-ENTRIES -->
- [hybrid-changelog-v1] [main] **Melhorias:** O histórico de mudanças combina notas registradas pelos agentes e commits não documentados, organizado por categoria na release e no Updates.
- [manual-consumer-sync-v1] [main] **Melhorias:** A publicação do Design System não dispara mais builds nem atualiza automaticamente a dependência; compilações automáticas ficam restritas a alterações relevantes do aplicativo.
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
