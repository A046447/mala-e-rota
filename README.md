# Mala & Rota

Parte do projeto académico Mala & Rota, desenvolvido em Kotlin para Android com Jetpack Compose. O repositório reúne a validação da viagem e alguns ficheiros Kotlin reais retirados do projeto Android.

## Validação da viagem

O módulo Kotlin autónomo valida:

- Datas reais no formato `dd/MM/aaaa`.
- Regresso igual ou posterior à partida.
- Duração máxima de 60 dias, incluindo o primeiro e o último dia.
- Número de viajantes inteiro e positivo.

Os testes automáticos dessa validação encontram-se em `src/test/kotlin`.

## Ficheiros Android

Em `android/app/src/main/java/com/example/malaerota` estão três ficheiros copiados do projeto Android:

- `LocalDatabase.kt`: base de dados local SQLite com Room.
- `WeatherApi.kt`: consulta meteorológica através da API pública Open-Meteo.
- `LocalAuth.kt`: gestão de contas locais no dispositivo.
- `ItineraryScreen.kt`: ecrã para consultar e organizar atividades do itinerário.
- `OpeningScreen.kt` e `TripsScreen.kt`: abertura da app e lista inicial de viagens.

Estes ficheiros pertencem à aplicação Android original e dependem das bibliotecas e de outros componentes desse projeto. O repositório não inclui a aplicação completa nem pode compilar esses três ficheiros Android isoladamente.

## Testes da validação

Abre a pasta como projeto Gradle no Android Studio e executa a tarefa `test`. Também podes correr:

```sh
gradle test
```

## Âmbito e privacidade

Este repositório contém apenas uma parte do código. Não inclui a base de dados com dados de utilização, credenciais ou chaves privadas, configurações privadas, nem registos dos participantes nos testes de usabilidade.
