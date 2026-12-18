# Infraestrutura

## Direção atual
GitHub Actions no repositório independente: Kotlin/JVM, Roborazzi + HTML, lint/assembleRelease, verificação de assinatura, job Android API 35 paralelo e release. Ambiente físico POCO para smoke; Drive é serviço opcional do usuário. Sem infraestrutura Go/Caddy/S3 aprovada.

## Critérios e evidência
Usar secrets/vars corretos, SHA de build, artefatos e resultados por job; não alegar sucesso de emulador a partir de publish.

[Documentação normativa do projeto](https://github.com/felipeolimadev/material-expressive/blob/main/README.md).


> Revisão normativa de 18/12/2026. [Documento anterior no histórico Git](https://github.com/felipeolimadev/material-expressive/blob/1c91de510b1aee8b2e891de73aefbda6568a9418/Reference/Pocket%20Clone/Pocket%20Clone/03%20-%20Arquitetura/Infraestrutura.md). As propostas anteriores não são instruções ativas.
