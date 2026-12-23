# Design — Material 3 Expressive editorial

**Normativo · revisão 18/12/2026.** Diretriz atual do proprietário: preservar a composição e as interações do Folio original, migrando seus componentes para Material 3 Expressive oficial. Não redesenhar por convenção estética. O leitor da Release 20 está visualmente aprovado.

## Diagnóstico visual — Release 44 e rodada ME-09
A auditoria do Release 37 no POCO identificou o tema monocromático como regressão de identidade: dynamic color do wallpaper substituía a paleta oliva original. A causa foi confirmada e a restauração da paleta está implementada; previews Roborazzi claro/escuro já mostram o verde oliva e CI 50377101174 aprovou compile, testes, previews, lint, APK assinado e regressão Android para o primeiro passe.

Implementação ME-09 incluída na Release 44: estados vazios editoriais de Notas/Arquivo; dock com cor selecionada oliva explícita, altura compacta e fade de canvas de 56dp/92%; FolioBottomSheet envolve conteúdo curto e limita folhas longas; densidade vertical dos cards da Biblioteca reduzida de 12dp para 8dp. CI 50814568124 aprovou validate, Roborazzi, lint, APK assinado e regressão Android API 35. Inspeção amostral das 91 previews do CI 50814568124 conferiu a paleta oliva clara/escura, estados vazios de Notas/Arquivo e dock/fade; a Biblioteca ainda mostra um card parcialmente atrás do dock no estado inicial (listas têm 128dp de padding inferior). Ainda exige revisão física no POCO: alcance integral do último card após rolagem, IME na busca, densidade dos Ajustes, metadados do leitor e transições em navegação rápida. Não declarar ME-09 concluída até validar claro/escuro e movimento no dispositivo.

## Sistema de cor

A fonte única dos componentes é MaterialTheme.colorScheme, mas a identidade cromática do produto é a paleta oliva original do Folio, recuperada do histórico do repositório (NOUS 0.1.0-dev.48.1 / FolioColorTokens). O tema Material não deve herdar por padrão uma paleta monocromática ou de outro matiz do wallpaper. dynamicColor fica desativado por padrão; só pode ser habilitado explicitamente em experimentos, nunca substituir a identidade Folio em builds normais.

| Papel semântico | Claro | Escuro |
|---|---|---|
| canvas / background | #F4F1E9 | #20231E |
| surface | #FBF9F4 | #292D26 |
| surfaceContainerHigh / muted | #ECE9E0 | #32372F |
| ink / onSurface | #252922 | #F0EBDD |
| secondary text / onSurfaceVariant | #64675F | #C1C2B7 |
| primary / olive | #58664C | #B8C99F |
| primaryContainer / oliveSoft | #E4E8DB | #3B4634 |
| secondary / clay | #944E37 | #E2A087 |
| tertiary / offline | #536B53 | #B5CBAF |
| border / outlineVariant | #DFDDD4 | #484D43 |

Erros, avisos e informação mantêm papéis semânticos distintos; não reutilizar o oliva para comunicar falha. Texto secundário usa onSurfaceVariant, não alpha arbitrário. Pares de texto/contêiner devem manter WCAG AA: 4,5:1 texto normal, 3:1 texto grande e controles informativos. Destaques devem permanecer legíveis em claro/escuro/sépia e não depender apenas da cor. Sépia afeta canvas e conteúdo de leitura, não os diálogos globais.

## Tipografia
MaterialTheme.typography para interface: display/headline apenas em títulos relevantes; titleLarge/Medium para cabeçalhos e artigos; bodyMedium/Large para conteúdo; labelMedium/Large para controles. Não esconder informação essencial em microtexto. Uma família sans de sistema na interface e serif de sistema opcional no corpo editorial (não rotular como Fraunces sem fonte real). Leitor: default 17sp confortável, interlinha proporcional e preferências existentes; título pode ser sans/serif conforme proposta validada. Fonte até 200%, sem ellipsis em ações essenciais. Conteúdo da leitura não se torna decoração.

## Forma e layout
Usar shapes de MaterialTheme e defaults expressivos. Cantos grandes nas superfícies de destaque, cantos internos menores em agrupamentos conectados; não arredondar tudo como cápsula. Espaçamento 4dp de base, referências 8/12/16/24/32dp; usar largura adaptativa e não alturas rígidas para texto. Padding horizontal de 16–24dp conforme destino; leitor mantém margens confortáveis e largura máxima adaptativa. Ação tocável >=48dp, com semântica, mesmo se ícone menor. Áreas de sistema, teclado, bottom bar e toolbar têm insets explícitos e conteúdo final alcançável. Preferir Scaffold com padding de conteúdo aplicado uma vez.

## Componentes
- Manter dock flutuante original com NavigationBar/NavigationBarItem oficiais em superfície própria e botão de busca separado; preservar compactação e continuidade com progresso do leitor. Validar largura pequena.
- **Vidro seletivo (Vitro, exceção autorizada em 23/12/2026):** controles flutuantes (`ReaderFloatingNavigationBar` e `ReaderToolbarActionGroup`) podem aplicar `glassEffect` da biblioteca [Vitro](https://github.com/itshedimisawi/vitro) (Apache-2.0) sobre um `glassBackdrop` explícito do conteúdo rolável. Usar `Glass.Regular` com tint derivado da paleta oliva, `LocalGlassDarkTheme` alinhado ao tema do app e fallback para superfície Material legível / `Glass.Identity` quando transparência estiver reduzida ou não houver backdrop. Não aplicar vidro a cards, corpo do artigo, diálogos, bottom sheets ou superfícies globais. Detalhes em [VITRO-INTEGRATION.md](VITRO-INTEGRATION.md).
- Preservar cabeçalho compacto e ações adicionar/Ajustes do Folio. ExpandedFullScreenSearchBar oficial acionada pelo dock, preservando Back/IME e aba de origem.
- Card Material com composição editorial original (título à esquerda, miniatura à direita, metadados e status abaixo); filtros e ordenação compactos em uma linha, componentes oficiais.
- FloatingToolbar / HorizontalFloatingToolbar para ações contextuais do leitor, se compatível com a versão; barra de progresso não deve cobrir texto. LinearProgressIndicator para progresso real; Slider para seek deliberado.
- ModalBottomSheet, DropdownMenu e AlertDialog oficiais. Folhas pequenas wrap-content, conteúdo longo rolável, ações visíveis com IME e fontes grandes.
- IconButton, Button, FilledTonalButton, TextButton e Switch com cores padrão. Uma ação primária por contexto; confirmação e desfazer para operações relevantes.
Não criar um clone de cada componente. Adaptadores pequenos só quando necessário para estado de negócio/semântica compartilhada. Remover progressivamente nomes e tokens ópticos legados sem quebrar preferências persistidas.

## Padrões de produto
Conteúdo antes de controles. Estado vazio: título, breve explicação e CTA útil apenas se houver ação. Loading: progresso indeterminado quando total não conhecido. Erro: dizer o que aconteceu, opção segura de retry/fechar. Sucesso de captura breve e dispensável. Ícones acompanhados de descrição; não exibir detalhes de implementação ("Klead", "ReaderSansFont") na jornada normal. Seleção e foco evidentes por forma/ícone/texto além de cor.

## Aceitação
Consultar SCREEN-SPEC e VALIDATION. Comparar capturas reais antes/depois em claro/escuro e fonte 200%. Não confundir um mockup com implementação. Não modificar persistência para obter aparência.
