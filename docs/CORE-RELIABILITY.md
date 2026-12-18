# Core — contratos de confiabilidade

A camada visual pode mudar; contratos e dados não. Fonte de implementação: data/ArticleRepository.kt, ArticleDatabase.kt, CaptureQueue.kt, CaptureQueueWorker.kt, processing/ArticleProcessors.kt, sync/OfflineImageCapture.kt e SyncMediaStore.kt, ReaderDocument.kt e ReaderMarkdownCache.kt.

## Captura e persistência
Deduplicação exata de URL validada, inclusive destino de redirect; não prometer deduplicação semântica. Captura serializada, retry limitado para HTTP/I/O temporários, respeitar Retry-After, propagação de CancellationException e timeouts; sem bypass de paywall, autenticação ou TLS. Extração Klead não vazia, política contra shell sem artigo; commit atômico Room de artigo/variante/outbox. Preservar leitura, arquivo, favoritos e notas ao salvar de novo. Snapshot HTML local permite reprocessamento explícito; falha não cria artigo vazio. Fila durável Room + WorkManager, lease e ID de tentativa, cancel/retry idempotente, recuperação após processo/reboot, rede conforme trabalho. UI observa estado persistido, não simula etapas ou percentual. Sucesso transitório, falha com ação segura.

## Mídia
Texto é utilizável antes de mídia completa. Aquisição limitada em rede não tarifada conforme política existente; referência Markdown raw é chave persistida; URL absoluta só para fetch. Validar HTTPS/443 e destino público, pin DNS, redirects manuais, sem proxy/cookies/referrer; limitar bytes, dimensões, MIME e assinatura. SVG seguro rasterizado, nunca enviar SVG bruto como raster; não executar recursos externos. Não inventar completude a partir de contagem de elegíveis. Retry parcial explícito e retomável; limpeza conservadora de órfãos, sem excluir mídia de artigo ativo ou follows de symlink. Conferir revisão/stamp antes de escrita, preservar snapshots e packs restaurados. Sync tardio não republica texto.

## Leitor e organização
Markdown persistido e primaryProcessor são canônicos; AST derivada reconstruível (SHA-256, versão do parser/cache; limites atuais no código). LazyColumn indexa AST com cabeçalho; índice, links internos, footnotes, busca e progresso usam o mesmo mapeamento. Não alterar fonte ao corrigir visualização de separadores; tratar regex no Android ICU e JVM. Maior progresso monotônico separado da última posição restaurável. Notas têm IDs e citações, âncora verificável, cor semântica; não substituir lista inteira por uma seleção. Favoritos persistidos/sincronizados; tags/coleções e arquivo sem reset de conteúdo. FTS local derivado reconstruível, não sincronizar índice; respeitar limites/ranking. TTS sessão/posição real e privacidade; ações externas enviam apenas trecho selecionado com ação do usuário.
Room schema atual identificado: 16; migrações explícitas 1→16 com caminhos históricos, FTS derivado, highlightColor aditivo. Não fazer fallback destrutivo nem mudar schema por design. Testar upgrades e backup real protegido.

## Gate
JVM, migração, teste real Android, concorrência/restart, offline, cancelamento, dados antigos e duas instalações Drive. Os limites e detalhes de cada fase anterior estão preservados no histórico; revalidar código atual antes de alterar. Nunca transformar um status histórico de CI upstream em aprovação desta edição.


> Revisão normativa de 18/12/2026. [Documento anterior no histórico Git](https://github.com/felipeolimadev/material-expressive/blob/1c91de510b1aee8b2e891de73aefbda6568a9418/docs/CORE-RELIABILITY.md). As propostas anteriores não são instruções ativas.
