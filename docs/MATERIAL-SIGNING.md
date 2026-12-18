# Assinatura — Material Expressive

O Material Expressive tem identidade de assinatura própria. Não reutilize o keystore de produção do Folio original nem comite arquivos `.jks`/`.p12` ou senhas.

## GitHub Actions

Configure estes secrets no repositório `felipeolimadev/material-expressive`:

- `MATERIAL_SIGNING_B64`: conteúdo Base64 do keystore PKCS#12 (`.p12`).
- `MATERIAL_SIGNING_PASSWORD`: senha do keystore e da chave.

O alias esperado é `material`. O workflow decodifica o keystore em `$RUNNER_TEMP`, executa `lintRelease`/`assembleRelease`, valida a assinatura com `apksigner`, publica `Material-Expressive-signing.txt` com os fingerprints SHA-1/SHA-256 e confirma o `applicationId` com `aapt` antes de publicar o APK. A distribuição falha se o secret estiver ausente, vazio ou inválido; não há fallback silencioso para a chave debug.

## Build local

Para tarefas que geram APK, configure `MATERIAL_SIGNING_KEYSTORE_PATH`, `MATERIAL_SIGNING_STORE_PASSWORD`, `MATERIAL_SIGNING_KEY_PASSWORD` e `MATERIAL_SIGNING_KEY_ALIAS`. As tarefas exclusivamente JVM/previews não exigem keystore.

A variável `MATERIAL_GOOGLE_WEB_CLIENT_ID` é separada da assinatura e configura o Web OAuth client usado pelo login Google/Drive. Consulte [DRIVE-SYNC.md](DRIVE-SYNC.md) para registrar o applicationId e SHA-1 corretos.
