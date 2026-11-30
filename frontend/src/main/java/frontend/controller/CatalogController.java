package frontend.controller;

import com.fasterxml.jackson.databind.JsonNode;
import frontend.model.Bid;
import frontend.model.Horse;
import frontend.model.Participant;
import frontend.service.ApiClient;
import frontend.service.BackendManager;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class CatalogController {
    private static final Locale BRAZIL = Locale.forLanguageTag("pt-BR");
    private static final NumberFormat CURRENCY = NumberFormat.getCurrencyInstance(BRAZIL);

    private final ApiClient api = new ApiClient();
    private final BackendManager backendManager = new BackendManager(api);

    @FXML private TextField searchField;
    @FXML private TextField participantNameField;
    @FXML private TextField participantCpfField;
    @FXML private FlowPane horseGrid;
    @FXML private Label feedback;
    @FXML private Label connectionStatus;

    private List<Horse> horses = List.of();
    private List<Participant> participants = List.of();

    @FXML
    private void initialize() {
        searchField.textProperty().addListener((observable, oldValue, newValue) -> renderHorses());
        loadInitialData();
    }

    @FXML
    private void registerParticipant() {
        String name = participantNameField.getText().trim();
        String cpf = participantCpfField.getText().trim();
        if (name.isBlank() || cpf.isBlank()) {
            showFeedback("Informe nome e CPF.", true);
            return;
        }

        setBusy("Salvando participante...");
        try {
            JsonNode json = api.postForm("/participantes", "nome", name, "cpf", cpf);
            participantNameField.clear();
            participantCpfField.clear();
            showFeedback("Participante cadastrado com ID " + json.get("id").asInt() + ".", false);
            loadData();
        } catch (RuntimeException error) {
            showFeedback(error.getMessage(), true);
        }
    }

    @FXML
    private void refreshCatalog() {
        loadData();
    }

    @FXML
    private void resetData() {
        setBusy("Resetando dados...");
        try {
            backendManager.ensureAvailable();
            api.post("/resetar");
            loadData();
        } catch (RuntimeException error) {
            showFeedback(error.getMessage(), true);
        }
    }

    private void loadInitialData() {
        setBusy("Verificando backend...");
        try {
            backendManager.ensureAvailable();
            api.post("/resetar");
            loadData();
        } catch (RuntimeException error) {
            showOffline(error.getMessage());
        }
    }

    private void loadData() {
        setBusy("Carregando catálogo...");
        try {
            JsonNode horseJson = api.get("/cavalos");
            JsonNode participantJson = api.get("/participantes");
            horses = new ArrayList<>();
            for (JsonNode node : horseJson) horses.add(Horse.fromJson(node));
            participants = new ArrayList<>();
            for (JsonNode node : participantJson) participants.add(Participant.fromJson(node));
            connectionStatus.setText("Backend conectado");
            connectionStatus.getStyleClass().removeAll("offline");
            connectionStatus.getStyleClass().add("online");
            renderHorses();
            showFeedback("Catálogo atualizado.", false);
        } catch (RuntimeException error) {
            showOffline(error.getMessage());
        }
    }

    private void renderHorses() {
        String query = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase(BRAZIL);
        horseGrid.getChildren().clear();
        for (Horse horse : horses) {
            if (horse.name().toLowerCase(BRAZIL).contains(query)) {
                horseGrid.getChildren().add(createHorseCard(horse));
            }
        }

        if (horseGrid.getChildren().isEmpty()) {
            Label empty = new Label("Nenhum cavalo encontrado.");
            empty.getStyleClass().add("muted");
            horseGrid.getChildren().add(empty);
        }
    }

    private VBox createHorseCard(Horse horse) {
        Label name = new Label(horse.name());
        name.getStyleClass().add("horse-name");
        Label details = new Label(horse.details());
        details.getStyleClass().add("muted");
        Label price = new Label("Lance atual: " + money(horse.currentBid()));
        price.getStyleClass().add("price");
        Label status = new Label(statusText(horse));
        status.getStyleClass().addAll("status", statusClass(horse));

        VBox card = new VBox(10, name, details, price, status);
        card.setPrefWidth(260);
        card.setMinHeight(235);
        card.getStyleClass().add("horse-card");

        if (horse.auctionClosed()) {
            Button reopen = secondaryButton("Reabrir leilão");
            reopen.setOnAction(event -> executeAction(horse, "reabrir", "Leilão reaberto."));
            card.getChildren().add(reopen);
        } else {
            ComboBox<Participant> participantBox = new ComboBox<>();
            participantBox.getItems().setAll(participants);
            participantBox.setPromptText("Participante");
            participantBox.setMaxWidth(Double.MAX_VALUE);
            TextField bidField = new TextField();
            bidField.setPromptText("Valor do lance");
            bidField.setMaxWidth(Double.MAX_VALUE);
            Button bidButton = primaryButton("Dar lance");
            bidButton.setMaxWidth(Double.MAX_VALUE);
            bidButton.setOnAction(event -> placeBid(horse, participantBox.getValue(), bidField.getText()));

            HBox actions = new HBox(8);
            Button history = secondaryButton("Histórico");
            history.setOnAction(event -> showHistory(horse));
            Button close = secondaryButton("Encerrar");
            close.setOnAction(event -> executeAction(horse, "encerrar", "Leilão encerrado."));
            actions.getChildren().addAll(history, close);
            card.getChildren().addAll(participantBox, bidField, bidButton, actions);
        }
        return card;
    }

    private void placeBid(Horse horse, Participant participant, String rawValue) {
        if (participant == null) {
            showFeedback("Selecione um participante.", true);
            return;
        }
        try {
            double value = Double.parseDouble(rawValue.trim().replace(',', '.'));
            if (!Double.isFinite(value)) throw new NumberFormatException();
            setBusy("Registrando lance...");
            api.postForm("/leiloes/" + horse.id() + "/lances",
                    "participanteId", String.valueOf(participant.id()),
                    "valor", String.valueOf(value));
            showFeedback("Lance registrado.", false);
            loadData();
        } catch (NumberFormatException e) {
            showFeedback("Informe um valor de lance válido.", true);
        } catch (RuntimeException e) {
            showFeedback(e.getMessage(), true);
        }
    }

    private void executeAction(Horse horse, String action, String successMessage) {
        setBusy("Atualizando leilão...");
        try {
            api.post("/leiloes/" + horse.id() + "/" + action);
            showFeedback(successMessage, false);
            loadData();
        } catch (RuntimeException error) {
            showFeedback(error.getMessage(), true);
        }
    }

    private void showHistory(Horse horse) {
        setBusy("Consultando histórico...");
        try {
            JsonNode json = api.get("/leiloes/" + horse.id());
            ListView<String> history = new ListView<>();
            List<String> entries = new ArrayList<>();
            for (JsonNode bidNode : json.withArray("lances")) {
                Bid bid = Bid.fromJson(bidNode);
                entries.add(bid.participant() + " · " + money(bid.value()));
            }
            history.getItems().setAll(entries.isEmpty() ? List.of("Nenhum lance registrado.") : entries);
            history.setPrefHeight(Math.min(260, Math.max(80, entries.size() * 36 + 20)));
            Alert dialog = new Alert(Alert.AlertType.INFORMATION);
            dialog.setTitle("Histórico de lances");
            dialog.setHeaderText(horse.name());
            dialog.getDialogPane().setContent(history);
            dialog.showAndWait();
            showFeedback("Histórico consultado.", false);
        } catch (RuntimeException error) {
            showFeedback(error.getMessage(), true);
        }
    }

    private void setBusy(String message) {
        connectionStatus.setText(message);
    }

    private void showFeedback(String message, boolean error) {
        feedback.setText(message);
        feedback.getStyleClass().removeAll("success", "error");
        feedback.getStyleClass().add(error ? "error" : "success");
    }

    private void showOffline(String message) {
        connectionStatus.setText("Backend offline");
        connectionStatus.getStyleClass().removeAll("online");
        connectionStatus.getStyleClass().add("offline");
        showFeedback(message, true);
    }

    private static String statusText(Horse horse) {
        if (horse.auctionClosed()) return "Encerrado";
        if (horse.auctionActive()) return "Leilão em andamento";
        return "Disponível";
    }

    private static String statusClass(Horse horse) {
        if (horse.auctionClosed()) return "status-closed";
        if (horse.auctionActive()) return "status-active";
        return "status-available";
    }

    private static String money(double value) {
        return CURRENCY.format(value);
    }

    private static Button primaryButton(String text) {
        Button button = new Button(text);
        button.getStyleClass().add("primary-button");
        return button;
    }

    private static Button secondaryButton(String text) {
        Button button = new Button(text);
        button.getStyleClass().add("secondary-button");
        return button;
    }

}
