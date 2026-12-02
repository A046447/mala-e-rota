# Estrutura e integrações

## Interface

A aplicação é desenvolvida em Kotlin e Jetpack Compose. Os ecrãs estão organizados em ficheiros Kotlin dentro de `app/src/main/java/com/example/malaerota`.

## Dados e autenticação

- As viagens, atividades, artigos da mala, despesas e reservas são guardados no dispositivo numa base de dados SQLite gerida pelo Room.
- A autenticação é local: as contas são guardadas no dispositivo e a palavra-passe é verificada através de um hash PBKDF2.
- Esta autenticação não cria uma identidade online, não permite iniciar sessão noutro telemóvel e não sincroniza dados.
- Os dados guardados localmente continuam disponíveis sem ligação à Internet.

## APIs

- **Open-Meteo:** pesquisa a localização do destino e consulta as condições meteorológicas atuais. A resposta é mantida temporariamente em memória durante 15 minutos.
- **Frankfurter:** obtém a taxa de câmbio da moeda escolhida para euros. O valor convertido é calculado no dispositivo e a taxa fica em cache na memória durante 6 horas.
- Uma nova consulta meteorológica ou cambial precisa de ligação à Internet. As caches são temporárias e desaparecem quando o processo da aplicação termina.

## Abrir e compilar

Abre a pasta raiz no Android Studio. O projeto usa o Android SDK 37. No Windows, podes compilar e executar os testes unitários com:

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
```

O ficheiro `local.properties` é específico de cada computador e não deve ser partilhado.
