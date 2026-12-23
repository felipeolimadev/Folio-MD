# Licenças e atribuições — Material Expressive

> Documento de atribuição, não especificação de design. As licenças, inventário e avisos existentes são preservados; conferir dependências resolvidas antes de qualquer alteração.

Esta edição independente do Folio usa **Jetpack Compose + Material 3 Expressive oficial** como base de toda a interface, com layouts e composições específicos do app. Exceção autorizada em 23/12/2026: **Vitro** (vidro seletivo opt-in nos controles flutuantes). O renderer Markdown é código do próprio aplicativo sobre a AST de JetBrains Markdown. Não são dependências de runtime: NOUS Design System, Artefact, Haze, Backdrop, AndroidLiquidGlass, MaterialGlass, Kyant Shapes, LiquidTracker, bot-avatars, Lucide/Feather ou Compose Multiplatform Markdown Renderer.

## Dependências de runtime

| Componente | Uso | Licença |
|---|---|---|
| [AndroidX Jetpack Compose / Material 3 Expressive 1.5.0](https://github.com/androidx/androidx) | UI, Foundation, Graphics, Material, ícones, animações e texto | Apache-2.0 |
| [Vitro 0.1.0](https://github.com/itshedimisawi/vitro) | Vidro seletivo em controles flutuantes (`io.github.itshedimisawi:vitro:0.1.0`) | Apache-2.0 |
| [Klead 1.0.2](https://github.com/prof18/klead) | Extração e processamento de artigos | Apache-2.0 |
| [JetBrains Markdown 0.7.9](https://github.com/JetBrains/markdown) | Parser/AST; o renderer visual é mantido pelo app | Apache-2.0 |
| [Coil 3.6.0](https://github.com/coil-kt/coil) | Carregamento de imagens | Apache-2.0 |
| [AndroidSVG 1.4](https://github.com/BigBadaboom/androidsvg) | Decodificação SVG | Apache-2.0 |
| [OkHttp 4.12.0 / Okio](https://github.com/square/okhttp) | Rede e transporte HTTP | Apache-2.0 |
| [Room 2.8.5](https://developer.android.com/jetpack/androidx/releases/room) | Banco local | Apache-2.0 |
| [WorkManager 2.11.1](https://developer.android.com/jetpack/androidx/releases/work) | Trabalho persistente e sincronização | Apache-2.0 |
| [AndroidX Activity, Core, Lifecycle e Credentials](https://github.com/androidx/androidx) | Integração Android, ciclo de vida e autenticação | Apache-2.0 |
| [Kotlin / kotlinx.coroutines](https://github.com/JetBrains/kotlin) | Linguagem, corrotinas e bibliotecas de suporte | Apache-2.0 |
| [Google Identity googleid 1.1.1](https://developer.android.com/studio/terms) | Credenciais Google | Termos do Android SDK (não OSS) |
| [Google Play services Auth 21.5.1](https://developer.android.com/studio/terms) | Integração de autenticação Google | Termos do Android SDK (não OSS) |
| [Google Drive API](https://developers.google.com/workspace/drive/api/terms) | Serviço remoto appDataFolder; não é biblioteca embarcada | Termos do serviço |

O Compose BOM `2026.09.00` alinha os artefatos Compose. As versões diretas e transitivas exatas devem ser conferidas na árvore `debugRuntimeClasspath` produzida pelo Gradle quando as dependências mudarem. O app usa fontes SansSerif/Serif do sistema; não distribui arquivos de fontes de terceiros.

## Testes e ferramentas de desenvolvimento (não incluídos no leitor distribuído)

| Ferramenta | Licença |
|---|---|
| Gradle, Android Gradle Plugin 9.4.1, Kotlin 2.4.21, KSP | Apache-2.0 |
| [JUnit 4.13.2](https://junit.org/junit4/) | EPL-1.0 |
| [Robolectric 4.18.1](https://github.com/robolectric/robolectric) | MIT |
| [Roborazzi 1.82.0](https://github.com/takahirom/roborazzi) | Apache-2.0 |
| [OkHttp MockWebServer](https://github.com/square/okhttp) | Apache-2.0 |
| [AndroidX Test / Espresso](https://github.com/androidx/androidx) | Apache-2.0 |

O plugin Compose AI Preview 0.19.17 é usado somente durante o build para gerar previews; não fornece componentes de runtime e não é empacotado no APK.

## Avisos de terceiros distribuídos

Os avisos extraídos dos AARs oficiais Google Identity e Play services Auth ficam em `app/src/main/assets/folio_credits/` e são apresentados em Ajustes → Sobre → Licenças e créditos. `index.tsv` referencia somente avisos realmente usados pelo app. Não se atribui uma licença OSS ao Material Expressive/Folio como um todo.

Manutenção: atualizar esta lista e o índice/textos locais sempre que uma dependência ou asset distribuído mudar. O inventário é uma visão das dependências diretas e transitivas identificadas; a árvore resolvida por variante continua sendo a evidência de auditoria.
