# Mala & Rota

Projeto Android em Kotlin e Jetpack Compose, desenvolvido por etapas.

## Ecrãs atualmente disponíveis

- **As minhas viagens:** criar uma viagem indicando o destino.
- **Resumo da viagem:** abrir uma viagem e consultar contagens e totais.
- **Itinerário:** adicionar atividades.
- **Lista da mala:** adicionar artigos e marcar os que já estão preparados.
- **Despesas:** registar um valor e consultar o total.

Os dados destas listas ficam em memória e desaparecem ao fechar a aplicação. `LocalDatabase.kt` prepara uma base de dados Room para viagens, mas ainda não está ligada ao ecrã principal. A autenticação local e a consulta meteorológica também estão preparadas, mas ainda não integradas no fluxo da app.

## Próximas etapas

1. Ligar as viagens à base SQLite.
2. Guardar também atividades, artigos e despesas.
3. Acrescentar datas e número de viajantes.
4. Adicionar reservas e integrar os serviços externos nos ecrãs.

## Abrir e executar

Abre a pasta que contém `settings.gradle.kts` no Android Studio e instala o Android SDK 37 se for pedido.

No Windows:

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
```

