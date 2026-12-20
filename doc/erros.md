# Erros

## Como relatar um erro
Abra um issue com:
- **O que aconteceu** e **o que era esperado**.
- **Versão do app** e **versão do Fire OS** (Configurações → Meu Fire TV → Sobre).
- **Passos para reproduzir** e horário aproximado.
- **Logs** (sem PIN): `adb logcat -d -s KidLauncher > log.txt`.
- Se envolve tempo: configuração (janela/limites) e uso do dia.

## Política de logs
- Tag `KidLauncher`. Níveis: `E` erro, `W` situação anormal tratada, `I` decisões relevantes, `D` detalhes (só debug).
- **Nunca** registrar PIN, hash, nem dados pessoais.
- Log de uso (RF-16) é separado do Logcat e tem retenção curta.

## Tratamento de erros no app
- Erro interno → falha aberta (ADR-007) e registro do erro.
- Relógio inválido/config ambígua → falha fechada, com bloqueio e registro do motivo.
- Configuração corrompida → regra impossível, que bloqueia tudo, e nenhum app liberado (falha fechada, ADR-027); o adulto reconfigura pela tela de configurações. Uso do dia corrompido → conta o dia como esgotado.

## Erros conhecidos
ERR-001 — Fiscal conectado, mas sem eventos, depois de atualizar o app
Estado: aberto (causa NÃO VERIFICADA)
Sintoma: depois de `adb install -r`, o log mostra "guard connected", mas Home não leva ao menu e nada é registrado. Visto 2 vezes em 2026-12-19 (Fire OS 7.7.1.8).
Causa: não investigada. Desligar e religar só `accessibility_enabled` não resolve.
Contorno: reativar o serviço (`desenvolvimento.md` §5) e conferir apertando Home; se não levar ao menu, repetir a reativação.

ERR-002 — Fiscal não conecta depois de limpar os dados do app
Estado: aberto (causa NÃO VERIFICADA)
Sintoma: depois de `adb shell pm clear` no app, o serviço aparece habilitado nas configurações, mas `dumpsys accessibility` mostra a lista vazia; a reativação não resolve.
Causa: não investigada.
Contorno: reiniciar o stick (`adb reboot`); depois do reinício, o serviço conectou sozinho (2026-12-19).

Formato:
```
ERR-001 — Título
Estado: aberto | em análise | resolvido (versão)
Sintoma:
Causa:
Contorno:
```
