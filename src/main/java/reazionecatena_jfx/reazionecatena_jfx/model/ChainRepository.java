package reazionecatena_jfx.reazionecatena_jfx.model;

import com.google.gson.Gson;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/** Carica catene.json all'avvio ed estrae catene casuali. */
public class ChainRepository {
    private final List<WordChain> chains;
    private final Random random = new Random();

    public ChainRepository() {
        try (InputStream stream = ChainRepository.class.getResourceAsStream("/catene.json")) {
            Objects.requireNonNull(stream, "catene.json non trovato");
            try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                chains = Arrays.asList(new Gson().fromJson(reader, WordChain[].class));
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Impossibile leggere catene.json", e);
        }
    }

    public WordChain getRandomChain() {
        return chains.get(random.nextInt(chains.size()));
    }
}
