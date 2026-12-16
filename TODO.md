# Folio — roadmap de produto

**Branch única de desenvolvimento: main.**

**Visão:** biblioteca pessoal de conhecimento, local-first, editorial e imersiva. Capturar → Organizar → Ler → Aprender → Redescobrir. Ideias aprovadas por Felipe em 15/12/2026; aprovação do roadmap não equivale a implementação ou validação física. Este documento é o backlog ativo; Reference/ permanece histórico. Preservar dados, assinatura e NOUS Design System remoto.

## P0 — Folio Core
- [x] Captura Android de links/texto e entrada manual; Klead como extrator atual; Markdown persistido, snapshots HTML, retry limitado, transação atômica e deduplicação exata local.
- [ ] P0.1 Share Capture Sheet: superfície flutuante compacta, estados recebendo/processando/salvo/erro; metadados reais quando disponíveis; morph de confirmação para cápsula; sucesso transitório com abertura opcional ao toque; erro com Fechar e retry seguro. Sem inventar progresso, miniaturas ou disponibilidade integral offline. Implementação inicial b89f1ff; CI e APK 126.1 aprovados/publicados na antiga branch; validação física no app de origem pendente. R1/R2 main: sucesso compacto imediato, orçamento de 2s ajustado à acessibilidade e contado apenas em primeiro plano; gate de encerramento e observadores por captura. CI R1 49801065623 tentativa 2 aprovado: 58/58 testes (4/4 captura), seis previews claros/escuros inspecionados (artifact 17001241941). R2 49801978950 tentativa 2 e R3 49803831641 aprovados: 59/59 testes, 5/5 captura em ambos. Seis previews R3 inspecionados; processamento/erro idênticos à R1, cápsula com mesma geometria e toque integral validado. R4 b3cdd34 aprovado (CI 49806541527, 64/64 JVM, 10/10 captura). Coordenação Hub #10; Motion Feedback Hub #11 entregue em .50 (d8b47ab, publicação 49826267953 SUCCESS, review 49822275244). Felipe autorizou integração e APK. Pin candidato .50 e beam/wave compartilhados, evento único retido, preserva timer RESUMED/queued e tema editorial; POM direto HTTP401, gate de CI obrigatório. NousTransientFeedback ainda incompatível com lifecycle externo e queued auto-dismiss, ajuste solicitado #27; não duplicar timer. CI e distribuição pendentes.
- [ ] P0.2 Fila durável: captura offline, persistência antes de I/O, retomada após morte do processo/reboot, retry/cancelamento/status por item e captura em lote; conectar estados reais de download, extração, gravação e fila à UI. Fase 1 (Hub #15): journal Room v6 com migração aditiva 5→6, lease por tentativa, resultado atômico com artigo/outbox, retry/cancelamento e remoção de payload no sucesso/cancelamento. Limite explícito de 512 KiB UTF-8 por item (não altera captura direta). CI 49809842796 aprovado: 71/71 JVM, 7/7 fila (inclui migração 5→6 sobre esquema reconstruído, não backup real). Fase 2 (Hub #16): WorkManager único por ID, constraint de rede somente para links, recuperação na inicialização e periódica (15 min), backoff exponencial de 30s e até quatro tentativas de worker; Retry-After longo/data fica para retry manual, sem antecipar servidor. CI fase 2 49810964188 aprovado: 75/75 JVM, 4/4 scheduler. Fase 3 conecta o compartilhamento à fila com ID restaurável, espera até 3s após aceite persistido e cápsula neutra “Na fila de salvamento” por 2s acessíveis quando ainda não concluído. Retry mantém ID; texto acima de 512 KiB conserva captura direta sem truncamento. CI fase 3 49812393335 aprovado: 79/79 JVM, 14/14 card; previews queued claro/escuro inspecionados. Fase 4 (Hub #17): gerenciador em Ajustes, projeção paginada de pendências com falhas primeiro, retry e descarte confirmado; CI fase 4 49813304105 aprovado: 82/82; previews claro/escuro inspecionados, com quebra no botão e excesso de destaque no cancelamento. Fase 5 registra etapas reais de download/extração/persistência no journal, respeitando lease e recuperação; card e gerenciador observam os estados, botões revisados. CI fase 5 49814354451 aprovado: 85/85; previews confirmaram etapas e botão curto, mas ação secundária escura exigiu contraste explícito. Fase 6 (Hub #18): entrada manual reutiliza scheduler/resultado persistido, ID por entrada restaurável, retry no mesmo ID, mensagem distinta para fila e sucesso; corrige contraste do gerenciador. CI fase 6 49815555204 aprovado: 88/88, 3/3 entrada manual; contraste corrigido em previews reais. Fase 7 (Hub #19): aviso agregado opt-in, permissão explícita, canal discreto, apenas contagem, acesso a Ajustes > Salvamentos, cancelamento/atualização conforme falhas. CI fase 7 49817329693 aprovado: 91/91; previews dos avisos claro/escuro inspecionados. Fase 8: entrada manual multilinha, até 20 URLs/64 KiB por lote, validação integral antes do registro, deduplicação normalizada, IDs estáveis por lote e URL, inserção Room em uma transação e despacho individual recuperável. CI fase 8 49818575580 aprovado: 95/95; previews de formulário claro/escuro inspecionados. Fase 9: compartilhamento Android text/plain reconhece listas explícitas de URLs HTTP(S), valida o lote integralmente, reutiliza ID e journal atômico, confirma registro em cápsula neutra; prosa e link individual preservam fluxo anterior. CI fase 9 49820305351 aprovado: 98/98; previews da cápsula de lote claro/escuro inspecionados; ACTION_SEND_MULTIPLE e URLs misturadas a prosa não são lote automático. Validação física de permissões/notificações, mídia offline e reboot pendentes.
- [ ] P0.3 Fallback limitado para páginas JavaScript, tabelas, código, redirects e HTML malformado; não contornar autenticação/paywalls.
- [ ] P0.4 Offline completo: descobrir e baixar imagens/assets, limites, integridade, deduplicação, mapeamento local, limpeza, retry de faltantes, sincronização e indicador de completude; testar modo avião após reinício/cache eviction. Fase 1 (Hub #21): downloader candidato para imagens raster inline HTTPS públicas, DNS/redirects restritos, sem cookies/referrer, seis tentativas de até 4 MiB (24 MiB por rodada), validação MIME e dimensões, reutiliza SyncMediaStore e preserva cópias existentes. CI 49821482197 falhou na compilação por Dns não ser fun interface no OkHttp resolvido; fase 1b implementa Dns explicitamente, restringe redes especiais sem bloquear todo 192/8 e acrescenta teste de resposta DNS mista. CI 49822857862 aprovado: 104/104 JVM, 6/6 mídia. Fase 2 (Hub #24): Room v7 journal de mídia FK, registro atômico com novo artigo link, worker separado em rede não tarifada e recuperação startup/periódica; limite 256 MiB para novos downloads considerando arquivos existentes, sem apagar restaurações. Resultados elegíveis/parciais; CI pendente. Restam: worker, recuperação, política de armazenamento total, referências relativas/tituladas e outras mídias, outbox de mídia tardia, limpeza e indicador pendentes.
- [ ] P0.5 Robustez: duplicatas canônicas sem eliminar parâmetros significativos, escritas interrompidas, cancelamento, migrações, bibliotecas grandes, concorrência, recuperação de snapshots/órfãos e testes físicos.
- [ ] P0.6 Sync V2 e OAuth: validar estado atual da autenticação; dois dispositivos, conflitos, tombstones, upload/download interrompido, isolamento de conta, restauração de mídia, latência/memória. Não apagar dados para testar.

## P1 — Folio Library
- [ ] Favoritos persistentes por artigo e sincronizados.
- [ ] Coleções temáticas muitos-para-muitos; tags personalizadas e filtros combináveis.
- [ ] Coleções inteligentes: não lidos, curtos, favoritos, anotados, autores.
- [ ] Busca global de texto completo via SQLite FTS (artigos, notas, destaques), ranking, trechos e salto à ocorrência.
- [ ] Seleção múltipla e arquivar/excluir/organizar/exportar em lote; gestão de duplicatas.

## P1 — Folio Reader
- [x] Leitor virtualizado Compose MP, cache AST em memória/disco, tipografia básica, restauração de posição; índice, busca interna, tempo estimado, TTS e controles contextuais implementados.
- [ ] Modo imersivo com gesto de retorno dos controles; régua de leitura, marcadores em várias posições, presets de tipografia/margens/espaçamento e tema sépia.
- [ ] Imagens em tela cheia, zoom, compartilhamento/salvamento; links internos contextuais e notas de rodapé.
- [ ] Dicionário, tradução de seleção/artigo com original preservado, rolagem automática com velocidade ajustável.
- [ ] Narração: miniplayer persistente, acompanhamento do trecho, MediaSession e controles Android/background; validar recursos atuais de voz/velocidade/temporizador.

## P1 — Folio Knowledge
- [x] Destaques inline, notas Room/Sync V2, seleção contextual, remoção, biblioteca de anotações e swipe com confirmação implementados.
- [ ] Cores de destaque com significados personalizáveis, comentar sem perder destaque, tags de anotações, filtros artigo/data/cor/assunto.
- [ ] Âncoras resistentes a trechos repetidos/reprocessamento; manter citações e sincronização; exportar com autor, título e URL; cartões editoriais compartilháveis.
- [ ] Revisão periódica opcional e redescoberta de destaques esquecidos.

## P2 — Folio Daily
- [ ] Seleção editorial da própria biblioteca: leituras interrompidas, artigos esquecidos, destaque do dia e sugestões pelo tempo disponível.
- [ ] Sem competição, sequências obrigatórias ou notificações excessivas; preferências e lembretes opt-in; não reintroduzir card de continuar leitura na biblioteca sem aprovação.

## P2 — Folio Everywhere
- [ ] Extensão Chrome/Firefox para capturar no computador; importação Pocket e favoritos HTML, vários links; avaliar PDF/EPUB como formatos de entrada.
- [ ] Integração Orbit (salvar página), Lens (texto/OCR), Hub (leituras/coleções/destaques), Updates (distribuição). Sem builds cruzadas ou mudanças em outros repositórios sem autorização.

## P0/P1 — Propriedade e recuperação dos dados
- [ ] Backup ZIP independente do Drive, Markdown compatível com Obsidian, exportação de artigos e citações, backup criptografado opcional e restauração verificada com anotações.
- [ ] Controle de armazenamento, lixeira recuperável, diagnóstico transparente de sync; avaliar PDF/EPUB export; testar restore sem Drive.

## P3 — Folio Intelligence (após Core e Library)
- [ ] IA opcional: resumo, conceitos principais, perguntas fundamentadas e referenciadas no artigo, conexões entre ideias, busca semântica, tags/recomendações, tradução e explicação.
- [ ] Local-first quando viável; serviço externo apenas opcional, consentimento explícito, privacidade, original preservado.

## Engenharia e design transversal
- [ ] Otimizar superfícies opacas, estados de progresso/scroll, Markdown e integração Morphing sem duplicar o motor óptico. Refatoração do motor na main do Design System por agente separado; não avançar pin automaticamente.
- [ ] Decompor MainActivity gradualmente em telas, estado e ViewModels; acessibilidade, fontes ampliadas, layouts adaptativos, tablets/dobráveis, erros/vazios/loading, documentação atualizada.
- [ ] Testes proporcionais e previews reais claro/escuro; gate de distribuição completo (JVM, Roborazzi, lint, assinatura e digest) encadeado em Actions; validar fluidez física, offline e restauração antes de marcar como concluído.
- [ ] Sem backend Go/S3 desnecessário. Preservar arquitetura local-first, dados e ID do app.

**Ordem de execução:** correção Share Capture Sheet; confiabilidade de captura/offline; coleções/tags e busca; evolução de destaques; leitura imersiva; propriedade dos dados; Daily/Everywhere; Intelligence. Ajustar prioridade conforme dependências sem apagar itens aprovados.
