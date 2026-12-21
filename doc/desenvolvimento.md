# Desenvolvimento

Setup da máquina, configuração de cada clone, comandos, emulador e deploy no stick. Regras de trabalho ficam no `AGENTS.md`; estratégia de testes em `testes.md`.

## 1. Setup da máquina
| Item | Para quê | Como conferir |
|---|---|---|
| Android Studio | IDE, SDK, emulador e o JDK embutido (JBR) | abrir o projeto e sincronizar o Gradle |
| JDK (o do Android Studio) | rodar `./gradlew` no terminal | `"$JAVA_HOME/bin/java" -version` |
| Android SDK | build; caminho em `local.properties` (`sdk.dir`), gerado pelo Android Studio e **não versionado** | arquivo existe na raiz |
| `jq` | hook do Claude Code (`.claude/hooks/bloquear-commit.sh`). Sem ele o hook avisa e libera; o gate do git continua | `jq --version` |
| `git` e `bash` | scripts de `scripts/ia/` e gate de commit (Linux/macOS; no Windows, Git Bash ou WSL) | `git --version` |

`JAVA_HOME` no terminal (Linux, instalação padrão em `/opt`). Sem isso o `./gradlew` falha com "JAVA_HOME is not set":
```bash
# ~/.bashrc
export JAVA_HOME=/opt/android-studio/jbr
```
Depois, `source ~/.bashrc` ou abra um terminal novo. No Android Studio isso não é necessário: ele usa o JBR sozinho.

## 2. Configuração de cada clone (uma vez)
```bash
git config core.hooksPath .githooks   # gate de commit
git config ia.gate true
chmod +x scripts/ia/*.sh .githooks/pre-commit .claude/hooks/*.sh
```
- Crie `doc/desenvolvedores.local.md` (ignorado pelo git) ligando seus e-mails do `git config user.email` ao seu apelido em `doc/desenvolvedores.md`. Modelo:
  ```markdown
  | E-mails do git (separados por ;) | Apelido |
  | --- | --- |
  | voce@exemplo.com; outro@exemplo.com | seu-apelido |
  ```
- Confira com `bash scripts/ia/status.sh`: deve mostrar o seu apelido, nunca o e-mail.
- O gate usa `core.hooksPath`. Se algum dia entrar outra ferramenta de hooks (ex.: Husky), escolha uma e registre em `decisoes.md`.

## 3. Comandos
| Comando | O que faz | Quando |
|---|---|---|
| `./gradlew test` | testes de JVM (motor e unitários) | sempre, antes de pedir revisão |
| `./gradlew :core-policy:test` | só o motor (quando o módulo existir) | ciclo rápido de TDD |
| `./gradlew lint` | lint do Android | antes de pedir revisão |
| `./gradlew assembleDebug` | gera `app/build/outputs/apk/debug/app-debug.apk` | para instalar no emulador/stick |
| `./gradlew connectedDebugAndroidTest` | testes de tela (Compose UI test) no emulador | **só a pedido** (chave do projeto desabilitada) |
| `bash .claude/hooks/__tests__/bloquear-commit.test.sh` | testes do hook do Claude Code | ao tocar `.claude/hooks/` |
| `bash scripts/ia/status.sh` | desenvolvedor da sessão e status dos testes de tela | início de sessão |

`ktlintCheck` e `detekt` ainda não estão configurados (dependência nova exige aprovação do dono).

## 4. Emulador Android TV
- AVD de referência: **Android TV, API 28 (Android 9), x86**, a mesma base do Fire OS 7. No Android Studio: Device Manager → Create Virtual Device → categoria *TV* → imagem *Pie (API 28) Android TV*.
- O emulador consome bastante memória: nenhuma automação o liga (`restricoes.md` §7). Suba manualmente quando for testar.
- O emulador não é Fire OS: launcher da Amazon, wake e redirecionamento só valem quando verificados no stick (`spikes.md`).

## 5. Deploy no Fire TV Stick
> Só o dono roda `adb` no aparelho real. A IA nunca roda sem pedido explícito.

1. Ativar a depuração ADB no stick (verificado no Fire OS 7.7.1.8, Spike 0): Configurações → Minha Fire TV → Sobre → clicar várias vezes no nome do aparelho para liberar as Opções do desenvolvedor → ativar *Depuração ADB*. Na primeira conexão, aceitar na TV o aviso para permitir a depuração (visto no Spike 0).
2. Descobrir o IP do stick na rede local (verificado no Spike 0: Configurações → Minha Fire TV → Sobre → Rede). **Nunca** registre o IP no repositório.
3. Instalar e acompanhar. O `adb` vem com o Android Studio em `~/Android/Sdk/platform-tools` (não instale outro pelo `apt`: dois servidores adb de versões diferentes derrubam um ao outro). Coloque essa pasta no `PATH`. Se o adb roda numa máquina remota (ex.: VM no NAS), ela precisa estar na mesma sub-rede do stick, e o acesso a partir de outro computador é por túnel SSH (`ssh -L 5037:localhost:5037 …`), nunca abrindo a porta 5037 na rede.
   ```bash
   adb connect <IP>:5555
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   adb logcat -s KidLauncher
   ```
4. Ativar o fiscal e o leitor de reprodução (verificado no stick, 2026-12-19). Não há tela do Fire OS para isso; é por ADB:
   ```bash
   adb shell settings put secure enabled_accessibility_services com.leonoro.kidsfirelauncher/com.leonoro.kidsfirelauncher.enforcement.GuardService
   adb shell settings put secure accessibility_enabled 1
   adb shell cmd notification allow_listener com.leonoro.kidsfirelauncher/com.leonoro.kidsfirelauncher.enforcement.PlaybackListener
   ```
   **Depois de cada `adb install -r`**, reative o fiscal (ERR-001): `adb shell settings put secure enabled_accessibility_services '""'`, espere uns 3 s e rode as duas primeiras linhas acima. Confira apertando Home: deve abrir o menu do app. Se não abrir, repita. Depois de `pm clear`, só reiniciar o stick resolveu (ERR-002). Evite ligar e desligar o serviço muitas vezes seguidas (RescueParty, `pendencias.md`).
   Primeiro uso: no menu, aperte Menu (≡) 3 vezes, crie o PIN e libere os apps na grade da configuração.
5. **Desligar a depuração ADB** ao terminar (`restricoes.md` §2, `seguranca.md`).

## 6. Variáveis de ambiente e credenciais
- O app **não tem** variáveis de ambiente nem credenciais: não há rede (sem `INTERNET`, ADR-010), API ou conta.
- A única variável de máquina é `JAVA_HOME` (seção 1).
- Assinatura de release ainda não definida (pendência): o keystore e a senha **nunca** entram no repositório (`.gitignore` já ignora `*.jks` e `*.keystore`).

## 7. Ambientes
| Ambiente | O que é |
|---|---|
| Teste | JVM (`./gradlew test`) e emulador Android TV API 28 |
| "Produção" | o stick real na TV da criança. Mexer nele (adb, instalar) só pelo dono |
