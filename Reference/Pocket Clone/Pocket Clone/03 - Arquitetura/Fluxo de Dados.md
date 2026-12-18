# Fluxo de dados

## Direção atual
Intent/entrada → captura validada → journal WorkManager → extração Klead → commit Room/snapshot/outbox → projeção observável → UI. Leitura carrega Markdown/cache AST, índice e posição; preferências, notas e progresso persistem independentemente. Drive consome outbox, valida bytes e aplica mudanças localmente.

## Critérios e evidência
UI não falsifica estado nem executa I/O pesado no main; transações, cancellation e retries preservados.

[Documentação normativa do projeto](https://github.com/felipeolimadev/material-expressive/blob/main/README.md).


> Revisão normativa de 18/12/2026. [Documento anterior no histórico Git](https://github.com/felipeolimadev/material-expressive/blob/1c91de510b1aee8b2e891de73aefbda6568a9418/Reference/Pocket%20Clone/Pocket%20Clone/03%20-%20Arquitetura/Fluxo%20de%20Dados.md). As propostas anteriores não são instruções ativas.
