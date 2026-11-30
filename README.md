# Mala & Rota — validação de viagem

Pequena parte do trabalho Mala & Rota, uma aplicação Android feita em Kotlin e Jetpack Compose. Este repositório partilha apenas a validação das datas da viagem e do número de viajantes, com os respetivos testes automáticos.

## O que valida

- Datas reais no formato `dd/MM/aaaa`.
- Data de regresso igual ou posterior à partida.
- Duração máxima de 60 dias, contando o primeiro e o último dia.
- Número de viajantes como inteiro positivo.
- Casos de ano bissexto, formato inválido, datas invertidas e valores vazios ou inválidos.

## Executar os testes

Abre esta pasta como projeto Gradle no Android Studio e executa a tarefa `test`. Se tiveres o Gradle instalado, também podes correr:

```sh
gradle test
```

## Âmbito

O repositório contém um exemplo autónomo desta funcionalidade e dos seus testes. Não contém a aplicação completa, a base de dados com dados de utilização, credenciais, configurações privadas, nem os registos dos participantes nos testes de usabilidade.
