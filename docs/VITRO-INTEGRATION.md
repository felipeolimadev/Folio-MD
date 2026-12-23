# Integração do Vitro no Folio-MD

**Estado** — plano autorizado, implementação pendente.  
**Destino** — `felipeolimadev/Folio-MD`, exclusivamente `main`.  
**Fonte** — [Vitro](https://github.com/itshedimisawi/vitro), Apache-2.0. Referência consultada em 23/12/2026, commit `3384d0432dc2a7fe69804873f607af941c2d1088`.

## Objetivo e limites

Aplicar vidro seletivamente aos controles flutuantes existentes. Preservar a composição editorial, a paleta oliva, a tipografia e os componentes Material 3 Expressive. O leitor está visualmente aprovado. Não aplicar vidro a cards, corpo do artigo, diálogos, folhas, progresso ou superfícies globais.

## Dependência e compatibilidade

O README indica a coordenada `io.github.itshedimisawi:vitro:0.1.0` no Maven Central e Compose 1.12 ou posterior. O projeto Vitro consultado declara compileSdk 37 e minSdk 23. O Folio usa compileSdk 37 e minSdk 31. Confirmar a versão publicada, o grafo resolvido e a compatibilidade binária antes de alterar o catálogo. Evitar atualizações desnecessárias de AGP, Kotlin e Compose.

Segundo o README, API 33+ usa shader AGSL e API 31–32 usa blur com lente aproximada. Verificar esses caminhos em execução. Manter uma superfície Material legível quando vidro ou transparência estiverem indisponíveis ou desativados. Ao distribuir a dependência ou adaptar código, cumprir Apache-2.0, incluindo avisos e atribuições aplicáveis.

## Mapeamento

| Componente do Folio | Aplicação proposta | Preservar |
| --- | --- | --- |
| `ReaderFloatingNavigationBar` em `ui/components/ReaderNavigation.kt` | Primeira prova no fundo da cápsula e, se necessário, no botão de busca recolhido. | Seleção, rótulos, callbacks, larguras, insets, compactação e transição para progresso. |
| Busca expandida | Manter o campo atual na primeira etapa. Avaliar o fundo depois de validar foco e contraste. | IME, limpar, fechar, submissão e busca full-screen. |
| `ReaderToolbarActionGroup` em `ui/components/ReaderToolbar.kt` | Segunda etapa, após validar o dock. Aplicar vidro ao fundo do grupo. | Ordem, conteúdo customizado, estados enabled e selectedIndex, semântica, foco e alvos de 48dp. |
| `ReaderMaterialAction` em `ReaderMaterialAction.kt` | Ações superiores do leitor Voltar, Aa, Lido e menu usam Vitro individualmente mediante `useRealGlass`. | Botões de 48dp separados, semântica, feedback e fallback Material com transparência reduzida ou sem fundo disponível. |
| Indicador de progresso do leitor | Manter Material. | Estado e leitura do progresso. |

Os caminhos são relativos a `app/src/main/java/com/felipeserver/nous_readitlater/`. Não alterar adaptadores globais de botões para ativar vidro em outras telas.

## Estratégia técnica

- Avaliar `rememberGlassBackdrop` e marcar com `glassBackdrop` somente o conteúdo que deve aparecer atrás do controle. A superfície de vidro recebe o backdrop por `glassEffect`. Conferir ordem de desenho, fundos, recorte e insets.
- Usar `Glass.Regular` como ponto de partida. Avaliar tint com os papéis da paleta oliva e conferir contraste em claro e escuro. Fornecer `LocalGlassDarkTheme` conforme o tema do aplicativo.
- Se houver superfícies adjacentes, avaliar `glassEffectContainer` e sua distância de agrupamento. Evitar fundir controles que precisam permanecer separados.
- Para controles interativos, avaliar `GlassEffectState` e compartilhar a fonte de interação com o clique. Preservar semântica, teclado, foco e feedback. Respeitar redução de movimento e transparência.
- Manter `FolioMotion` e os contratos atuais. Testar sobre conteúdo real, inclusive durante scroll e transições. Não habilitar efeitos globalmente.

## Etapas

1. Auditar a versão publicada, licença, APIs, requisitos Compose e dependências transitivas. Inspecionar os componentes e seus usos atuais.
2. Criar uma prova mínima com fundo real e superfície de teste. Confirmar compilação e comportamento nos caminhos API 31–32 e 33+. Se houver incompatibilidade, manter Material e registrar a causa.
3. Integrar somente a cápsula do dock. Validar navegação rápida, seleção, busca, Back, IME, compactação, progresso e acesso ao último item.
4. Após aprovação do dock, integrar o grupo de ações do leitor. Verificar ações desabilitadas, seleção, teclado e acessibilidade.
5. Gerar previews reais claro/escuro e galeria HTML. Executar testes JVM, Roborazzi, lint e regressão Android conforme `docs/VALIDATION.md`. Validar 320dp e fonte 200%.
6. No POCO X8 Pro, quando disponível, instalar como atualização sem limpar dados. Testar rotação, movimento reduzido e rolagem. Medir frame pacing, GPU, memória e aquecimento. Registrar separadamente evidências físicas e de CI.

## Critérios de aceite

- [ ] Dependência e versão resolvidas, licença registrada e compatibilidade Android verificada.
- [ ] Dock e toolbar preservam composição, ações, acessibilidade e estados.
- [ ] Contraste e paleta oliva aprovados em claro e escuro.
- [ ] APIs antigas mantêm aparência legível e comportamento funcional.
- [ ] Previews, testes, lint e regressão Android aprovados.
- [ ] Smoke físico e medições registrados quando executados, com pendências explícitas.
- [ ] Contexto Mestre, TODO e changelog atualizados com evidências reais.

## Prompt para implementação

> Trabalhe apenas em `felipeolimadev/Folio-MD`, branch `main`. Leia `AGENTS.md`, `CONTEXTO-MESTRE.md`, `TODO.md`, `docs/DESIGN.md`, `docs/SCREEN-SPEC.md`, `docs/MOTION.md`, `docs/VALIDATION.md` e este plano. Confira HEAD, alterações concorrentes, release e CI antes de escrever.
>
> Integre Vitro seletivamente conforme o mapeamento acima. Comece pela auditoria da dependência e prova mínima. Valide o dock antes de avançar para a toolbar. Preserve a composição aprovada, Material 3 Expressive, paleta oliva, estados e contratos de negócio. Não altere applicationId, assinatura, banco, sync ou o repositório upstream do Folio.
>
> Execute os testes e previews previstos em `docs/VALIDATION.md`. Registre limitações e a situação do POCO sem presumir aprovação física. Atualize a documentação de continuidade e o changelog com os resultados. Preserve trabalho concorrente e publique código apenas após os gates exigidos pelo projeto.
