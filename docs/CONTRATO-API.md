# Contrato com o servidor do EasyBoardGame

O servidor é o do site ([EasyBoardGame](https://github.com/RafaelNAIP/EasyBoardGame)). Quando a
API mudar lá, atualizar este documento e os testes do app no mesmo dia.

## `GET /api/jogos`

Catálogo na ordem do site. Cache público de 5 minutos. Erro: HTTP 500 sem detalhes.

```json
{
  "games": [
    {
      "id": "rainbow-six-siege",
      "name": "6: Siege",
      "manualVersion": "1ª edição",
      "language": "pt-BR",
      "description": "…",
      "minPlayers": 1,
      "maxPlayers": 4,
      "playTimeMinutes": 90,
      "publisher": "…",
      "license": "…"
    }
  ]
}
```

- Obrigatórios: `id`, `name`, `manualVersion`, `language`. O resto pode faltar.
- O app ignora campos que não conhece: o servidor pode ganhar campos novos sem quebrar o app.
- Lido por `parseGames` (`catalog/Games.kt`) e buscado por `CatalogLoader`: status diferente de 200
  é falha do servidor, corpo fora do formato é falha de formato, sem rede é falha de rede; cada uma
  tem a própria mensagem na tela.
- Endereço do servidor: `BuildConfig.SERVER_URL` (`app/build.gradle.kts`).

## `POST /api/chat`

A definir no app (próximo item do plano): a chave vai no cabeçalho `x-llm-key`, e os erros
seguem as mensagens amigáveis do site.
