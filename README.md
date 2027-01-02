# Controle de Entregas

App simples para acompanhar compras online que ainda vão chegar.

**Abrir:** https://jbcanto-wq.github.io/Entregas-/

**[⬇️ Baixar o app Android (APK)](https://github.com/jbcanto-wq/Entregas-/releases/latest/download/entregas.apk)**

## Instalar no celular
Abra o link no Chrome e toque em **⋮ → Adicionar à tela inicial** (ou **Instalar app**).
No iPhone, use o Safari: **Compartilhar → Adicionar à Tela de Início**.

## O que faz
- Cadastra compras por loja, com previsão, valor, código de rastreio e link
- Status: Comprado → Enviado → Saiu para entrega → Entregue
- Destaca entregas atrasadas
- Funciona sem internet depois do primeiro acesso
- Backup e restauração em arquivo

Na versão web o status é atualizado à mão: ela não consulta lojas nem transportadoras.

## App Android
Baixe o `entregas.apk` em **Releases**. A pasta `android/` rastreia pela API do [PacoteVício](https://pacotevicio.dev) (chave própria, em **Ajustes**), avisa em segundo plano a cada 2h (das 7h às 23h) e lembra quando a compra chega hoje.

- Cobre Correios, AliExpress/Cainiao, Shopee, J&T, Anjun, Total Express e Jadlog. Loggi não é coberta.
- Para trazer dados do app web: **Fazer backup** lá e **Restaurar backup** aqui.
- Com os Secrets `KEYSTORE_BASE64` e `KEYSTORE_PASSWORD` configurados, o APK atualiza por cima do anterior. Na troca da chave antiga (ou sem os Secrets), faça backup e desinstale antes.

## Seus dados
Ficam só no seu aparelho. Limpar os dados do navegador apaga tudo, então faça backup.

## Como melhorar
1. Faça um **fork** deste repositório
2. Edite os arquivos (`index.html` tem o app inteiro)
3. Abra um **pull request**

## Meus outros apps

- [Fórmula 1 em Português](https://github.com/jbcanto-wq/formula-1-em-portugues): acompanhe a F1
- [MegaCheck](https://github.com/jbcanto-wq/megacheck): confira jogos da Mega-Sena e Lotofácil

Licença [MIT](LICENSE).
