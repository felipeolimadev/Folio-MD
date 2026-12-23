# Folio - MD — instruções permanentes

## Missão
Edição Android independente do Folio, dedicada à leitura editorial e à linguagem oficial Google Material 3 Expressive. A auditoria física de 18/12/2026 orienta a segunda migração: preservar composição, identidade funcional e interações do Folio original, substituindo componentes por equivalentes oficiais Material 3 Expressive. A aprovação do leitor pelo proprietário impede redesign visual sem solicitação expressa. Leia [DESIGN](docs/DESIGN.md), [TELAS](docs/SCREEN-SPEC.md), [MOVIMENTO](docs/MOTION.md), [VALIDAÇÃO](docs/VALIDATION.md) e [TODO](TODO.md) antes de editar UI.

## Continuidade obrigatória entre agentes

- Antes de qualquer trabalho, leia [CONTEXTO-MESTRE.md](CONTEXTO-MESTRE.md) e confirme HEAD, releases e CI atuais. Esse arquivo é a memória operacional compartilhada do projeto e indica exatamente onde retomar.
- Ao concluir uma etapa, interromper a sessão ou transferir trabalho, atualize o Contexto Mestre: resumo de retomada, SHA de código, roadmap, decisões, commits, evidências, testes, bloqueios e próxima ação concreta. Preserve o histórico e diferencie implementação de validação.
- Não exigir um handoff separado nem perguntar novamente informações já registradas. Não deixar estado crítico apenas no chat ou em checkout temporário. Mudança exclusivamente documental não dispara build.

## Regras obrigatórias
- Diretriz revisada por Felipe em 18/12/2026: a Biblioteca deve conservar o cabeçalho compacto, dock flutuante e cards editoriais originais; não trocar por um layout convencional só por ser Material. O leitor atual está visualmente aprovado. Corrigir bugs, acessibilidade e dependências legadas sem descaracterizar a interface. A busca oficial full-screen já validada é preservada, acionada pelo dock.
- **Repriorização expressa de Felipe, 18/12/2026:** antes de ME-06/07/08, concluir uma rodada de acabamento visual e animações (ME-09 promovida a prioridade imediata). Restaurar a paleta oliva original do Folio; cores dinâmicas do papel de parede não podem substituir a identidade do produto por padrão. Corrigir incoerências visuais de telas e estados, sem redesenhar a composição aprovada do leitor.
- Trabalhar exclusivamente em `felipeolimadev/Folio-MD`, branch `main`; não criar branches sem autorização expressa. Não tocar no upstream `felipeolimadev/Folio-by-NOUS` (baseline b222a498c0400b359de5742577b0a4f141d586e8), releases, assinatura, dados ou credenciais dele. Preservar trabalho concorrente; reler HEAD antes de publicar.
- Application ID `com.felipeolimadev.folio.materialexpressive`; namespace legado não implica dependência visual. Não alterar contratos persistidos, IDs, dados ou pacote por estética.
- UI baseada em AndroidX Jetpack Compose e Material 3 Expressive oficial. Composições próprias com layouts Foundation são permitidas; não recriar componente existente, importar NOUS DS, Artefact, Haze ou renderer UI externo, nem usar shaders decorativos avulsos. Exceção autorizada por Felipe em 23/12/2026: **MaterialGlass** (github.com/Rahkeen/MaterialGlass, MIT) — biblioteca de vidro com AGSL RuntimeShader —, cujo código pode ser incorporado ao projeto para componentes de vidro; seu uso é opt-in por componente/tela e não substitui nem redesenha a identidade Material 3 Expressive já aprovada. Klead, JetBrains Markdown, Coil, Room e demais bibliotecas não-UI permanecem.
- Usar papéis semânticos de MaterialTheme e componentes oficiais na versão resolvida; conferir assinaturas antes de adotar APIs experimentais. A paleta de marca oliva original é normativa e está definida em docs/DESIGN.md; dynamic color deve permanecer opt-in, nunca padrão. Não hardcodar cores, sombras, raios ou animações por tela. Separar tema de leitura (incluindo sépia) do tema do aplicativo.
- Não regressar captura, fila, favoritos, coleções, tags, notas/destaques, restauração de scroll/maior progresso, índice, links, TTS, mídia, backup e sync. Não resetar banco, remover autorização, modificar formatos, nem maquiar falhas para deixar preview bonito.
- Priorizar hierarquia, cor tonal, densidade, legibilidade, contraste, acessibilidade, insets, IME e estado real; UI responsiva em 320dp e fonte 200%. Toda ação deve ter semântica e feedback; respeitar redução de movimento.
- Produzir previews reais claro/escuro (Roborazzi + HTML), testar JVM, regressão Android instrumentada, lint e APK assinado. Instalar/testar no POCO quando disponível; evidência de JVM não substitui execução Android. Não afirmar que uma proposta foi implementada.
- Alterações de código: publicar APK validado em Releases, com SHA256, assinatura e galeria quando gerada. Não disparar build por documentação pura. Atualizar changelog em português conforme [RELEASE-CHANGELOG](docs/RELEASE-CHANGELOG.md). Nunca comitar segredos.

## Autoridade
Código e testes demonstram o estado atual; DESIGN, SCREEN-SPEC, MOTION, VALIDATION e TODO definem o estado desejado. Documentos em Reference são índices reescritos, não autorização para reativar backend/ extensão antigos. Contratos técnicos: CORE-RELIABILITY, DRIVE-SYNC e MATERIAL-SIGNING. Histórico anterior acessível via Git, não fonte de regras de design.


> Revisão normativa de 18/12/2026. [Documento anterior no histórico Git](https://github.com/felipeolimadev/Folio-MD/blob/1c91de510b1aee8b2e891de73aefbda6568a9418/AGENTS.md). As propostas anteriores não são instruções ativas.
