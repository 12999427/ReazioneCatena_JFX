module reazionecatena_jfx.reazionecatena_jfx {
    requires javafx.controls;
    requires javafx.fxml;

    requires com.dlsc.formsfx;
    requires com.google.gson;

    opens reazionecatena_jfx.reazionecatena_jfx to javafx.fxml;
    opens reazionecatena_jfx.reazionecatena_jfx.controller to javafx.fxml;
    opens reazionecatena_jfx.reazionecatena_jfx.model to com.google.gson;
    exports reazionecatena_jfx.reazionecatena_jfx;
}