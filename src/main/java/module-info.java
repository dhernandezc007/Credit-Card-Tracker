module com.creditcardtracker {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.prefs;

    opens com.creditcardtracker to javafx.fxml;
    exports com.creditcardtracker;
}
