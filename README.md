# Mala & Rota

Projeto Android da aplicação Mala & Rota, desenvolvido em Kotlin e Jetpack Compose.

## Abrir e executar

1. Descarrega o repositório como ZIP e extrai a pasta.
2. No Android Studio, abre a pasta principal que contém `settings.gradle.kts`.
3. Aguarda a sincronização do Gradle e instala o Android SDK 37 se o Android Studio o pedir.
4. Escolhe um emulador ou dispositivo e executa a configuração `app`.

Para compilar e executar os testes unitários no Windows:

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
```

O APK de depuração é criado em `app/build/outputs/apk/debug/app-debug.apk`.

## Documentação adicional\n\n- [Estrutura e integrações](docs/INTEGRACOES.md)\n- [Guião de testes manuais](docs/TESTES_MANUAIS.md)\n\n## Incluído

- Os ecrãs e funcionalidades da aplicação.
- Base de dados local SQLite através de Room.
- Autenticação local no dispositivo; não é uma conta na nuvem.
- Consulta meteorológica Open-Meteo e conversão de moeda através de APIs.
- Testes unitários da aplicação e validação de datas, duração máxima de 60 dias e número de viajantes.

## Privacidade e limites

O repositório não contém a base de dados de utilização, configurações locais do Android Studio, chaves privadas ou registos de participantes. O ficheiro `local.properties` é criado pelo Android Studio em cada computador. A autenticação e os dados ficam neste dispositivo; não há sincronização com uma conta online.
