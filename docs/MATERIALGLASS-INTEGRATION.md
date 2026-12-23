# Integração do MaterialGlass no Folio-MD

**Status:** plano de integração autorizado; ainda não implementado.  
**Repositório-alvo:** `felipeolimadev/Folio-MD`, branch `main`.  
**Biblioteca de referência:** [Rahkeen/MaterialGlass](https://github.com/Rahkeen/MaterialGlass), licença MIT.  
**Escopo:** acabamento glass seletivo em controles flutuantes existentes, preservando composição, navegação, identidade editorial e Material 3 Expressive.

## 1. Decisão de integração

MaterialGlass não deve ser adicionada como dependência Maven nem importada como um módulo de demonstração. O repositório de referência contém um único módulo `:app`; o motor e os componentes reutilizáveis estão separados por pacotes dentro do app de demonstração.

A estratégia é portar seletivamente o código-fonte de `glass/` e os componentes necessários de `components/` para o Folio, removendo dependências exclusivas do playground/demo. Preservar os avisos e o copyright da licença MIT em todas as partes substanciais copiadas ou adaptadas.

A autorização registrada em `AGENTS.md` em 23/12/2026 permite MaterialGlass como exceção específica à regra anterior contra renderizadores UI externos. Isso **não** autoriza substituir o sistema visual inteiro: Material 3 Expressive, a paleta oliva, o tema, a tipografia, as dimensões de toque e a composição aprovada continuam sendo a base do produto.

## 2. Componentes do Folio e substituições propostas

### P0 — Dock flutuante de navegação

**Arquivo atual:**  
`app/src/main/java/com/felipeserver/nous_readitlater/ui/components/ReaderNavigation.kt`

**Componente atual:** `ReaderFloatingNavigationBar`.

**Partes a substituir/adaptar:**
- A cápsula de fundo que atualmente usa `materialBar(...)` e uma superfície sólida deve passar a ser uma superfície glass.
- Os itens de navegação dentro da cápsula podem ser adaptados a `GlassToolbarItem`, desde que o mapeamento preserve os estados selecionado/não selecionado, ícones, rótulos, descrição acessível e callbacks existentes.
- O botão de busca destacado pode usar `GlassIconButton` ou uma superfície glass própria no mesmo `GlassScope`. Não converter o campo de busca expandido em um botão de ícone: ele continua sendo o campo atual, com foco, IME, limpar, fechar e submissão.

**Não substituir:**
- O contrato de estado `selectedId`, os callbacks de seleção e busca, o modo compacto, a animação de morphing entre dock e progresso de leitura, o cálculo de larguras e os insets.
- A busca oficial full-screen nem seu comportamento de Back/IME.
- A barra/indicador de progresso do leitor. O próprio MaterialGlass recomenda que progresso continue sendo indicador Material, não vidro.

**Componente MaterialGlass candidato:** `GlassHorizontalFloatingToolbar` com `showFab = false` para a cápsula de tabs, se a inspeção da assinatura e do comportamento confirmar que não introduz um FAB residual nem altera o layout. Alternativa mais conservadora: preservar o `Row` e os itens atuais e aplicar `Modifier.glass` à cápsula e aos controles dentro de um `GlassScope` local.

**Busca:** `GlassIconButton` é o candidato para o estado recolhido. No estado expandido, preservar a cápsula e o `FolioTextField`; usar glass no contêiner, sem substituir o campo.

### P1 — Grupo de ações flutuantes do leitor

**Arquivo atual:**  
`app/src/main/java/com/felipeserver/nous_readitlater/ui/components/ReaderToolbar.kt`

**Componente atual:** `ReaderToolbarActionGroup`.

**Substituição proposta:**
- Substituir o fundo sólido aplicado por `materialBar(...)` por uma superfície glass.
- Avaliar `GlassHorizontalFloatingToolbar(showFab = false)` como base da cápsula, adaptando cada ação como item da toolbar; se a API do item não aceitar o conteúdo customizado atual, manter o `Row` e aplicar `Modifier.glass` ao contêiner e `GlassIconButton` aos botões.
- Manter a distribuição e a dimensão mínima de 48dp por ação.

**Preservar integralmente:**
- `ReaderToolbarAction`, ordem, `enabled`, `selectedIndex`, callbacks e conteúdo customizado.
- `contentDescription`, semântica, foco visível, navegação por teclado Enter/Espaço e comportamento de clique.
- A regra de que ações desabilitadas não podem ser acionadas por toque nem teclado.

Não transformar ações comuns em toggles apenas para encaixá-las em `GlassButtonGroup`. Esse componente é apropriado a seleção/toggle, não a uma lista arbitrária de ações.

### P2 — Botões isolados em superfícies flutuantes

Usar `GlassIconButton` apenas nos botões de ícone que já são controles flutuantes e visualmente destacados, após inventariar seus call sites. Prioridade:
- botão de busca recolhido do dock, caso não seja resolvido pelo componente de toolbar;
- ações isoladas que já tenham fundo/cápsula própria e fiquem sobre conteúdo.

Não alterar globalmente `FolioIconButton`, `FolioToolbarIconButton` ou `FolioBackButton`. Esses adaptadores são usados em muitas telas e não devem passar a renderizar vidro em contextos não flutuantes.

## 3. Componentes MaterialGlass: adequação ao Folio

| MaterialGlass | Decisão | Aplicação |
|---|---|---|
| `GlassHorizontalFloatingToolbar` | **Adotar seletivamente** | Candidato para cápsula de navegação e grupo de ações, com `showFab = false` e validação da API. |
| `GlassIconButton` | **Adotar seletivamente** | Botões de ícone em superfícies flutuantes; não como substituição global dos botões do app. |
| `GlassButtonGroup` | **Não usar na primeira etapa** | É um grupo de toggles/seleção; não corresponde ao grupo de ações arbitrárias do leitor. Reavaliar apenas se existir uma seleção real compatível. |
| `GlassSplitButton` | **Não mapear por enquanto** | Não há evidência de um split button equivalente nos dois componentes prioritários. |
| `GlassFabMenu` | **Não mapear por enquanto** | Não substituir menus ou ações de captura sem um caso de uso equivalente já existente. |
| `GlassRadialMenu` | **Não adotar** | Introduziria um padrão de interação novo, não solicitado. |
| `GlassMediaControls` | **Não adotar** | Não é um controle de mídia do Folio; não aplicar ao progresso de leitura. |
| `PressShape` / `PressSpring` | **Reutilizar apenas com dependência necessária** | São infraestrutura dos componentes; não copiar isoladamente sem rastrear imports e contratos. |

## 4. Motor e arquitetura de integração

O código do MaterialGlass descreve estas responsabilidades:

- `GlassScope`: captura o conteúdo do escopo e promove os elementos glass para um overlay.
- `Modifier.glass`: registra um elemento glass com cantos, tint, grupo, escala e aparência.
- `GlassGroup`: une formas durante deslocamentos; limite documentado de oito formas por grupo.
- `GlassScopeNode` e `GlassElementNode`: coletam e representam os elementos glass.
- `GlassShader`: shader AGSL que produz bevel/refração/aberração.
- `GlassBackdrop`: captura e disponibiliza o fundo.

Portar somente os arquivos realmente exigidos pelos componentes selecionados e suas dependências. Não copiar `playground/`, `scenes/`, `ui/theme/`, `MainActivity`, recursos de demonstração, mídia de exemplo ou o tema Material Kolor. Não trazer dependências de Coil/Media3/Material Kolor por causa do demo.

**Pacote sugerido:** `com.felipeserver.nous_readitlater.glass` para o motor e `com.felipeserver.nous_readitlater.glass.components` para componentes portados. Antes de criar cada arquivo, conferir os imports e dependências transitivas no código atual da biblioteca; os nomes acima são uma organização proposta, não uma lista fechada de arquivos.

Criar um host/wrapper local de Folio, se necessário, para controlar escopo, tema e fallback. Não envolver a Activity ou a aplicação inteira num único `GlassScope`.

## 5. Compatibilidade Android e stack

Estado observado no Folio:
- `minSdk = 31`, `compileSdk = 37`.
- Kotlin `2.4.21`.
- Compose BOM `2026.09.00`.
- Material 3 `1.5.0`.

O README e as instruções do MaterialGlass declaram requisito Android 14 / API 34+. Portanto:
- Não elevar `minSdk`.
- Manter o comportamento visual atual e funcional em API 31–33.
- Ativar o renderer glass somente em API 34+.
- Isolar referências a APIs Android novas; usar `@RequiresApi(34)` onde aplicável e garantir que classes com referências não suportadas não sejam carregadas em API inferior.
- Verificar a implementação real de captura e efeitos em Android 14, 15, 16 e 17, incluindo o POCO X8 Pro.
- Não atualizar AGP, Kotlin, Compose BOM ou Material 3 para igualar o projeto de demonstração. Resolver incompatibilidades localmente e só propor atualização de stack se houver evidência concreta e aprovação.
- Não assumir que o shader funciona ou tem custo aceitável só porque compila.

O MaterialGlass descreve o glass como overlay acima do conteúdo não-glass do escopo. Isso pode alterar z-order, clipping, transforms e alpha de ancestrais. Manter scopes pequenos e próximos das superfícies flutuantes; testar menus, sheets, dialogs, IME, scroll, gestos e morphing do dock.

## 6. Aparência, movimento e acessibilidade

Aplicar as regras dos documentos originais MaterialGlass:
- Uma família de cores Material por conjunto de componentes; tint de contêiner em torno de 75% de alpha como ponto de partida, não valor obrigatório.
- Bevel, extrusão, refração, aberração e blur devem ser escalados para a altura real das cápsulas do Folio; não copiar cegamente defaults afinados para controles de 56–96dp.
- Formas distintas e nítidas em repouso; fusão somente durante deslocamento.
- Não introduzir animação infinita, shimmer ou efeitos decorativos contínuos.
- Evitar ripples duplicados se o feedback de pressão do vidro já substituí-los; validar acessibilidade e percepção do toque.
- Respeitar `LocalReduceMotion`/redução de movimento do Folio. Desativar morfismos e deslocamentos não essenciais quando solicitado pelo sistema.
- Contraste WCAG AA, descrição acessível, foco visível e alvos tocáveis de pelo menos 48dp.
- Preservar suporte a largura 320dp e escala de fonte 200%.

A aparência MaterialGlass não deve alterar a paleta oliva normativa. Usar `MaterialTheme.colorScheme` atual do Folio e validar tint em claro e escuro. Não habilitar dynamic color.

## 7. Plano de implementação em etapas

### Etapa A — inventário e prova de compatibilidade
1. Ler `AGENTS.md`, `CONTEXTO-MESTRE.md`, `TODO.md`, `docs/DESIGN.md`, `docs/SCREEN-SPEC.md`, `docs/MOTION.md` e `docs/VALIDATION.md`.
2. Confirmar HEAD, CI, release e working tree remoto antes de editar.
3. Ler todos os arquivos de motor e os componentes MaterialGlass selecionados; mapear dependências reais, símbolos de API, imports de recursos e uso de APIs Android.
4. Inspecionar call sites e previews atuais de `ReaderFloatingNavigationBar` e `ReaderToolbarActionGroup`.
5. Fazer um protótipo mínimo do motor com fallback API 31–33. Não alterar ainda os dois componentes de produto se a prova do motor não estiver validada.

### Etapa B — primeiro componente
1. Implementar glass no dock, inicialmente apenas no contêiner e no botão de busca recolhido.
2. Preservar tabs, estados, largura, modo compacto, busca e morphing.
3. Criar/atualizar previews Roborazzi claro/escuro e testes de interação.
4. Compilar, executar testes e comparar imagens antes/depois.
5. Se o overlay comprometer morphing, z-order, clipping ou performance, interromper e corrigir a arquitetura antes de avançar.

### Etapa C — toolbar do leitor
1. Portar a cápsula de `ReaderToolbarActionGroup`.
2. Preservar ações, foco, teclado, semântica e estados habilitados.
3. Adicionar previews e testes equivalentes.
4. Não alterar o layout do leitor nem outros controles.

### Etapa D — validação
- `bash gradlew --no-configuration-cache :app:compileDebugKotlin :app:compileDebugUnitTestKotlin`
- `bash gradlew --no-configuration-cache --rerun-tasks :app:recordRoborazziDebug`
- testes JVM, lint e regressão Android instrumentada conforme `docs/VALIDATION.md`.
- validar no POCO X8 Pro: API do aparelho, claro/escuro, navegação rápida, expansão/recolhimento, busca + IME, Back, rotação, scroll, leitor, fonte 200%, escala de animação zero.
- medir frame pacing/jank, custo de GPU, memória e aquecimento em uso representativo. Não declarar performance aprovada sem medição.
- atualizar galeria HTML e documentos de estado com evidências reais.

## 8. Critérios de aceite

- [ ] O app continua instalável em API 31–33, com fallback sem glass.
- [ ] O renderer glass só é usado em API 34+ e não provoca carregamento prematuro de APIs indisponíveis.
- [ ] O dock preserva navegação, busca, compactação, morphing e progresso.
- [ ] A toolbar preserva todas as ações, ordem, estados, acessibilidade, foco e teclado.
- [ ] A paleta oliva e o tema Material 3 Expressive permanecem intactos.
- [ ] Não há vidro em conteúdo rolável, cards editoriais, corpo do artigo, diálogos ou sheets sem decisão explícita posterior.
- [ ] Previews claro/escuro, testes e regressão passam.
- [ ] Smoke físico e medição de desempenho são registrados separadamente de validação CI.
- [ ] Licença MIT e copyright MaterialGlass preservados.
- [ ] `CONTEXTO-MESTRE.md`, `TODO.md` e `CHANGELOG.md` atualizados sem declarar validação que não ocorreu.

## 9. Prompt para o agente de implementação

> Trabalhe no repositório `felipeolimadev/Folio-MD`, exclusivamente na branch `main`. Não crie branches. Não altere `felipeolimadev/Folio-by-NOUS`, não altere assinatura, applicationId, dados persistidos ou contratos de negócio.
>
> Leia primeiro `AGENTS.md`, `CONTEXTO-MESTRE.md`, `TODO.md`, `docs/DESIGN.md`, `docs/SCREEN-SPEC.md`, `docs/MOTION.md`, `docs/VALIDATION.md` e este documento `docs/MATERIALGLASS-INTEGRATION.md`. Confirme HEAD, alterações concorrentes, CI e release atuais antes de qualquer escrita.
>
> Objetivo: integrar seletivamente o motor MaterialGlass (Rahkeen/MaterialGlass, MIT) para dar acabamento glass às superfícies flutuantes já existentes do Folio, sem redesenhar telas. A exceção MaterialGlass já está autorizada em `AGENTS.md`; não interprete isso como autorização para substituir Material 3 Expressive globalmente.
>
> **Ordem obrigatória:**
> 1. Audite a versão atual do MaterialGlass e leia seus documentos `AGENTS.md`, `docs/appearance.md`, `docs/motion.md`, README e LICENSE. Inspecione o código completo de `glass/`, `components/GlassFloatingToolbar.kt`, `GlassIconButton.kt` e suas dependências. Identifique imports, recursos, APIs Android e compatibilidade com as versões resolvidas do Folio.
> 2. Inspecione `ReaderNavigation.kt`, `ReaderToolbar.kt`, seus call sites, previews e testes. Não assuma que uma API do demo se encaixa: prove isso lendo sua assinatura e comportamento.
> 3. Porte apenas o motor e os componentes necessários. Não importe o módulo demo, playground, scenes, Material Kolor, recursos de demonstração ou dependências de mídia não utilizadas. Preserve copyright e licença MIT. Não atualize o stack Gradle/Kotlin/Compose sem necessidade comprovada.
> 4. Mantenha `minSdk 31`. Glass apenas em API 34+; fallback visual e funcional em API 31–33. Isole APIs novas e garanta que não sejam carregadas em versões antigas.
> 5. Comece por uma prova mínima do motor e pelo dock em `ReaderNavigation.kt`. Priorize superfície da cápsula e botão de busca recolhido. Use `GlassHorizontalFloatingToolbar(showFab = false)` somente se a API realmente preservar a composição; caso contrário mantenha o layout existente e aplique `Modifier.glass` em escopo local. Não substitua a busca expandida nem o morphing.
> 6. Só depois de validar o dock, aplique glass em `ReaderToolbarActionGroup` de `ReaderToolbar.kt`. Preserve ações customizadas, ordem, enabled, selectedIndex, contentDescription, foco, teclado Enter/Espaço e alvo mínimo de 48dp. Não converta ações em toggles para usar `GlassButtonGroup`.
> 7. Não aplique glass em cards, conteúdo rolável, corpo do artigo, progresso, diálogos, sheets ou superfícies globais. Não altere `FolioIconButton`/adaptadores globais.
> 8. Respeite a paleta oliva, MaterialTheme, MotionScheme/FolioMotion e redução de movimento. Considere o comportamento de overlay do `GlassScope` e seus efeitos sobre z-order, clipping, transforms e alpha. Use scopes locais.
> 9. Adicione previews Roborazzi claro/escuro e testes de interação/regressão. Rode compile, testes JVM, Roborazzi, lint e regressão Android conforme os documentos. Atualize a galeria HTML. Se houver dispositivo disponível, faça smoke no POCO X8 Pro; não declare teste físico sem evidência.
> 10. Avalie GPU/frame pacing, memória e aquecimento no dispositivo real. Se o custo for alto, reduza superfícies/efeitos ou reverta o protótipo; não sacrifique fluidez.
> 11. Atualize `CONTEXTO-MESTRE.md`, `TODO.md` e `CHANGELOG.md` com implementação, evidências, testes, limitações e próxima etapa. Não confunda build/CI com smoke físico.
>
> **Limites de execução:** implemente primeiro o inventário e a prova mínima do motor; avance para o dock apenas se a compatibilidade estiver demonstrada. Não faça uma migração ampla em uma única rodada. Preserve trabalho concorrente, não force push e não publique APK até todos os gates exigidos estarem aprovados. Faça um commit apenas ao final de uma etapa coerente e validada.
>
> Ao final, apresente arquivos alterados, decisões de portabilidade, APIs isoladas, testes executados com resultados, evidência visual, limitações conhecidas e próximo passo concreto. Nunca alegue sucesso sem logs/capturas correspondentes.
