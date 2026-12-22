package reazionecatena_jfx.reazionecatena_jfx;

import javafx.application.Application;
import javafx.stage.Stage;
import reazionecatena_jfx.reazionecatena_jfx.controller.SceneManager;

public class ReazioneCatenaApplication extends Application {
    private SceneManager sceneManager;

    @Override
    public void start(Stage stage) {
        sceneManager = new SceneManager(stage);
        sceneManager.showLobby();
        stage.setTitle("Reazione a Catena");
        stage.show();
    }

    @Override
    public void stop() {
        sceneManager.shutdown();
    }
}
