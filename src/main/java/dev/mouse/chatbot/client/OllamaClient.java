package dev.mouse.chatbot.client;

import com.google.gson.*;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class OllamaClient {

    private static String ollamaBase = "http://localhost:11434";
    private static String currentModel = "NONE"; //fifty-fifty if that works
    private static final JsonArray history = new JsonArray();

    private static String getChatUrl() { return ollamaBase + "/api/chat"; }
    private static String getTagsUrl() { return ollamaBase + "/api/tags"; }

    public static String getCurrentModel() { return currentModel; }
    public static void setModel(String model) {
        currentModel = model;
        clearHistory();
    }

    public static String getBaseUrl() { return ollamaBase; }
    public static void setBaseUrl(String url) {
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            url = "http://" + url;
        }
        ollamaBase = url;
        clearHistory();
    }

    public static List<String> fetchAvailableModels() throws IOException {
        HttpURLConnection conn = (HttpURLConnection) new URL(getTagsUrl()).openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(5_000);
        conn.setReadTimeout(10_000);

        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) sb.append(line);
        }

        List<String> models = new ArrayList<>();
        JsonObject root = JsonParser.parseString(sb.toString()).getAsJsonObject();
        JsonArray modelsArr = root.getAsJsonArray("models");
        for (JsonElement el : modelsArr) {
            String name = el.getAsJsonObject().get("name").getAsString();
            models.add(name);
        }
        return models;
    }

    public static String ask(String userMessage) throws IOException {
        JsonObject userMsg = new JsonObject();
        userMsg.addProperty("role", "user");
        userMsg.addProperty("content", userMessage);
        history.add(userMsg);

        JsonObject body = new JsonObject();
        body.addProperty("model", currentModel);
        body.add("messages", history);
        body.addProperty("stream", false);

        HttpURLConnection conn = (HttpURLConnection) new URL(getChatUrl()).openConnection();
        conn.setRequestMethod("POST");
        conn.setRequestProperty("Content-Type", "application/json");
        conn.setDoOutput(true);
        conn.setConnectTimeout(10_000);
        conn.setReadTimeout(60_000);

        try (OutputStream os = conn.getOutputStream()) {
            os.write(body.toString().getBytes(StandardCharsets.UTF_8));
        }

        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) sb.append(line);
        }

        JsonObject response = JsonParser.parseString(sb.toString()).getAsJsonObject();
        String assistantContent = response
                .getAsJsonObject("message")
                .get("content").getAsString();

        JsonObject assistantMsg = new JsonObject();
        assistantMsg.addProperty("role", "assistant");
        assistantMsg.addProperty("content", assistantContent);
        history.add(assistantMsg);

        return assistantContent;
    }

    public static void clearHistory() { // for the sus one's
        while (history.size() > 0) history.remove(0);
    }
}