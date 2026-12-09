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

**Erros antes do stream:** JSON `{"code":"…","error":"mensagem amigável"}`. O `error` já vem no
idioma do `locale` do pedido e nunca traz detalhe interno. O app mostra o campo `error`; sem ele
(ex.: página de erro de um proxy), mostra o código HTTP.

| HTTP | `code` | Quando | No app |
|---|---|---|---|
| 400 | `invalid_request` | corpo fora do formato | não deve acontecer: o app monta o corpo |
| 400 | `invalid_model` | `model` não é Claude, Gemini ou GPT | não acontece hoje: o app não manda `model` |
| 400 | `model_needs_own_key` | outro modelo com a chave do servidor | não acontece: o app sempre manda a chave |
| 400 | `question_too_long` | pergunta acima do limite de caracteres | mostra o `error` |
| 401 | `missing_key` | sem `x-llm-key` | não acontece: sem chave o app pede a chave antes de enviar |
| 401 | `invalid_key` | chave com formato inválido | não acontece: o app confere com a mesma regra do servidor ao salvar |
| 404 | `game_not_found` | `gameId` fora do catálogo | mostra o `error` (jogo saiu do catálogo depois de aberto) |
| 429 | `too_many_questions` | limite por IP do modo RAG (`Retry-After`) | mostra o `error` |
| 500 | `manual_unavailable` | manual do jogo inválido | mostra o `error` |
| 500 | `internal_error` | outra falha do servidor | mostra o `error` |

O app não decide nada pelo `code` hoje: em todos os casos ele mostra o `error`. Chave **recusada pelo
provedor** (formato certo, mas sem saldo ou revogada) chega **dentro** do stream, como `errorText`
sem `code`, e também só mostra a mensagem. `GET /api/jogos` usa o mesmo formato no 500
(`internal_error`); o app trata qualquer status diferente de 200 como falha do servidor.
