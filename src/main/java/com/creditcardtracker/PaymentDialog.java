package com.creditcardtracker;

import java.math.BigDecimal;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

/**
 * Dialog for recording a payment or a new charge on a card (replaces PromptClick.cs).
 * Result is the signed change to the balance: negative for a payment, positive for a charge.
 */
public class PaymentDialog extends Dialog<BigDecimal> {

    private final TextField tbAmount = new TextField();
    private final RadioButton rbPayment = new RadioButton("Payment");
    private final RadioButton rbCharge = new RadioButton("New charge");
    private final Label lblError = new Label();

    public PaymentDialog(Window owner, CreditCard card) {
        initOwner(owner);
        Theme.apply(this);
        setTitle("Payment / Charge");
        setHeaderText(card.getName() + "\nCurrent balance: " + MainController.money(card.getAmountOwed()));

        ButtonType ok = new ButtonType("OK", ButtonBar.ButtonData.OK_DONE);
        getDialogPane().getButtonTypes().addAll(ok, ButtonType.CANCEL);

        ToggleGroup group = new ToggleGroup();
        rbPayment.setToggleGroup(group);
        rbCharge.setToggleGroup(group);
        rbPayment.setSelected(true);

        tbAmount.setPromptText("0.00");
        lblError.getStyleClass().add("error");

        VBox box = new VBox(8,
                new HBox(16, rbPayment, rbCharge),
                new Label("Amount"),
                tbAmount,
                lblError);
        box.setPadding(new Insets(16, 20, 8, 20));
        getDialogPane().setContent(box);
        Platform.runLater(tbAmount::requestFocus);

        Node okButton = getDialogPane().lookupButton(ok);
        okButton.addEventFilter(ActionEvent.ACTION, e -> {
            BigDecimal amount = parse();
            if (amount == null || amount.signum() <= 0) {
                lblError.setText("Enter an amount greater than zero.");
                e.consume();
            }
        });

        setResultConverter(button -> {
            if (button != ok) {
                return null;
            }
            BigDecimal amount = parse();
            return rbPayment.isSelected() ? amount.negate() : amount;
        });
    }

    private BigDecimal parse() {
        try {
            return new BigDecimal(tbAmount.getText().trim().replace("$", "").replace(",", ""));
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
