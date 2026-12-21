# Testes

## Estratégia
1. **Motor (`:core-policy`)**: maior parte do esforço. JUnit + relógio falso. Roda na JVM, sem emulador.
2. **Camada Android**: Robolectric/instrumentados para repositórios, PIN, serviços (quando possível).
3. **UI**: testes de Compose para foco por D-pad e telas principais.
4. **No aparelho**: roteiro manual no emulador Android TV (API 28) e **no stick real** para Home, Voltar, wake e redirecionamento.

Regra: **teste primeiro**. Mudou regra de negócio → atualizar `requisitos.md` (cenários) e os testes.

## Testes de tela (Compose UI test)
- Ferramenta: testes de UI do Compose (`androidx.compose.ui:ui-test-junit4`, já no catalog) rodados no emulador Android TV API 28 com `./gradlew connectedDebugAndroidTest`.
- Chave do projeto em `AGENTS.md`: **desabilitado**. A IA só roda a pedido de quem está como "sim" em `doc/desenvolvedores.md` (ADR-016). Nenhuma automação sobe o emulador.
- Elementos que o teste precisa achar recebem `Modifier.testTag("...")` (em inglês), em vez de depender de texto: as telas da criança quase não têm texto.
- Tela alterada que não pôde ser testada no emulador entra em "Telas sem teste de tela" abaixo, para teste futuro.
- Teste de tela muda só junto com a alteração da tela que o gerou; nunca é contornado (`doc/restricoes.md` §7).

### Telas sem teste de tela
- Tela inicial provisória (`HomeScreen`): testes escritos em `app/src/androidTest/.../HomeScreenTest.kt` e compilando, mas ainda não rodados no emulador (não solicitado). Registrada em 2026-12-19. Ela não é mais usada pelo `MainActivity` desde a v1.
- v1 (2026-12-19, KAN-5), sem teste de tela (chave desabilitada). Todas foram verificadas à mão no stick:
  - `MenuScreen` (grade, 🔒, instrução da primeira instalação);
  - `BlockActivity`;
  - `AdultActivity` (`PinPad`, prorrogação);
  - `SettingsScreen` (grade de apps, detalhe do app, Voltar com mudanças pendentes);
  - `WarningOverlay`.

## Testes do motor (`:core-policy`)
- JUnit 4.13.2 em `core-policy/src/test/`. Rodam com `./gradlew :core-policy:test` (ou `./gradlew test`), sem emulador.
- `PolicyEngineTest`: cenários de `requisitos.md` (1–10, 15–18) e aviso prévio. `TimeRuleTest`: validação e janela. `UsageAccountantTest`: soma do uso, virada do dia e crédito. `ClockGuardTest`: relógio inválido. `CountingPolicyTest`: o que conta como uso (ADR-025).

## Testes de JVM do `:app`
- JUnit 4.13.2 (`testImplementation`, ADR-023) em `app/src/test/`. Rodam com `./gradlew test`, sem emulador. Usos:
  - `RedirectDeciderTest` (Spike 1) e `PlaybackMathTest` (Spike 2);
  - v1, só para a lógica pura (o que toca o Android é verificado no stick):
    - `GuardCoreTest`: fiscal, redirecionamento, acordar, contagem, aviso, bloqueio, pausa e relógio;
    - `ForegroundClassifierTest`;
    - `PinHasherTest` e `PinAttemptLimiterTest`;
    - `SettingsCodecTest` e `UsageCodecTest`;
    - `AppCatalogTest`: grade e menu dinâmicos;
    - `SettingsEditorTest`: controles e edição por app.

## Processo (hook e scripts de IA)
- `bash .claude/hooks/__tests__/bloquear-commit.test.sh`: testes do hook que bloqueia commit direto. Ainda fora do `./gradlew test` (pendência).

