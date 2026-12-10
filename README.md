# Mala & Rota

Aplicação Android desenvolvida em Kotlin e Jetpack Compose para planear e organizar viagens.

## Funcionalidades

- Criar e editar viagens, com validação das datas, duração máxima de 60 dias e número de viajantes.
- Guardar transporte, local de partida, alojamento, orçamento e distribuição por categorias.
- Organizar atividades por dia e rever atividades quando a viagem é encurtada.
- Guardar interesses e o ritmo preferido de cada viagem, ordenar locais sugeridos por essas escolhas e pela previsão de cada dia.
- Gerar uma lista de bagagem baseada na duração, nos viajantes e no transporte; consultar sugestões meteorológicas quando existe previsão para as datas da viagem.
- Procurar atrações, restaurantes e opções de alojamento registadas no OpenStreetMap. A pesquisa de alojamento não apresenta preços nem disponibilidade em tempo real.
- Registar despesas e reservas, consultar a informação offline e ver o balanço da viagem.
- Guardar os dados localmente com Room/SQLite. Com uma conta Firebase, sincronizar as viagens com o Firestore; as alterações offline ficam guardadas localmente e são sincronizadas quando a ligação regressa.

## APIs usadas

- **Open-Meteo** para geocodificação e previsão meteorológica. A previsão diária está disponível até 16 dias; fora desse período, a app informa que não pode apresentar uma previsão fiável para as datas da viagem.
- **OpenStreetMap/Overpass API** para encontrar locais de interesse e alojamentos. Os resultados dependem dos dados comunitários disponíveis na zona.

## Configuração Firebase

O projeto inclui `app/google-services.json` para a aplicação Firebase usada no trabalho. As regras do Firestore estão em [firestore.rules](firestore.rules) e limitam cada conta autenticada aos próprios documentos.

## Abrir e compilar

Abre a pasta do repositório no Android Studio e instala o Android SDK indicado pelo Gradle, se for pedido.

No Windows:

```powershell
.\gradlew.bat :app:assembleDebug
```

Room/SQLite é a base de dados local principal. O Firestore é a cópia online da conta autenticada; a app continua a usar os dados locais sem Internet.
