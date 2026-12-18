# ADR-0007 — Sincronização por eventos

**Status:** Ativa na forma Drive V2 (revisão normativa 18/12/2026).

## Decisão
Preservar outbox, stamps por campo, segmentos e packs imutáveis, idempotência e tombstones.

## Consequências e verificação
Testar duas instâncias, interrupção e conflito. O redesenho Material Expressive não autoriza alteração de contrato ou nova infraestrutura. Consulte CORE-RELIABILITY, DRIVE-SYNC e DESIGN na raiz.


> Revisão normativa de 18/12/2026. [Documento anterior no histórico Git](https://github.com/felipeolimadev/material-expressive/blob/1c91de510b1aee8b2e891de73aefbda6568a9418/Reference/Pocket%20Clone/Pocket%20Clone/07%20-%20Decis%C3%B5es/ADR/ADR-0007%20-%20Sincroniza%C3%A7%C3%A3o%20baseada%20em%20eventos.md). As propostas anteriores não são instruções ativas.
