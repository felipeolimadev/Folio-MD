# Modelo de dados

## Direção atual
Room 16 no HEAD da revisão: artigos, processing_results, reader_annotations, coleções/tags e junções, outbox/field state/clock, capture queue, jobs offline e late media. FTS derivado local e caches não são dados canônicos. Identidades e migrações vêm de ArticleDatabase.kt.

## Critérios e evidência
Schema e backup não mudam por design. Testar upgrades, relações, soft delete, merge/tombstone e busca.

[Documentação normativa do projeto](https://github.com/felipeolimadev/material-expressive/blob/main/README.md).


> Revisão normativa de 18/12/2026. [Documento anterior no histórico Git](https://github.com/felipeolimadev/material-expressive/blob/1c91de510b1aee8b2e891de73aefbda6568a9418/Reference/Pocket%20Clone/Pocket%20Clone/04%20-%20Dados%20e%20Contratos/Modelo%20de%20Dados.md). As propostas anteriores não são instruções ativas.