## Motor: casos obrigatórios
Todos os cenários da tabela de `requisitos.md` mais:
- Janela só com início; só com fim; ambos; nenhum.
- Fim ≤ início, valores fora de 00:01–23:59, limite zero ou negativo → inválido.
- Limite geral e do app: precedência pela mais restritiva.
- Tempo no menu não consome nada.
- Virada de dia à 00:00 zera o uso; uso persistido do dia anterior ignorado.
- Tempo só conta com vídeo tocando: pausa, navegação no app e menu não consomem (RF-10).
- Prorrogação automática (adiada, ADR-025): limites X (≤ X permite, > X bloqueia), sair do conteúdo, app sem permissão de prorrogação, vale/não vale para janela.
- Prorrogação manual: crédito, expiração, uso fora da janela.
- Relógio inválido, salto negativo, mudança de fuso/hora.
- Reinício no meio de uma sessão (persistência).
- Troca rápida entre apps; app desconhecido; pacote nulo.
- Propriedades (se usar property-based): nunca permite fora da janela geral; nunca excede o limite sem prorrogação.

## Segurança
- Teste unitário: PIN armazenado ≠ PIN em texto; verificação com PIN certo/errado; bloqueio progressivo persiste após "reinício".
- CI: falhar se o manifest contiver `android.permission.INTERNET`.
- Busca automatizada de padrões de segredo; verificação de que logs não contêm o PIN.

## Roteiro manual no aparelho (resumo)
| Caso | Esperado |
|------|----------|
| Acordar o stick depois da logo da Amazon | Abre Wholphin (ou bloqueio) |
| Home dentro do Wholphin/Moonfin/Disney+/YouTube | Menu do app |
| Voltar na raiz do Wholphin | Menu do app |
| Abrir Settings ou Appstore pelo caminho possível | Redirecionado |
| Tempo acaba durante reprodução | Aviso → bloqueio (RF-13 adiado, ADR-025) |
| Reiniciar o stick no meio do dia | Uso do dia preservado |
| Mudar a hora do aparelho | Bloqueia |
| Matar o app | Falha aberta (Home Amazon) |
| Abrir app instalado e não liberado (ex.: Pluto TV) | Menu do app |
| Configuração: liberar app na grade, marcar "abrir ao ligar", salvar | App no menu (app inicial primeiro); acordar abre o app inicial |
| Configuração: mudar algo e apertar Voltar | 1º Voltar avisa e foca Salvar; 2º sai sem salvar |
| Bloqueado: 🔑 → PIN → +10 min (opções 10 a 60) | Menu sem 🔒; crédito aparece na configuração |

## CI mínimo (GitHub Actions)
- `./gradlew test` e `lint` (+ `ktlintCheck`, `detekt` quando configurados).
- `./gradlew assembleDebug`.
- Verificação do manifest (sem `INTERNET`).
- Dependency review e secret scanning.
- Branch protection: `main` só recebe PR com CI verde.

## Convenções
- **Nome do teste em inglês**, descrevendo o cenário: `blocksWhenOutsideGeneralWindow`. Use camelCase (nomes com crases e espaços dão problema em testes instrumentados no Android antigo).
- **Todo teste tem comentários em português** com:
  - **O quê**: o que o teste verifica.
  - **Por quê**: o requisito, cenário ou risco por trás (ex.: `RF-09`, cenário 5 de `requisitos.md`).
  - Estrutura **Dado / Quando / Então** comentada nos passos.
- O comentário explica a intenção, não repete o código. Se o teste falhar daqui a seis meses, quem ler deve entender o que se perdeu e por que importava.
- Mensagens de asserção e de exceção nos testes em inglês, como no resto do código.
- Nunca usar o relógio real nos testes do motor.

### Exemplo (ilustrativo; nomes de helpers podem mudar)
```kotlin
// O quê: verifica que o app é bloqueado antes do início da janela geral.
// Por quê: RF-07 e cenário 1 de requisitos.md. A criança não pode assistir
//          fora do horário definido pelo adulto; um erro aqui libera a TV de madrugada.
@Test
fun blocksWhenOutsideGeneralWindow() {
    // Dado: janela geral 10:00–19:00 e relógio falso marcando 09:59
    val clock = FakeClock(now = at("09:59"))
    val config = configWith(general = window(start = "10:00", end = "19:00"))

    // Quando: o motor avalia o Wholphin em primeiro plano
    val decision = evaluate(config, emptyUsage(), foreground("wholphin"), clock)

    // Então: bloqueia porque está fora da janela geral
    assertEquals(Decision.Block(BlockReason.OutsideWindow), decision)
}
```
