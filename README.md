# EasyBoardGame Android

App Android nativo do [EasyBoardGame](https://github.com/RafaelNAIP/EasyBoardGame): tire dúvidas de
regras de board games conversando com o manual do jogo, direto do celular.

Projeto de estudo e portfólio. Distribuído só como APK (página de Releases), sem loja.

## Como funciona

O app não tem o manual nem fala com a Anthropic sozinho. Ele usa o mesmo servidor do site:

- `GET /api/jogos`: o catálogo (só campos públicos, nunca o manual);
- `POST /api/chat`: a conversa, com a resposta chegando em partes.

O contrato está em [docs/CONTRATO-API.md](docs/CONTRATO-API.md).

## O que já faz

- Catálogo de jogos vindo do servidor, com tentar de novo em caso de falha
- Chat por jogo com a resposta chegando em partes, Markdown e o selo da fonte (`§3.1 · p. 3`),
  igual ao site
- Chave da Anthropic guardada só no aparelho, cifrada com uma chave do Android Keystore, com
  "esquecer chave"
- Tema escuro com os mesmos tokens do site, contraste AA testado
- Português e inglês, conforme o idioma do aparelho

## Testes

Tudo roda na JVM, sem aparelho: JUnit, coroutines-test e Robolectric para as telas Compose.
Cada parte foi escrita com teste antes e conferida com mutações. A cifra do Keystore em si só roda
num aparelho de verdade; nos testes ela é trocada por AES-GCM em memória.

O Robolectric roda com SQLite e gráficos em modo `LEGACY` (`app/src/test/resources/robolectric.properties`):
o Smart App Control do Windows bloqueia a DLL nativa dele, e o app não usa banco.

## Stack

- Kotlin + Jetpack Compose, Material 3, tema escuro
- Android 8 (API 26) ou mais novo
- kotlinx.serialization para o JSON
- Gradle 9 (wrapper) e Android Gradle Plugin 9, com Kotlin embutido

## Rodar

Precisa do JDK 17 e do Android SDK. O próprio Gradle baixa a plataforma e o build-tools na
primeira vez, desde que a licença do SDK esteja aceita.

```powershell
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:assembleDebug
```

O APK sai em `app/build/outputs/apk/debug/app-debug.apk`.

## Licença

[MIT](LICENSE)
