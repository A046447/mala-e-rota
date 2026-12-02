# Mala & Rota

Projeto Android em Kotlin e Jetpack Compose, desenvolvido por etapas.

## Estado atual

O ecrã principal permite criar viagens e vê-las numa lista. Por enquanto, essa lista fica em memória e é reiniciada ao fechar a aplicação.

Também estão preparados três ficheiros para etapas seguintes:

- `LocalDatabase.kt`: base SQLite com Room para viagens; ainda não está ligada à lista principal.
- `LocalAuth.kt`: criação de contas e início de sessão locais; o ecrã ainda não está ligado ao arranque da app.
- `WeatherApi.kt`: consulta meteorológica Open-Meteo; ainda não é apresentada nos ecrãs.

## Próximas etapas

1. Ligar a lista de viagens à base SQLite.
2. Escolher e ligar o fluxo de autenticação local.
3. Mostrar o tempo no detalhe de uma viagem.
4. Acrescentar datas, itinerário, mala, despesas e reservas.

## Abrir e executar

Abre a pasta que contém `settings.gradle.kts` no Android Studio e instala o Android SDK 37 se for pedido.

No Windows:

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
```

