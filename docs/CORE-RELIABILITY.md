# Folio Core — P0 capture reliability

First implementation slice: exact validated URL reuse in the local repository (including redirect targets), serialized link capture, bounded retry for transient HTTP/I/O errors, cancellation propagation, nonempty extraction and atomic Room article/variant/outbox commit. Preserve the first successful engine, retain failed-engine diagnostics only when a readable article is committed, and keep the original HTML snapshot for reprocessing. Failed captures do not create an empty library row. Existing read/archived state is never reset by re-saving an exact URL. The Room schema is unchanged (DAO query only).

Three foreground attempts maximum. Retry only selected temporary HTTP responses and I/O failures; no TLS/protocol retry, no automatic wait for long Retry-After, no authentication/paywall bypass. HttpURLConnection remains bounded by existing connect/read timeouts; cancellation is checked between blocking reads (not instant during a blocked socket read). Deduplication is exact local URL matching, not tracking-parameter stripping, cross-device merge or canonical link detection.

A durable queue and rendered-page fallback are not yet implemented. Process death before the atomic commit still requires recapture; a crash between writing the snapshot and committing Room may leave an orphan for later cleanup. Images, asset persistence, and real-device Sync V2 validation remain subsequent tasks. OAuth is deliberately untouched.

Validation: unit retry-policy tests and Android repository regression tests added; CI FAST publishes after compilation, then runs unit tests and lint. Instrumentation tests must be run separately on a real or authorized emulator device. See TODO.md for open acceptance criteria.

## Checkpoint 16/12/2026 — captura durável e mídia

P0.2 agora possui journal Room e WorkManager, captura individual/manual/lote, estados observáveis, retry/cancelamento e aviso opt-in. CI 49820305351: 98 testes JVM aprovados; reinício físico ainda pendente. O parágrafo histórico acima descreve a primeira fase, não o estado atual.

P0.4 fase 1: OfflineImageCapture usa o diretório persistente já utilizado pelo SyncMediaStore, sem alterar Markdown original ou schema. Descobre somente imagens inline HTTPS compatíveis com a resolução existente. Seis tentativas de até 4 MiB por rodada; valida MIME/dimensões de raster, destinos públicos e redirects HTTPS, não envia cookies ou referrer. O relatório cobre apenas referências elegíveis, não prova completude do artigo. Ainda não ligado a captura/worker: validar testes, recuperação, armazenamento global, descarte e sync de mídia adquirida depois do commit.

Fase 1b: CI 49821482197 interrompido em compileDebugKotlin por uso de construtor SAM em Dns. Implementação explícita PublicMediaDns com upstream injetável, rejeição integral de respostas DNS mistas públicas/privadas e correção do filtro IPv4 excessivamente amplo; teste sem I/O externo preparado. Downloader permanece inativo até aprovação do CI.

Fase 2: mídia offline registra tarefa na transação do artigo link, migração 6→7, WorkManager independente em rede não tarifada, recuperação periódica e startup. Quota conservadora 256 MiB para novas aquisições, não limita restauração Drive existente. Resultado parcial não invalida texto. Ainda faltam limpeza, retomada de faltantes, sync tardio e teste físico.

Feedback de captura: build 175.1 (f529cb3) com animações aprovadas fisicamente pelo proprietário. Ajuste de permanência: sem dwell após sequência de sucesso (morph seguido de Waves no contrato .51); duração nominal Reference 4180ms e Elegant 1150ms após morph, escala MotionSettings respeitada, prazo recomendado pela acessibilidade pode ampliar. Fila/reduced continuam com confirmação de 2s, erro permanece manual. Não modifica salvamento, shaders, pin ou perfil óptico aprovado. Validação pendente.

P0.4 fase 3: recuperação limitada de imagens faltantes em novos jobs. WorkManager usa runAttemptCount (três rodadas no máximo por trabalho, backoff exponencial existente e rede não tarifada); cada rodada mantém os limites de seis tentativas e 24 MiB de payload por rodada, começa em referência rotativa e ignora cópias presentes. Persiste contagens reais após cada rodada; esgotamento mantém parcial, sem invalidar artigo. Não reabre automaticamente jobs parciais históricos; não garante baixar mais de 18 referências por trabalho. Reinício/constraints podem consumir tentativas sem download. Limpeza, retry explícito, indicador, sync tardio e testes físicos continuam pendentes.

Fase 3 validada em 49891692510: 115/115 JVM, mídia 9/9. Fase 4: retry explícito via CAS partial→pending, não reabre jobs completos ou ativos; consulta WorkManager único antes de aceitar, recuperável após interrupção entre journal e dispatch. Painel Ajustes > Imagens offline observa contagens e pagina cinco jobs parciais, não afirma completude do artigo. Sem migração Room. Teste de CAS e previews claro/escuro preparados; CI pendente. A publicação do APK ff19ff6 foi recusada por avanço de main (build e preflight passaram); canal permanece 175.1.

Backlog oficial desta entrega: https://github.com/felipeolimadev/Hub-by-NOUS/issues/133 (P0.4).
