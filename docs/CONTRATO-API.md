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

O mesmo pedido que o `useChat` do site faz. Implementado em `chat/ChatProtocol.kt` e
`chat/ChatClient.kt`.

**Pedido**
- Cabeçalho `x-llm-key`: a chave da Anthropic da pessoa. Nunca no corpo nem na URL.
- `content-type: application/json; charset=utf-8`.
- Corpo:

```json
{
  "gameId": "rainbow-six-siege",
  "locale": "pt-BR",
  "sessionId": "<uuid aleatório por conversa>",
  "messages": [
    { "id": "<uuid>", "role": "user", "parts": [{ "type": "text", "text": "Posso…?" }] }
  ],
  "model": "opcional; sem ele o servidor usa o padrão"
}
```

- `locale` só pode ser `pt-BR` ou `en` (outro valor vira `pt-BR` no servidor). O app manda `en`
  quando o aparelho está em inglês e `pt-BR` no resto (`serverLocale`).
- `sessionId` fixa as feature flags da conversa (Fase X do site).

**Resposta de sucesso:** HTTP 200, `text/event-stream`, o "UI message stream" do AI SDK v5. Cada
linha útil começa com `data: `:

| Linha | O app faz |
|---|---|
| `{"type":"text-delta","delta":"…"}` | junta o texto à resposta |
| `{"type":"error","errorText":"…"}` | mostra a mensagem (já no idioma certo) e encerra |
| `{"type":"finish",…}` ou `[DONE]` | encerra |
| `start`, `start-step`, `text-start`, `reasoning-*`, `finish-step`… | ignora |

Stream que termina sem `finish`/`[DONE]` é tratado como conexão caída.

**Erros antes do stream:** JSON `{"code":"…","error":"mensagem amigável"}` com 400, 401, 404, 429 ou
500. O app mostra o campo `error`; sem ele (ex.: página de erro de um proxy), mostra o código HTTP.
