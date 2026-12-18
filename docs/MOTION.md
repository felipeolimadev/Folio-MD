# Movimento e feedback — Expressive

## Princípio
O movimento esclarece causa, destino e mudança de estado. Use MotionScheme.expressive() e transições oficiais quando a versão resolver, não engines externas, refracção, shimmer contínuo, beam ou ondas herdadas. Em redução de movimento, remover deslocamentos/morfismos não essenciais, respeitar animações do sistema e preservar mudança de estado imediatamente.

| Transição | Intenção | Critério |
|---|---|---|
| Biblioteca ↔ Notas ↔ Arquivo | Mudança de destino | Indicador e conteúdo sincronizados, sem reset de scroll; breve crossfade/entrada conforme componente |
| Busca expandida | Origem/destino claros | Campo se expande e recebe foco depois de layout; fechar restaura foco e estado, IME acompanha |
| Leitor ↔ biblioteca | Preservar morphing do dock flutuante para progresso de leitura | Entrada/saída coerente com Back e gesto; preservar posição e lista, aparência do leitor aprovada |
| Progresso ↔ ações | Revelar ferramentas sem trocar contexto | Alterar geometria com animação oficial de tamanho/conteúdo, manter semântica, reservar insets; sem salto do artigo |
| Seleção ↔ toolbar | Mostrar ferramentas relevantes | Sem roubar foco/seleção; cancelamento restaura progresso e ação anterior |
| Bottom sheet | Conteúdo subordinado | ModalBottomSheet com gestos e Back nativos; alturas adaptáveis, sem animação duplicada |
| Captura | Informar resultado real | Loading indeterminado; mudança visual clara para salvo/fila/erro; sucesso dispensável automaticamente, tempo de leitura acessível |
| Lista, swipe e reorganização | Causa/efeito | Reordenação/revelação com feedback e opção acessível; ação destrutiva confirmada |
| Índice | Navegar pelo texto | animateScrollToItem quando permitido; destino visível abaixo do cabeçalho; respeitar reduce motion |

## Regras de engenharia
Preferir transições/componentes Compose Material e especificações do MotionScheme. Não iniciar nova animação de longa duração a cada recomposição. Cancelamento/interrupção deve continuar do estado atual sem eventos duplicados. Evitar animar dezenas de itens fora do viewport. Nunca usar animação como única indicação de êxito ou erro. Observar lifecycle (sucesso transitório só consome prazo visível; respeitar timeout recomendado pela acessibilidade). Usar foco e semântica de componentes oficiais.

## Validação
Gravar as transições em dispositivo real, testar toques repetidos, navegação rápida, rotação, IME, Back preditivo e escala de animação zero. Medir jank/frame pacing se alegar fluidez; Roborazzi mostra estado, não mede movimento. Auditoria de 18/12 observou capturas estáticas, não confirmou performance ou qualidade quadro a quadro.
