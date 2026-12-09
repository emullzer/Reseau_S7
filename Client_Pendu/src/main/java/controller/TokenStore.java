package controller;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Sauvegarde et lit le token de la derniere partie dans un fichier local.
 */
public class TokenStore {

    public static class SavedSession {
        public final String host;
        public final int port;
        public final String playerName;
        public final String token;

        public SavedSession(String host, int port, String playerName, String token) {
            this.host = host;
            this.port = port;
            this.playerName = playerName;
            this.token = token;
        }
    }

    private final Path filePath;

    //path ou on met le token iici
    public TokenStore() {
        this(Path.of(System.getProperty("user.home"), ".pendu_token.txt"));
    }

    public TokenStore(Path filePath) {
        this.filePath = filePath;
    }

    public void save(String host, int port, String playerName, String token) {
        if (host == null || host.isBlank() || playerName == null || playerName.isBlank()
                || token == null || token.isBlank()) {
            return;
        }
        try {
            String content = host + "\n" + port + "\n" + playerName + "\n" + token + "\n";
            Files.writeString(filePath, content);
        } catch (IOException ignored) {
        }
    }

    public SavedSession load() {
        if (!Files.exists(filePath)) {
            return null;
        }
        try {
            List<String> lines = Files.readAllLines(filePath);
            if (lines.size() < 4) {
                return null;
            }
            String host = lines.get(0).trim();
            int port = Integer.parseInt(lines.get(1).trim());
            String playerName = lines.get(2).trim();
            String token = lines.get(3).trim();
            if (host.isEmpty() || port <= 0 || playerName.isEmpty() || token.isEmpty()) {
                return null;
            }
            return new SavedSession(host, port, playerName, token);
        } catch (Exception e) {
            return null;
        }
    }

    public void clear() {
        try {
            Files.deleteIfExists(filePath);
        } catch (IOException ignored) {
        }
    }
}
