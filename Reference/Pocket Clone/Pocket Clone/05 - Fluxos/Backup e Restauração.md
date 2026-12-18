# Backup e restauração

## Direção atual
LibraryBackupArchive usa ZIP/manifest.json, format ID legado com versão 1, limites e SHA-256. UI apresenta origem/destino, progresso e resultado real, confirmação antes de substituir dados. Drive é fluxo separado.

## Critérios e evidência
Validar arquivo, limites, nomes seguros, digest e corrupção; testar backup/restauração protegida sem afirmar criptografia ou incremental inexistente.

[Documentação normativa do projeto](https://github.com/felipeolimadev/material-expressive/blob/main/README.md).


> Revisão normativa de 18/12/2026. [Documento anterior no histórico Git](https://github.com/felipeolimadev/material-expressive/blob/1c91de510b1aee8b2e891de73aefbda6568a9418/Reference/Pocket%20Clone/Pocket%20Clone/05%20-%20Fluxos/Backup%20e%20Restaura%C3%A7%C3%A3o.md). As propostas anteriores não são instruções ativas.
