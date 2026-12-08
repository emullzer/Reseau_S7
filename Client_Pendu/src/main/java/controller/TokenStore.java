package controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

/**
 * Persiste localement le token de session pour permettre de reprendre une partie
 * meme apres fermeture du client.
 */
public class TokenStore {

    public record SavedSession(String host, int port, String playerName, String token) {
    }

    private final Path filePath;
    private final ObjectMapper mapper = new ObjectMapper();

    public TokenStore() {
        this(Path.of(System.getProperty("user.home"), ".pendu_token.json"));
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
            if (filePath.getParent() != null) {
                Files.createDirectories(filePath.getParent());
            }
            ObjectNode root = mapper.createObjectNode();
            root.put("host", host);
            root.put("port", port);
            root.put("player_name", playerName);
            root.put("token", token);
            Files.writeString(filePath, root.toString());
        } catch (IOException ignored) {
        }
    }

    public Optional<SavedSession> load() {
        if (!Files.exists(filePath)) {
            return Optional.empty();
        }
        try {
            JsonNode root = mapper.readTree(Files.readString(filePath));
            if (root == null || !root.isObject()) {
                return Optional.empty();
            }
            String host = root.path("host").asText("");
            int port = root.path("port").asInt(0);
            String playerName = root.path("player_name").asText("");
            String token = root.path("token").asText("");
            if (host.isBlank() || port <= 0 || playerName.isBlank() || token.isBlank()) {
                return Optional.empty();
            }
            return Optional.of(new SavedSession(host, port, playerName, token));
        } catch (IOException e) {
            return Optional.empty();
        }
    }

    public void clear() {
        try {
            Files.deleteIfExists(filePath);
        } catch (IOException ignored) {
        }
    }
}
