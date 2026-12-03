module reazionecatena_jfx.reazionecatena_jfx {
    requires javafx.controls;
    requires javafx.fxml;

    requires com.dlsc.formsfx;

    opens reazionecatena_jfx.reazionecatena_jfx to javafx.fxml;
    exports reazionecatena_jfx.reazionecatena_jfx;
}