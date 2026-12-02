package com.creditcardtracker;

import java.math.BigDecimal;
import java.util.function.Predicate;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.stage.Window;

/** Dialog for entering a new card (replaces Prompt.cs). */
public class NewCardDialog extends Dialog<CreditCard> {

    private final TextField tbName = new TextField();
    private final TextField tbOwed = new TextField();
    private final TextField tbRate = new TextField();
    private final Label lblError = new Label();
    private final Predicate<String> nameExists;

    public NewCardDialog(Window owner, Predicate<String> nameExists) {
        this.nameExists = nameExists;
        initOwner(owner);
        Theme.apply(this);
        setTitle("Add Card");
        setHeaderText("Enter the details of the new card");

        ButtonType ok = new ButtonType("Add", ButtonBar.ButtonData.OK_DONE);
        getDialogPane().getButtonTypes().addAll(ok, ButtonType.CANCEL);

        tbName.setPromptText("e.g. Chase Visa");
        tbOwed.setPromptText("0.00");
        tbRate.setPromptText("e.g. 18.5");

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(8);
        grid.setPadding(new Insets(16, 20, 8, 20));
        grid.addRow(0, new Label("Card Name"), tbName);
        grid.addRow(1, new Label("Amount Owed ($)"), tbOwed);
        grid.addRow(2, new Label("Interest Rate (%)"), tbRate);
        lblError.getStyleClass().add("error");
        grid.add(lblError, 0, 3, 2, 1);
        getDialogPane().setContent(grid);
        Platform.runLater(tbName::requestFocus);

        // Keep the dialog open until the input is valid.
        Node okButton = getDialogPane().lookupButton(ok);
        okButton.addEventFilter(ActionEvent.ACTION, e -> {
            String err = validate();
            if (err != null) {
                lblError.setText(err);
                e.consume();
            }
        });

        setResultConverter(button -> button == ok
                ? new CreditCard(tbName.getText().trim(), parseMoney(tbOwed.getText()),
                        Double.parseDouble(clean(tbRate.getText())))
                : null);
    }

    private String validate() {
        String name = tbName.getText().trim();
        if (name.isEmpty()) {
            return "Please enter a card name.";
        }
        if (name.contains(",")) {
            return "Card name cannot contain a comma.";
        }
        if (nameExists.test(name)) {
            return "A card with this name already exists.";
        }
        try {
            parseMoney(tbOwed.getText());
        } catch (NumberFormatException ex) {
            return "Amount owed must be a number.";
        }
        try {
            double rate = Double.parseDouble(clean(tbRate.getText()));
            if (rate < 0) {
                return "Interest rate cannot be negative.";
            }
        } catch (NumberFormatException ex) {
            return "Interest rate must be a number.";
        }
        return null;
    }

    private static BigDecimal parseMoney(String text) {
        return new BigDecimal(clean(text).replace("$", "").replace(",", ""));
    }

    private static String clean(String text) {
        return text.trim().replace("%", "").trim();
    }
}
