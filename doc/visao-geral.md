# Visão geral

## Problema
A TV do quarto da criança usa um Fire TV Stick com a tela inicial da Amazon: muitos apps, anúncios e conteúdo pago que a criança não deveria ver. O adulto quer controlar o que ela assiste e por quanto tempo, sem depender de vigilância constante.

## Objetivo
Um app Android TV que faz o stick se comportar como uma "TV de criança":
1. Ao ligar/acordar, abre direto o **Wholphin**, o app principal (conteúdo curado pelo adulto na conta dela). O Moonfin continua disponível no menu, como app secundário (ADR-024).
2. Home ou Voltar na tela inicial do Wholphin leva a um **menu simples** com poucos apps grandes.
3. **Restringe** horário e tempo de uso, de forma geral e por app.
4. Configuração só pelo adulto, com **PIN**.

## Pessoas
- **Usuária (criança)**: ainda não sabe ler. Usa o controle remoto (D-pad, OK, Voltar, Home). Interface sem texto.
- **Operador (adulto)**: configura, define o PIN, libera tempo extra.
- **Desenvolvedor**: dev JS/TS que não conhece Kotlin; usa IA para escrever o código e precisa entendê-lo.

## Ambiente
- Fire TV Stick 3ª geração, Fire OS 7.7.1.8 (base Android 9, API 28).
- Apps: Wholphin (principal), Moonfin, Disney+, YouTube.
- Repositório público no GitHub.

## Princípios
1. **Simples para a criança**, previsível e sem frustração.
2. **Seguro por projeto**: nada depende de segredo; sem rede.
3. **Falha de forma segura e previsível** (ADR-007).
4. **Testável**: regra de tempo é lógica pura com relógio injetado.
5. **Verificado no aparelho**: não assumir comportamento do Fire OS.

## Não-objetivos (por ora)
- Não é um produto de controle parental genérico, nem multi-dispositivo, nem multi-perfil.
- Sem controle remoto pelo celular, sem nuvem, sem contas.
- Não impede reset de fábrica, desinstalação por quem tem acesso total, nem troca de entrada HDMI da TV (`doc/restricoes.md`).
- Não filtra o conteúdo *dentro* dos apps (isso é feito nas contas/perfis de cada app).
- Música (ex.: integração com Spotify) é ideia futura, fora do escopo.
