package com.creditcardtracker;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

/** Main window logic (replaces Form1.cs). */
public class MainController {

    private static final DecimalFormatSymbols US = DecimalFormatSymbols.getInstance(Locale.US);
    private static final DecimalFormat MONEY = new DecimalFormat("$#,##0.00;-$#,##0.00", US);
    private static final DecimalFormat PLAIN = new DecimalFormat("0.##########", US);
    private static final String EMPTY_CARD_STYLE =
            "-fx-background-color: linear-gradient(to bottom right, #94a3b8, #475569);";

    @FXML private BorderPane root;
    @FXML private ListView<CreditCard> cardList;
    @FXML private TextField searchField;
    @FXML private StackPane cardVisual;
    @FXML private Label lblCardName;
    @FXML private Label lblCardBalance;
    @FXML private Label lblCardRate;
    @FXML private Label lblOwed;
    @FXML private Label lblRate;
    @FXML private Label lblInterest;
    @FXML private Label lblCount;
    @FXML private Label lblTotalOwed;
    @FXML private Label lblTotalInterest;
    @FXML private Label lblSubtitle;
    @FXML private Label lblStatus;
    @FXML private Button btnTransaction;
    @FXML private Button btnDelete;
    @FXML private ToggleButton darkToggle;
    @FXML private CheckMenuItem menuDark;

    private final ObservableList<CreditCard> creditCards = FXCollections.observableArrayList();
    private final FilteredList<CreditCard> visibleCards = new FilteredList<>(creditCards);
    private final ObjectProperty<File> currentFile = new SimpleObjectProperty<>();
    private final BooleanProperty dirty = new SimpleBooleanProperty(false);
    private Stage stage;

    static String money(BigDecimal amount) {
        return MONEY.format(amount);
    }

    static String money(double amount) {
        return MONEY.format(amount);
    }

    void setStage(Stage stage) {
        this.stage = stage;

        stage.titleProperty().bind(Bindings.createStringBinding(() -> {
            String title = App.TITLE;
            if (currentFile.get() != null) {
                title += " — " + currentFile.get().getName();
            }
            return dirty.get() ? title + " *" : title;
        }, currentFile, dirty));

        stage.setOnCloseRequest(e -> {
            if (!confirmDiscardChanges()) {
                e.consume();
            }
        });
    }

