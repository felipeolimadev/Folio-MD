# Changelog e evidência de release

Registro em português, factual e incremental. Manter o marcador histórico `<!-- NOUS-CHANGELOG-ENTRIES -->` por compatibilidade com tools/release_changelog.py; o nome não é requisito visual. Entrada: `- [id-único] [main] **Design:** descrição verificável.` Categorias: Novidades, Melhorias, Correções, Design, Desempenho, Problemas conhecidos. Trailer de commit `Changelog: id-único` para cada entrada. Não alterar silenciosamente notas já publicadas, não atribuir a esta edição testes do upstream; identificar evidência antiga como histórica. CI compara SHAs e agrupa entradas quando o gerador for utilizado; não assumir integração ativa se workflow não invocar o script. Documentação pura não exige novo APK. Mudança executável exige gates de VALIDATION e release verificado. Sem segredos ou dados pessoais.


> Revisão normativa de 18/12/2026. [Documento anterior no histórico Git](https://github.com/felipeolimadev/material-expressive/blob/1c91de510b1aee8b2e891de73aefbda6568a9418/docs/RELEASE-CHANGELOG.md). As propostas anteriores não são instruções ativas.

## Releases

- [ME-04-20261218] [main] **Correções:** Release `material-26-1` — limpeza de legado Haze/glass/Artefact no leitor sem mudança visual/interação; correção do separador Markdown (`___` exibido literal agora renderiza HorizontalDivider); CI aprovado (validate + android-regression + publish). APK assinado publicado em GitHub Releases (tag `material-26-1`, SHA256SUMS.txt incluído). Changelog: ME-04-20261218

- [material-expressive-me05-20261218-01] [main] **Melhorias e correções:** Release `material-37-1` (run `50360584518`, SHA `a491191`). Inclui o endurecimento do renderer Markdown e ME-05: rótulos de fonte corretos, wrap responsivo em 320dp/200%, estado selecionado e regressões de tipografia/seleção. `validate`, `android-regression` e `publish` aprovados. APK `1.0.19-ci.37.1`, versionCode `37001`, 12.309.406 bytes; assinatura v2 verificada; SHA-256 `1d43ddcbf1de711646c5a72e2e61a68af9338748803632a3ec12eacf13e711dc`; certificado SHA-1 `1dba0d71f2a48fb747a7a1821e0d383181296994`. Galeria HTML/Roborazzi, signing.txt e SHA256SUMS incluídos. Limitação conhecida: sem `MATERIAL_GOOGLE_WEB_CLIENT_ID`, o build é offline-only e Google Drive não autentica/sincroniza. Smoke físico POCO pendente por indisponibilidade do dispositivo. Changelog: material-expressive-me05-20261218-01
