module socialnetwork {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;
    requires org.postgresql.jdbc;

    exports socialnetwork;
    exports socialnetwork.domain;
    opens socialnetwork.controller to javafx.fxml;
}
