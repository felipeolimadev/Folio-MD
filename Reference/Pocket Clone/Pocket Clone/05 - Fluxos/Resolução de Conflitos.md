# Resolução de conflitos

## Direção atual
Drive V2 preserva ID, revisão e carimbo vencedor por campo; tombstone vence, anotações por ID e favoritos por stamp. Mídia tardia vinculada ao corpo vencedor. Não substituir conteúdo local por UI otimista sem estado persistido.

## Critérios e evidência
Testar duas instalações, duplicidade, interrupções, concorrência, stale stamp e troca de conta; ver DRIVE-SYNC.

[Documentação normativa do projeto](https://github.com/felipeolimadev/material-expressive/blob/main/README.md).


> Revisão normativa de 18/12/2026. [Documento anterior no histórico Git](https://github.com/felipeolimadev/material-expressive/blob/1c91de510b1aee8b2e891de73aefbda6568a9418/Reference/Pocket%20Clone/Pocket%20Clone/05%20-%20Fluxos/Resolu%C3%A7%C3%A3o%20de%20Conflitos.md). As propostas anteriores não são instruções ativas.
