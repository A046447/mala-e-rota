# Mala & Rota

Projeto Android em Kotlin e Jetpack Compose, desenvolvido por etapas.

## Estado atual

A app já permite registar um destino e vê-lo na lista de viagens. Nesta primeira funcionalidade, os dados ficam em memória e desaparecem ao fechar a aplicação.

## Ficheiros desta etapa

- `Trip.kt`: modelo simples de uma viagem.
- `TripFormScreen.kt`: formulário para adicionar um destino e validar o campo obrigatório.
- `TripListScreen.kt`: ecrã inicial, lista de destinos e abertura do formulário.

## Próximas etapas

1. Guardar as viagens numa base de dados local.
2. Acrescentar datas e número de viajantes.
3. Criar o itinerário e a lista da mala.
4. Acrescentar despesas e reservas.
5. Integrar APIs.

## Abrir e executar

Abre a pasta que contém `settings.gradle.kts` no Android Studio e instala o Android SDK 37 se for pedido.

No Windows:

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
```

