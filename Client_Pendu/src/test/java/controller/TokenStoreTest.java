package controller;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class TokenStoreTest {

    @TempDir
    Path tempDir;

    @Test
    void saveLoadAndClear() {
        TokenStore store = new TokenStore(tempDir.resolve("token.json"));
        assertTrue(store.load().isEmpty());

        store.save("127.0.0.1", 5001, "Emeric", "deadbeef1234");
        Optional<TokenStore.SavedSession> loaded = store.load();
        assertTrue(loaded.isPresent());
        assertEquals("127.0.0.1", loaded.get().host());
        assertEquals(5001, loaded.get().port());
        assertEquals("Emeric", loaded.get().playerName());
        assertEquals("deadbeef1234", loaded.get().token());

        store.clear();
        assertTrue(store.load().isEmpty());
    }
}
