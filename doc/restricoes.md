# Restrições

## 1. Do dispositivo (Fire TV Stick 3ª gen, Fire OS 7.7.1.8)
- Base Android 9 (API 28). Hardware modesto.
- A Amazon já bloqueou launchers customizados em atualizações do Fire OS 7 (relatado desde a 7.2.7.3) e colocou ferramentas desse tipo em lista negra. Existe um método de privilégios de sistema para Fire OS 7/8, mas é exploit e **não está verificado** para a 7.7.1.8. Fora do projeto (ADR-013).
- Sem root, sem Device Owner. Logo não há como impedir desinstalação, reset de fábrica ou configurações por quem tem acesso total ao aparelho.
- O stick quase nunca reinicia: ele **acorda** do repouso. O gatilho de "ligar" é o acordar (a confirmar no Spike 1).
- O relógio vem da rede (sem RTC próprio). Sem internet, a hora pode estar errada (RF falha fechada).
- Atualizações do Fire OS podem mudar o comportamento. Consideram-se parte do risco.
- Permissões úteis concedíveis por ADB (a confirmar no aparelho): `WRITE_SECURE_SETTINGS`, acesso a estatísticas de uso, ativação do serviço de acessibilidade, acesso do listener de notificações.

## 2. De segurança
- Sem `INTERNET`. Sem rede de qualquer tipo.
- PIN só como hash; limitador de tentativas persistente. Ver `seguranca.md`.
- Nada de segredos, keystores, IPs, nomes ou dados pessoais no repositório.
- ADB mantido desligado quando não estiver em uso.

## 3. De escopo
- Fora: multi-perfil, multi-dispositivo, nuvem, controle pelo celular, filtragem de conteúdo dentro dos apps, música (futuro).
- Janelas de horário não atravessam a meia-noite.

## 4. Do que o sistema **não** garante
- Impedir reset de fábrica pelo controle, troca de entrada HDMI da TV, ou outro dispositivo conectado à TV.
- Impedir que um adulto técnico desfaça tudo (e isso é aceitável).
- Funcionar depois de uma atualização do Fire OS sem revalidação.

## 5. Para a IA (o que pode e o que não pode)
**Pode:** escrever código e testes; propor ADRs; pesquisar documentação oficial; explicar em termos de JS/React.
**Não pode, sem aprovação explícita:**
- adicionar dependência ou permissão;
- rodar `adb` no aparelho real, fazer push, alterar `main`;
- usar exploits, root, APIs ocultas ou reflexão em APIs não públicas;
- ler ou commitar segredos;
- inventar comportamento do Fire OS: sem evidência, marcar **NÃO VERIFICADO**;
- alterar decisões aceitas sem nova ADR;
- introduzir rede, telemetria ou analytics.

## 6. De UX
- Telas da criança: sem leitura, alvos grandes, foco visível, poucas opções.
- Nenhum fluxo trava a criança sem saída: sempre há um estado de bloqueio claro e o caminho ao menu.
