# Deploy

## Direção atual
Distribuição atual é GitHub Releases com APK assinado, hashes, certificado e galeria quando gerada. Workflow dispatch main; validar SHA, lint, assinatura e package; testar instalação in-place.

## Critérios e evidência
Se publish HTTP 403, recuperar artefato validado e diagnosticar autorização; sem backend deploy, servidor ou Play Store prometidos.

[Documentação normativa do projeto](https://github.com/felipeolimadev/material-expressive/blob/main/README.md).


> Revisão normativa de 18/12/2026. [Documento anterior no histórico Git](https://github.com/felipeolimadev/material-expressive/blob/1c91de510b1aee8b2e891de73aefbda6568a9418/Reference/Pocket%20Clone/Pocket%20Clone/09%20-%20Opera%C3%A7%C3%A3o/Deploy.md). As propostas anteriores não são instruções ativas.
