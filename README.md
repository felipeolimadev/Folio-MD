# Material Expressive

Edição independente do Folio para Android. Uma biblioteca pessoal local-first para capturar, organizar, ler e reencontrar conhecimento, com interface **Material 3 Expressive oficial** e leitura editorial tranquila.

## Experiência
- Biblioteca com agrupamento tonal, filtros claros, miniaturas e busca integrada; notas e arquivo com identidade consistente.
- Leitor com tipografia editorial ajustável, índice, busca, seleção, destaques, narração e progresso contextual.
- Captura manual/compartilhada, fila durável, mídia offline e backup/sincronização Drive opcionais. A configuração OAuth e a validação física de sync são separadas.
- A direção de redesign é uma especificação, não uma declaração de funcionalidades visuais já entregues.

## Arquitetura
Kotlin + Jetpack Compose, Material 3 Expressive 1.5.0 (catálogo Gradle é fonte de versões), Room, WorkManager, Klead e renderer próprio sobre JetBrains Markdown. Coil/AndroidSVG para imagens; nenhuma biblioteca de componentes de terceiros. Application ID: `com.felipeolimadev.folio.materialexpressive`. Instala separadamente do Folio original; não compartilha automaticamente seus dados ou assinatura.

## Documentação
| Documento | Finalidade |
|---|---|
| [AGENTS](AGENTS.md) | Regras de trabalho |
| [DESIGN](docs/DESIGN.md) | Fundação visual |
| [SCREEN-SPEC](docs/SCREEN-SPEC.md) | Especificação por tela |
| [MOTION](docs/MOTION.md) | Interações e transições |
| [VALIDATION](docs/VALIDATION.md) | Critérios e evidências |
| [TODO](TODO.md) | Roadmap ordenado |
| [CORE-RELIABILITY](docs/CORE-RELIABILITY.md) | Captura, persistência, leitor |
| [DRIVE-SYNC](docs/DRIVE-SYNC.md) | Contratos e OAuth |
| [MATERIAL-SIGNING](docs/MATERIAL-SIGNING.md) | Assinatura e distribuição |
| [THIRD_PARTY](THIRD_PARTY.md) | Licenças |
| [CHANGELOG](CHANGELOG.md) | Histórico |

## Build
Use [GitHub Actions](https://github.com/felipeolimadev/material-expressive/actions/workflows/material-android.yml), workflow_dispatch em main. JVM/Roborazzi, galeria HTML, lintRelease, assembleRelease e verificação de assinatura; regressão Android em job paralelo. Leia o resultado de cada job, não confunda publicação com aprovação do emulador. Acesse [Releases](https://github.com/felipeolimadev/material-expressive/releases). APK de release exige chave própria; login Drive requer cliente OAuth próprio. Não desinstale uma versão para contornar conflito de assinatura sem proteger a biblioteca.


> Revisão normativa de 18/12/2026. [Documento anterior no histórico Git](https://github.com/felipeolimadev/material-expressive/blob/1c91de510b1aee8b2e891de73aefbda6568a9418/README.md). As propostas anteriores não são instruções ativas.
