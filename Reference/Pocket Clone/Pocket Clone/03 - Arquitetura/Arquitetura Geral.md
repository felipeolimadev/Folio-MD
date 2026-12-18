# Arquitetura geral

## Direção atual
Android Kotlin/Compose MaterialExpressiveTheme → estados de tela e repositórios → Room 16 / arquivos / WorkManager → Klead, parser JetBrains Markdown, Coil, Drive API opcional. Renderer próprio de AST em Compose, sem biblioteca UI externa. Não criar backend, extensão ou storage S3 nesta revisão.

## Critérios e evidência
Manter fronteiras e IDs; refatoração visual não deve mudar contratos persistidos. Ver CORE-RELIABILITY e DRIVE-SYNC.

[Documentação normativa do projeto](https://github.com/felipeolimadev/material-expressive/blob/main/README.md).


> Revisão normativa de 18/12/2026. [Documento anterior no histórico Git](https://github.com/felipeolimadev/material-expressive/blob/1c91de510b1aee8b2e891de73aefbda6568a9418/Reference/Pocket%20Clone/Pocket%20Clone/03%20-%20Arquitetura/Arquitetura%20Geral.md). As propostas anteriores não são instruções ativas.
