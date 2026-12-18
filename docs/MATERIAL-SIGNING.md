# Assinatura e publicação

Identidade exclusiva desta edição. Não reutilizar o keystore do Folio original, não comitar .jks/.p12, Base64, senhas ou tokens.

## CI
Secrets `MATERIAL_SIGNING_B64` (PKCS#12) e `MATERIAL_SIGNING_PASSWORD` (store/key), alias `material`. Decodificar em RUNNER_TEMP; faltar/invalidar secret deve falhar, sem fallback debug. Build local usa MATERIAL_SIGNING_KEYSTORE_PATH, MATERIAL_SIGNING_STORE_PASSWORD, MATERIAL_SIGNING_KEY_PASSWORD, MATERIAL_SIGNING_KEY_ALIAS. Tarefas JVM/previews não precisam da chave. OAuth é variável separada MATERIAL_GOOGLE_WEB_CLIENT_ID.

## Distribuição
Lint + assembleRelease, apksigner verify --verbose --print-certs e aapt package conferem APK. Publicar Material-Expressive.apk, Material-Expressive-signing.txt, SHA256SUMS.txt e galeria HTML ZIP quando gerada. Release aponta ao SHA compilado, nunca HEAD arbitrário. Se publish falhar HTTP 403, inspecionar permissão de contents e tag; recuperar artefato validado exato e publicar com identidade autorizada, verificando hash e alvo; registrar exceção. Não criar release de APK sem evidência de validação.
Verificar atualização em cima da versão distribuída: debug e release podem ter assinaturas diferentes. Não instruir desinstalação sem preservar dados e autorização. Documentar SHA-1 do certificado no registro OAuth e no asset de assinatura, nunca a chave privada.


> Revisão normativa de 18/12/2026. [Documento anterior no histórico Git](https://github.com/felipeolimadev/material-expressive/blob/1c91de510b1aee8b2e891de73aefbda6568a9418/docs/MATERIAL-SIGNING.md). As propostas anteriores não são instruções ativas.
