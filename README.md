# Mala & Rota

Aplicação Android desenvolvida em Kotlin e Jetpack Compose para organizar viagens.

## O que já funciona

- Criar e editar viagens num formulário com destino, datas, viajantes, transporte, alojamento e orçamento.
- Validar datas, limite de 60 dias e número de viajantes.
- Organizar atividades, artigos da mala e despesas.
- Guardar os dados localmente com Room/SQLite.
- Autenticar com Firebase Authentication e sincronizar viagens no Firestore quando há ligação à Internet.
- Continuar a consultar e alterar dados locais sem ligação; as alterações pendentes são sincronizadas quando a ligação regressa.
- Usar o tema verde da Mala & Rota.

## Configuração Firebase

O projeto inclui `app/google-services.json` para apontar à aplicação Firebase usada no trabalho. As regras do Firestore estão em `firestore.rules`; para publicar alterações às regras, usa o Firebase CLI ou a consola Firebase.

## Abrir e executar

Abre a pasta do repositório no Android Studio e instala o Android SDK indicado pelo Gradle, se for pedido.

No Windows:

```powershell
.\gradlew.bat :app:assembleDebug
```

A base de dados Room é local. O Firestore é uma cópia sincronizada para contas autenticadas; quando não há rede, a app continua a usar os dados locais.
