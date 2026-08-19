module com.gwen.tiyaproject {
    requires javafx.controls;
    requires javafx.fxml;


    opens com.gwen.tiyaproject to javafx.fxml;
    exports com.gwen.tiyaproject;
}