package reazionecatena_jfx.reazionecatena_jfx.model;

import java.util.List;

/** Una catena letta da catene.json. */
public class WordChain {
    private int id;
    private List<String> parole;

    public int getId() {
        return id;
    }

    public List<String> getParole() {
        return parole;
    }
}
