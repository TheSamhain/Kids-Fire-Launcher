# Guia rápido: Kotlin/Android para quem vem de JS/React

## Tradução de conceitos
| JS / React / RN | Kotlin / Compose / Android |
|---|---|
| `const` / `let` | `val` / `var` |
| `interface` / `type` (objeto) | `data class` |
| união de tipos `A \| B` | `sealed interface` (+ `when` exaustivo) |
| `x?.y ?? z` | `x?.y ?: z` |
| `async/await`, Promise | `suspend fun`, coroutines |
| Observable / stream | `Flow` / `StateFlow` |
| `useState` | `remember { mutableStateOf(...) }` |
| `useEffect` | `LaunchedEffect` / `DisposableEffect` |
| props | parâmetros de uma função `@Composable` |
| re-render | recomposição |
| store (Redux/Zustand) | `ViewModel` + `StateFlow` |
| `package.json` | `build.gradle.kts` + `gradle/libs.versions.toml` |
| `npm run` | `./gradlew <tarefa>` |
| Jest | JUnit (+ coroutines-test) |
| ESLint/Prettier | ktlint / detekt |
| permissões em `app.json` | `AndroidManifest.xml` |
| Metro / hot reload | Compose Preview, Apply Changes |
| `console.log` | `Log.d("KidLauncher", ...)` e Logcat |
| módulo singleton (`export const x = {...}`) | `object X { ... }` (ex.: `KnownApps`, `AppCatalog`) |
| `localStorage` | `SharedPreferences` (o `Repository` guarda texto lá) |
| tratar o botão Voltar (`popstate`, `BackHandler` do RN) | `BackHandler { ... }` dentro de um `@Composable` |

## Conceitos Android que aparecem aqui
- **Activity**: uma tela. `MenuActivity`, `BlockActivity`, `SettingsActivity`.
- **Service**: código que roda sem tela. `AccessibilityService` e `NotificationListenerService` são serviços especiais que o sistema liga (e o adulto/ADB ativa).
- **BroadcastReceiver**: reage a eventos do sistema (boot, mudança de hora).
- **Intent**: mensagem para abrir telas/apps (`startActivity`).
- **Manifest**: declara telas, serviços, receivers e **permissões**. É o primeiro lugar para checar segurança.
- **Permissões especiais**: algumas só se concedem nas configurações do sistema ou por ADB.
- **ADB**: ponte entre PC e aparelho (instalar, logs, conceder permissões).
- **Logcat**: console do Android (`adb logcat`).
- **DataStore**: armazenamento chave-valor tipado (como um `AsyncStorage` melhor).
- **MediaSession**: como apps de vídeo/áudio expõem estado de reprodução ao sistema (parecido com o `navigator.mediaSession` do navegador). Para ler as sessões de outros apps, o nosso precisa ser um **NotificationListenerService** habilitado: é o "crachá" exigido pelo `MediaSessionManager.getActiveSessions`, mesmo sem ler nenhuma notificação.
- **`PlaybackState`**: posição e estado só são enviados quando algo muda; entre os avisos, a posição é estimada por `posição + tempo decorrido × velocidade` (`PlaybackMath`).
- **Gradle**: sistema de build; módulos (`:core-policy`, `:app`) são "pacotes" internos.
- **Source sets (`src/main`, `src/debug`, `src/test`)**: pastas por variante de build, como arquivos `.dev.ts` que só entram no bundle de desenvolvimento. O que está em `src/debug/` (código, manifest, recursos) só vai para o APK de debug; `src/test/` roda na JVM (como Jest, sem aparelho); `src/androidTest/` roda no emulador.
- **`testImplementation`**: dependência só de teste, como `devDependencies`; não entra no APK.

## Ordem sugerida de estudo (≈ 2–3 h antes de revisar código)
1. Sintaxe básica de Kotlin: `val/var`, funções, `data class`, `when`, nulos (`?`, `?:`).
2. `sealed interface` e `when` (o `Decision` do motor usa isso).
3. Coroutines e `Flow` (só o essencial).
4. Compose: função `@Composable`, estado, listas, foco por D-pad.
5. Ciclo de vida de Activity e noção de Service.

## Como ler o motor sem dominar Kotlin
Abra `core-policy/src/test`: cada teste descreve uma situação e a decisão esperada. Depois leia `PolicyEngine.evaluate` com os cenários de `requisitos.md` ao lado.

## Glossário do projeto
- **Fiscal**: o serviço de acessibilidade que observa e impõe regras.
- **Motor**: `PolicyEngine`, lógica pura de decisão.
- **Janela**: período do dia em que o uso é permitido.
- **Limite diário**: tempo total permitido por dia.
- **Prorrogação**: tempo extra, automática (fim do conteúdo) ou manual (PIN).
- **Falha aberta/fechada**: o que acontece se algo der errado (ADR-007).
- **Spike**: protótipo descartável para validar uma hipótese.
