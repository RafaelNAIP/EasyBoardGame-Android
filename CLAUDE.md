# EasyBoardGame Android — regras de trabalho

App Android nativo do EasyBoardGame. O servidor, o plano geral (Fase D) e as decisões de produto
ficam no repositório do site: `../rulebot` (PLANO.md e docs/DESIGN.md).

## Fluxo obrigatório: testes primeiro (TDD)
1. Escrever os testes antes de qualquer código da feature.
2. Rodar e ver falhar (vermelho) contra o stub. Mostrar a falha.
3. Implementar o mínimo para passar, depois refatorar.
4. Conferir com mutações: cada mutação típica precisa derrubar algum teste.
- Asserções exatas; nunca enfraquecer um teste para passar sem explicar e pedir aprovação.

## Idioma
- Comentários e KDoc em inglês. Nomes de teste e documentação em português.
- Texto da tela só em `res/values/strings.xml` (pt-BR, padrão) e `res/values-en/strings.xml`,
  com as mesmas chaves. Nada de texto solto no Compose.

## Outras regras
- O manual nunca vai para o aparelho. A chave da Anthropic fica só no aparelho, cifrada pelo
  Android Keystore.
- Tema escuro e tokens semânticos do `docs/DESIGN.md` do site, contraste AA.
- Mudou a API do servidor: atualizar `docs/CONTRATO-API.md` e os testes.
- Nunca dar `git push` sem perguntar antes e receber um "sim".
- Notion do usuário: **Projetos › easyboardgame › Mobile** tem PLANO (Fase D), Especificações,
  Decisões e Arquitetura. Mudou alguma dessas coisas: atualizar a página no mesmo turno.
