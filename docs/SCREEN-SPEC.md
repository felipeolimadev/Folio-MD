# Especificação visual por tela

**Estado desejado**, revisão 18/12/2026. Preservar o layout e as interações do Folio original; resolver bugs sem redesign não solicitado. O leitor da Release 20 está aprovado visualmente. Componentes citados são candidatos AndroidX oficiais; confirmar disponibilidade no catálogo Gradle.

| Destino | Composição | Estados e critérios |
|---|---|---|
| Biblioteca | Cabeçalho compacto Folio, contador, adicionar e Ajustes; filtros e ordenação em uma linha; Card Material com título à esquerda, miniatura à direita, origem/autor e status/tempo abaixo | Preservar agrupamento por data, gestos e ações, último item alcançável, contraste, sem clipping. |
| Navegação | Dock flutuante original com NavigationBar/NavigationBarItem oficiais, botão de busca separado, compactação ao rolar e continuidade com leitor | Preservar destino, foco, Back e scroll; validar fonte 200%/320dp. |
| Busca global | SearchBar expandida com campo, voltar e limpar, resultados abaixo, filtros se úteis | Teclado não cobre ações/resultados; não retornar silenciosamente para aba incorreta. Vazio inicial, carregando, sem resultados, erro. Busca por título/autor/site e outros campos só conforme suporte real. |
| Notas | Cabeçalho compacto compartilhado original, busca em largura útil, cards/lista de citações com artigo de origem e cor semântica | Vazio instrui como selecionar texto no leitor. Abrir âncora verificável; edição e exclusão confirmada/desfazer conforme política. |
| Arquivo | Cabeçalho compacto compartilhado original, lista consistente com biblioteca, ações restaurar/excluir | Vazio com explicação; gestos não são único meio; ações acessíveis e confirmação destrutiva. |
| Filtros e organização | Bottom sheet de altura conforme conteúdo, chips de estado e tags, grupos de coleções, limpar apenas quando aplicável | Seleção e contagem real, estados sem coleções/tags com ação contextual, labels simples. Seleção múltipla acessível. |
| Adicionar links | Sheet compacta com título, instrução curta, TextField/OutlinedTextField, colar, salvar | Um link ou até 20 URLs por linha conforme validação existente; IME, multilinha e erro por entrada; sem 80% de altura para formulário mínimo. |
| Captura compartilhada | Surface/sheet compacta com título real e origem quando disponíveis, ícone e indicador de estado | Recebido, na fila, processando, salvo, erro; nunca inventar percentual; sucesso breve auto-dispensável com opção abrir, erro permanece com retry seguro. |
| Leitor | Aparência e interações da Release 20 aprovadas; manter cabeçalho editorial, corpo, toolbar e progresso expansível | Só corrigir bugs (incluindo separador Markdown literal), acessibilidade e código legado sem mudança visual não solicitada; preservar posição, progresso, links e notas. |
| Toolbar do leitor | Voltar prioritário, grupo compacto tipografia/lido/mais; progresso discreto e grupo expansível Ouvir/Índice/Notas/Buscar | Estado selecionado e expandidor anunciado; não esconder conteúdo final; ações de seleção aparecem somente com seleção real. Ocultar/revelar toolbar sem perda de foco. |
| Índice | Sheet rolável com título do artigo, seções de níveis distintos, item atual com contraste e forma | Smooth scroll até âncora, backlink correto, indicação atual após rolar. Testar documento curto/longo. |
| Busca no artigo | Campo expandido com contagem, anterior/próximo e fechar; resultados/ocorrências legíveis | Preservar posição ao cancelar conforme contrato; realçar sem modificar Markdown e restaurar foco. |
| Tipografia | Sheet com prévia de parágrafo, presets Editorial/Compacto/Relaxado, tema Sistema/Sépia, fonte Serif/Sans, tamanho com Slider e interlinha | Rótulos completos em fonte 200%; estado selecionado explícito. Presets e reset preservam o contrato de preferências. |
| Seleção | Contextual toolbar Material: destacar, nota, copiar, outras ações em overflow | Evitar menu duplicado; seleção não provoca salto do artigo; cor e remoção de destaque explícitas. Handoff externo somente por ação consciente. |
| Imagem | Visualizador de tela cheia, fundo neutro, fechar, zoom, compartilhar/salvar conforme suporte | Sem deformação, gestos e acessibilidade, fallback de download/erro. |
| Narração | Controles Material de reprodução, posição, velocidade e idioma quando suportado | Estado real da sessão, pause/seek/retomar, idioma detectado quando possível e fallback explícito; não mostrar reprodução falsa. |
| Ajustes | TopAppBar Voltar, grupos ListItem com switch, subtítulo e navegação; ações principais em Button, secundárias tonais/texto | Captura, mídia offline, Drive, aparência, leitura, armazenamento, Sobre. Evitar cards pesados e botões brancos repetidos. |
| Drive, fila, offline, backup | Destinos operacionais claros, progresso/status de serviço, detalhe de falha e CTA contextual | Modo offline utilizável sem conta; conexão indisponível explicada, sem promessa de backup completo. |
| Sobre e licenças | ListItem, nome da edição, versão, licenças locais | Sem marca visual do upstream; preservar atribuições e créditos legais. |

## Navegação e regressões
Salvar estado por destino; Back fecha overlay antes de sair do artigo; não introduzir duplo botão Voltar ou acesso acidental ao navegador. Gestos têm alternativas explícitas. Nenhum controle destrutivo será acionado durante auditoria sem necessidade. Para fluxos não inspecionados no POCO, esta tabela é proposta de projeto, não bug confirmado.
