module com.ftpclient.fxml {
    requires javafx.controls;
    requires javafx.fxml;

    opens com.ftpclient.fxml to javafx.fxml;
    exports com.ftpclient.fxml;
}
