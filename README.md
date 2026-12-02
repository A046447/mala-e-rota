# Mala & Rota

Projeto Android em Kotlin e Jetpack Compose, iniciado de forma incremental.

## Estado atual

Esta primeira etapa contém apenas o ecrã inicial e a estrutura mínima para executar a aplicação. As funcionalidades de viagens, itinerário, mala, despesas, reservas, autenticação local e APIs ainda não estão implementadas nesta versão.

## Próximas etapas

1. Criar e listar viagens.
2. Guardar viagens localmente.
3. Acrescentar o itinerário e a lista da mala.
4. Acrescentar despesas e reservas.
5. Integrar os serviços externos necessários.

## Abrir e executar

Abre a pasta que contém `settings.gradle.kts` no Android Studio, aguarda a sincronização do Gradle e instala o Android SDK 37 se for pedido.

No Windows, compila e executa os testes unitários com:

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
```

