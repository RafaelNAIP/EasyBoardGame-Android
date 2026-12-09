# EasyBoardGame Android

App Android nativo do [EasyBoardGame](https://github.com/RafaelNAIP/EasyBoardGame): tire dúvidas de
regras de board games conversando com o manual do jogo, direto do celular.

Projeto de estudo e portfólio. Distribuído só como APK (página de Releases), sem loja.

## Como funciona

O app não tem o manual nem fala com a Anthropic sozinho. Ele usa o mesmo servidor do site:

- `GET /api/jogos`: o catálogo (só campos públicos, nunca o manual);
- `POST /api/chat`: a conversa, com a resposta chegando em partes.

O contrato está em [docs/CONTRATO-API.md](docs/CONTRATO-API.md).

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
