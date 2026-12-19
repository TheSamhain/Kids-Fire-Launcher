---
name: revisar
description: Envia a tarefa atual ao revisor independente, que aprova e commita ou reprova com a lista de falhas.
argument-hint: "[observações]"
disable-model-invocation: true
---

# /revisar

Prepare a entrega da tarefa atual e delegue ao subagente `revisor-commit`. Você é o implementador: não aprove, não commite e não faça push.

Argumentos recebidos: $ARGUMENTS

## 1. Conferir o estado

- Rode `git status --short`, `git branch --show-current` e `git diff HEAD`.
- Sem mudanças: informe e pare.
- Em outra branch que não a principal: siga nela, mesmo que a tarefa seja diferente da que criou a branch (ADR-022).
- Na branch principal: pare e proponha o nome de uma branch própria: `tipo/KAN-<número>/descricao-curta` com ticket (chave em maiúsculas), ou `tipo/descricao-curta` sem ticket (ADR-021).
- Com ticket e branch fora desse formato: avise e proponha renomear com `git branch -m` se a branch ainda não foi enviada ao remoto; se já foi, pergunte ao desenvolvedor.
- Coloque em stage somente os arquivos da tarefa, um a um, sem `git add -A` nem `git add .`. Se houver mudanças de outra tarefa ou de origem incerta, pergunte antes de incluir.

## 2. Verificar

Rode `./gradlew test`, o lint e os testes do hook (`bash .claude/hooks/__tests__/bloquear-commit.test.sh`) quando a tarefa tocar `.claude/`, conforme o `AGENTS.md`. Separe os erros novos dos que já existiam. Não rode testes instrumentados (`connectedDebugAndroidTest`), emulador nem `adb` sem pedido do desenvolvedor.

## 3. Montar a delegação

Preencha todos os campos. O ticket do Jira é opcional (ADR-018): use o que o desenvolvedor passou na tarefa ou nos argumentos, ou "nenhum". Nunca invente ticket. O que não estiver na conversa nem no repositório, pergunte ao desenvolvedor. Não invente permissão nem resultado.

```
Pedido original:
Ticket: KAN-<número> | nenhum
Tipo e escopo:
Mensagem de commit proposta:
Arquivos da tarefa:
Decisões:
Verificações (comando e resultado):
Testes alterados e permissão:
Contornos de teste aprovados (um por contorno):
Em fix, falha antes e passagem depois:
Impacto em doc/seguranca.md (PIN, acessibilidade, manifest, permissões):
Status dos testes de tela: não solicitado | rodado a pedido de <apelido> | rodado automaticamente
```

Use "nenhum" ou "não se aplica" quando for o caso. Entregue fatos, sem defender a aprovação.

## 4. Delegar

Chame o subagente `revisor-commit` com a delegação e aguarde o resultado. Não revise em paralelo nem altere o stage enquanto ele trabalha.

## 5. Encerrar

- **Aprovado:** informe o hash e a mensagem do commit.
- **Reprovado:** mostre as falhas. Corrija as que estão no escopo da tarefa, refaça as verificações, atualize o stage e delegue de novo. Se a correção exigir decisão, mudança de teste existente ou arquivo fora do escopo, pergunte antes.