    @FXML
    private void initialize() {
        // Theme
        darkToggle.setSelected(Theme.isDark());
        menuDark.selectedProperty().bindBidirectional(darkToggle.selectedProperty());
        darkToggle.textProperty().bind(Bindings.when(darkToggle.selectedProperty())
                .then("☀  Light").otherwise("☾  Dark"));
        darkToggle.selectedProperty().addListener((obs, was, isDark) -> {
            Theme.setDark(isDark);
            Theme.apply(root);
        });
        Theme.apply(root);

        // List
        cardList.setItems(visibleCards);
        cardList.setCellFactory(list -> new CardCell());
        Label placeholder = new Label("No cards yet.\nOpen a file or add a card to get started.");
        placeholder.getStyleClass().add("placeholder-text");
        placeholder.setStyle("-fx-text-alignment: center;");
        cardList.setPlaceholder(placeholder);
        cardList.getSelectionModel().selectedItemProperty()
                .addListener((obs, oldCard, newCard) -> showCard(newCard));

        cardList.setOnMouseClicked(e -> {
            if (e.getButton() == MouseButton.PRIMARY && e.getClickCount() == 2) {
                onTransaction();
            }
        });
        cardList.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) {
                onTransaction();
            } else if (e.getCode() == KeyCode.DELETE || e.getCode() == KeyCode.BACK_SPACE) {
                onDelete();
            }
        });

        // Search
        searchField.textProperty().addListener((obs, old, text) -> {
            String q = text.trim().toLowerCase();
            visibleCards.setPredicate(q.isEmpty() ? null : c -> c.getName().toLowerCase().contains(q));
            if (cardList.getSelectionModel().isEmpty() && !visibleCards.isEmpty()) {
                cardList.getSelectionModel().selectFirst();
            }
        });

        var noSelection = cardList.getSelectionModel().selectedItemProperty().isNull();
        btnTransaction.disableProperty().bind(noSelection);
        btnDelete.disableProperty().bind(noSelection);

        lblSubtitle.textProperty().bind(Bindings.createStringBinding(() ->
                currentFile.get() == null ? "No file open" : currentFile.get().getName()
                        + (dirty.get() ? "  •  unsaved changes" : ""), currentFile, dirty));

        showCard(null);
        updateTotals();
        status("Open a file to load your cards. Double-click a card to make a payment.");
    }

    // ---------- File ----------

    @FXML
    private void onOpenFile() {
        if (!confirmDiscardChanges()) {
            return;
        }
        File file = fileChooser("Open Credit Card File").showOpenDialog(stage);
        if (file == null) {
            return;
        }

        List<CreditCard> loaded = new ArrayList<>();
        int skipped = 0;
        try {
            for (String line : Files.readAllLines(file.toPath(), StandardCharsets.UTF_8)) {
                if (line.isBlank()) {
                    continue;
                }
                String[] parts = line.split(",");
                try {
                    if (parts.length != 3) {
                        throw new NumberFormatException();
                    }
                    loaded.add(new CreditCard(
                            parts[0].trim(),
                            new BigDecimal(parts[1].trim()),
                            Double.parseDouble(parts[2].trim())));
                } catch (NumberFormatException ex) {
                    skipped++;
                }
            }
        } catch (IOException ex) {
            error("Could not read file:\n" + ex.getMessage());
            return;
        }

        searchField.clear();
        currentFile.set(file);
        creditCards.setAll(loaded);
        sortCards();
        dirty.set(false);
        updateTotals();
        if (!creditCards.isEmpty()) {
            cardList.getSelectionModel().selectFirst();
            cardList.requestFocus();
        }
        status("Loaded " + loaded.size() + " card(s) from " + file.getName()
                + (skipped > 0 ? " (" + skipped + " invalid line(s) skipped)" : "") + ".");
    }

    @FXML
    private void onSave() {
        save(false);
    }

    @FXML
    private void onSaveAs() {
        save(true);
    }

    @FXML
    private void onSaveAndExit() {
        if (save(false)) {
            Platform.exit();
        }
    }

    @FXML
    private void onExit() {
        if (confirmDiscardChanges()) {
            Platform.exit();
        }
    }

    /** Saves to the current file (or asks for one). Returns true if saved. */
    private boolean save(boolean askForFile) {
        File file = currentFile.get();
        if (askForFile || file == null) {
            FileChooser chooser = fileChooser("Save to File");
            chooser.setInitialFileName(file != null ? file.getName() : "cards.txt");
            file = chooser.showSaveDialog(stage);
            if (file == null) {
                return false;
            }
        }

        List<String> lines = new ArrayList<>();
        for (CreditCard card : creditCards) {
            lines.add(card.getName() + ","
                    + card.getAmountOwed().toPlainString() + ","
                    + PLAIN.format(card.getInterestRate()));
        }
        try {
            Files.write(file.toPath(), lines, StandardCharsets.UTF_8);
        } catch (IOException ex) {
            error("Could not save file:\n" + ex.getMessage());
            return false;
        }

        currentFile.set(file);
        dirty.set(false);
        status("Saved " + creditCards.size() + " card(s) to " + file.getName() + ".");
        return true;
    }

    /** Returns true if it's OK to throw away the current data. */
    private boolean confirmDiscardChanges() {
        if (!dirty.get()) {
            return true;
        }
        ButtonType save = new ButtonType("Save", ButtonBar.ButtonData.YES);
        ButtonType discard = new ButtonType("Don't Save", ButtonBar.ButtonData.NO);
        Alert alert = alert(Alert.AlertType.WARNING, "You have unsaved changes. Save them first?",
                save, discard, ButtonType.CANCEL);
        alert.setHeaderText("Unsaved changes");

        ButtonType choice = alert.showAndWait().orElse(ButtonType.CANCEL);
        if (choice == save) {
            return save(false);
        }
        return choice == discard;
    }

    private FileChooser fileChooser(String title) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(title);
        chooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Text files (*.txt)", "*.txt"),
                new FileChooser.ExtensionFilter("All files", "*.*"));
        File file = currentFile.get();
        if (file != null && file.getParentFile() != null) {
            chooser.setInitialDirectory(file.getParentFile());
        }
        return chooser;
    }

    // ---------- Cards ----------

    @FXML
    private void onAddCard() {
        new NewCardDialog(stage, name -> findCard(name) != null).showAndWait().ifPresent(newCard -> {
            searchField.clear();
            creditCards.add(newCard);
            sortCards();
            cardList.getSelectionModel().select(newCard);
            cardList.scrollTo(newCard);
            changed("Added " + newCard.getName() + ".");
        });
    }

    @FXML
    private void onDelete() {
        CreditCard selected = cardList.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }

        Alert confirm = alert(Alert.AlertType.CONFIRMATION,
                "Are you sure you want to delete \"" + selected.getName() + "\"?\nThis can't be undone.",
                ButtonType.YES, ButtonType.NO);
        confirm.setHeaderText("Delete card");

        if (confirm.showAndWait().orElse(ButtonType.NO) == ButtonType.YES) {
            int index = cardList.getSelectionModel().getSelectedIndex();
            creditCards.remove(selected);
            if (!visibleCards.isEmpty()) {
                cardList.getSelectionModel().select(Math.min(index, visibleCards.size() - 1));
            }
            changed("Deleted " + selected.getName() + ".");
        }
    }

    @FXML
    private void onTransaction() {
        CreditCard selected = cardList.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }
        new PaymentDialog(stage, selected).showAndWait().ifPresent(change -> {
            // change is negative for a payment, positive for a new charge
            selected.setAmountOwed(selected.getAmountOwed().add(change));
            cardList.refresh();
            showCard(selected);
            changed((change.signum() < 0 ? "Paid " + money(change.negate()) + " on "
                                         : "Charged " + money(change) + " to ")
                    + selected.getName() + ".");
        });
    }

    // ---------- Display ----------

    private void changed(String message) {
        dirty.set(true);
        updateTotals();
        status(message);
    }

    private void showCard(CreditCard card) {
        if (card == null) {
            cardVisual.setStyle(EMPTY_CARD_STYLE);
            lblCardName.setText("No card selected");
            lblCardBalance.setText("$0.00");
            lblCardRate.setText("");
            for (Label l : List.of(lblOwed, lblRate, lblInterest)) {
                l.setText("—");
                setTone(l, "neutral");
            }
            return;
        }
        boolean credit = card.getAmountOwed().signum() < 0;
        cardVisual.setStyle(Theme.gradientFor(card.getName()));
        lblCardName.setText(card.getName());
        lblCardBalance.setText(money(card.getAmountOwed()));
        lblCardRate.setText(PLAIN.format(card.getInterestRate()) + "% APR");

        lblOwed.setText(money(card.getAmountOwed()));
        lblRate.setText(PLAIN.format(card.getInterestRate()) + " %");
        lblInterest.setText(money(card.getInterestOwed()));
        setTone(lblOwed, credit ? "credit" : null);
        setTone(lblRate, "neutral");
        setTone(lblInterest, credit ? "credit" : null);
    }

    private void updateTotals() {
        BigDecimal totalOwed = BigDecimal.ZERO;
        double totalInterest = 0;
        for (CreditCard card : creditCards) {
            totalOwed = totalOwed.add(card.getAmountOwed());
            totalInterest += card.getInterestOwed();
        }
        lblCount.setText(String.valueOf(creditCards.size()));
        lblTotalOwed.setText(money(totalOwed));
        lblTotalInterest.setText(money(totalInterest));
    }

    /** Sets the color class of a value label: null = debt (red), "credit" = green, "neutral". */
    private static void setTone(Label label, String tone) {
        label.getStyleClass().removeAll("credit", "neutral");
        if (tone != null) {
            label.getStyleClass().add(tone);
        }
    }

    private void status(String message) {
        lblStatus.setText(message);
    }

    private CreditCard findCard(String name) {
        for (CreditCard card : creditCards) {
            if (card.getName().equalsIgnoreCase(name.trim())) {
                return card;
            }
        }
        return null;
    }

    private void sortCards() {
        FXCollections.sort(creditCards, Comparator.comparing(CreditCard::getName, String.CASE_INSENSITIVE_ORDER));
    }

    private Alert alert(Alert.AlertType type, String message, ButtonType... buttons) {
        Alert alert = new Alert(type, message, buttons);
        alert.setTitle(App.TITLE);
        alert.setHeaderText(null);
        alert.initOwner(stage);
        Theme.apply(alert);
        return alert;
    }

    private void error(String message) {
        alert(Alert.AlertType.ERROR, message, ButtonType.OK).showAndWait();
    }

    /** List row: colored initials avatar, name + rate, balance on the right. */
    private static class CardCell extends ListCell<CreditCard> {
        private final Label initials = new Label();
        private final StackPane avatar = new StackPane(initials);
        private final Label name = new Label();
        private final Label sub = new Label();
        private final Label balance = new Label();
        private final HBox row;

        CardCell() {
            avatar.getStyleClass().add("avatar");
            initials.getStyleClass().add("avatar-text");
            name.getStyleClass().add("row-name");
            sub.getStyleClass().add("row-sub");
            balance.getStyleClass().add("row-balance");
            VBox text = new VBox(2, name, sub);
            text.setAlignment(Pos.CENTER_LEFT);
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            row = new HBox(avatar, text, spacer, balance);
            row.getStyleClass().add("row");
            setText(null);
        }

        @Override
        protected void updateItem(CreditCard card, boolean empty) {
            super.updateItem(card, empty);
            if (empty || card == null) {
                setGraphic(null);
                return;
            }
            avatar.setStyle(Theme.gradientFor(card.getName()));
            initials.setText(Theme.initials(card.getName()));
            name.setText(card.getName());
            sub.setText(PLAIN.format(card.getInterestRate()) + "% APR  •  "
                    + money(card.getInterestOwed()) + " interest");
            balance.setText(money(card.getAmountOwed()));
            balance.getStyleClass().remove("credit");
            if (card.getAmountOwed().signum() < 0) {
                balance.getStyleClass().add("credit");
            }
            setGraphic(row);
        }
    }
}
