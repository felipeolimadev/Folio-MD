# ArticleDocument — contrato de referência

## Direção atual
Não definir novo wire schema. Fonte canônica é ArticleEntity + resultado processado/primaryMarkdown e primaryProcessor, metadados, snapshot, revisão e stamps conforme código. A UI usa ReaderDocument derivado e nunca sincroniza AST ou cache.

## Critérios e evidência
Validar Markdown antigo, títulos/links, reprocessamento explícito, restore sem reextrair HTML, migrações não destrutivas.

[Documentação normativa do projeto](https://github.com/felipeolimadev/material-expressive/blob/main/README.md).


> Revisão normativa de 18/12/2026. [Documento anterior no histórico Git](https://github.com/felipeolimadev/material-expressive/blob/1c91de510b1aee8b2e891de73aefbda6568a9418/Reference/Pocket%20Clone/Pocket%20Clone/04%20-%20Dados%20e%20Contratos/ArticleDocument%20v1.md). As propostas anteriores não são instruções ativas.
