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
- Armazenamento corrompido → restaurar padrões seguros (sem apps liberados além dos 3) e avisar o adulto na próxima abertura da configuração.

## Erros conhecidos
_Nenhum registrado ainda._ Formato:
```
ERR-001 — Título
Estado: aberto | em análise | resolvido (versão)
Sintoma:
Causa:
Contorno:
```
