# Changelog e evidência de release

Registro em português, factual e incremental. Manter o marcador histórico `<!-- NOUS-CHANGELOG-ENTRIES -->` por compatibilidade com tools/release_changelog.py; o nome não é requisito visual. Entrada: `- [id-único] [main] **Design:** descrição verificável.` Categorias: Novidades, Melhorias, Correções, Design, Desempenho, Problemas conhecidos. Trailer de commit `Changelog: id-único` para cada entrada. Não alterar silenciosamente notas já publicadas, não atribuir a esta edição testes do upstream; identificar evidência antiga como histórica. CI compara SHAs e agrupa entradas quando o gerador for utilizado; não assumir integração ativa se workflow não invocar o script. Documentação pura não exige novo APK. Mudança executável exige gates de VALIDATION e release verificado. Sem segredos ou dados pessoais.


> Revisão normativa de 18/12/2026. [Documento anterior no histórico Git](https://github.com/felipeolimadev/material-expressive/blob/1c91de510b1aee8b2e891de73aefbda6568a9418/docs/RELEASE-CHANGELOG.md). As propostas anteriores não são instruções ativas.

## Releases

- [ME-04-20261218] [main] **Correções:** Release `material-26-1` — limpeza de legado Haze/glass/Artefact no leitor sem mudança visual/interação; correção do separador Markdown (`___` exibido literal agora renderiza HorizontalDivider); CI aprovado (validate + android-regression + publish). APK assinado publicado em GitHub Releases (tag `material-26-1`, SHA256SUMS.txt incluído). Changelog: ME-04-20261218
