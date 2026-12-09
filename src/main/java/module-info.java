module pl.cyberdefender {
    requires javafx.controls;
    requires javafx.fxml;
    requires com.fasterxml.jackson.databind;

    opens pl.cyberdefender.controller to javafx.fxml;
    // Jackson tworzy rekordy DTO przez refleksję, więc musi mieć wgląd do pakietu data
    opens pl.cyberdefender.data to com.fasterxml.jackson.databind;

    exports pl.cyberdefender;
}
