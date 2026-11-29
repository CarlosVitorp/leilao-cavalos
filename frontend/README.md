# Frontend JavaFX

Este modulo e a aplicacao desktop JavaFX do projeto. O aplicativo consome a API em `http://127.0.0.1:8080/api`.

## Pre-requisitos

- JDK 17 ou superior;
- Maven 3.9 ou superior;
- backend compilado em `../backend/out`.

## Executar

Compile o backend uma vez, a partir desta pasta:

```powershell
$fontes = Get-ChildItem ..\backend\src -Recurse -Filter *.java | Select-Object -ExpandProperty FullName
javac -encoding UTF-8 --release 17 -d ..\backend\out $fontes
```

Depois execute:

```powershell
mvn javafx:run
```

O JavaFX verifica a API na porta 8080 e inicia automaticamente o backend compilado quando ele ainda nao estiver rodando. Se preferir, o backend tambem pode ser iniciado manualmente com `java -cp ..\backend\out Main`.

A aplicacao mantem as operacoes da interface antiga: cadastro de participantes, pesquisa de cavalos, registro de lances, historico, encerramento, reabertura e atualizacao do catalogo.

## Organizacao MVC + FXML

- `src/main/resources/frontend/catalog.fxml`: View XML da tela;
- `src/main/java/frontend/controller/CatalogController.java`: Controller dos eventos e atualizacao da tela;
- `src/main/java/frontend/model`: modelos de cavalo, participante e lance;
- `src/main/java/frontend/service`: cliente HTTP e gerenciamento do processo do backend;
- `src/main/java/frontend/App.java`: inicializacao da aplicacao e carregamento do FXML.
