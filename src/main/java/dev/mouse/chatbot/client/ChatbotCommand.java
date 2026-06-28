package dev.mouse.chatbot.client;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

import java.util.List;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.*;

public class ChatbotCommand {

    private static final SuggestionProvider<FabricClientCommandSource> MODEL_SUGGESTIONS =
            (context, builder) -> {
                try {
                    List<String> models = OllamaClient.fetchAvailableModels();
                    for (String m : models) builder.suggest(m);
                } catch (Exception e) {
                    builder.suggest("§cCouldn't connect to Ollama");
                }
                return builder.buildFuture();
            };

    public static void register(CommandDispatcher<FabricClientCommandSource> dispatcher) {
        dispatcher.register(
                literal("chatbot")
                        .then(argument("text", StringArgumentType.greedyString())
                                .executes(ctx -> {
                                    String input = StringArgumentType.getString(ctx, "text");
                                    sendMessage(input);
                                    return 1;
                                })
                        ).then(literal("selectModel")
                                .then(argument("model", StringArgumentType.greedyString())
                                        .suggests(MODEL_SUGGESTIONS)
                                        .executes(ctx -> {
                                            String model = StringArgumentType.getString(ctx, "model");
                                            OllamaClient.setModel(model);
                                            MinecraftClient client = MinecraftClient.getInstance();
                                            client.execute(() ->
                                                    client.inGameHud.getChatHud().addMessage(
                                                            Text.literal("§aModel changed to: §e" + model
                                                                    + " §aHistory cleared.")
                                                    )
                                            );
                                            return 1;
                                        })
                                )
                        ).then(literal("clearHistory")
                                .executes(ctx -> {
                                    OllamaClient.clearHistory();
                                    MinecraftClient client = MinecraftClient.getInstance();
                                    client.execute(() ->
                                            client.inGameHud.getChatHud().addMessage(
                                                    Text.literal("§aHistory cleared.")
                                            )
                                    );
                                    return 1;
                                })
                        ).then(literal("config")
                                .then(literal("set")
                                        .then(literal("ip")
                                                .then(argument("url", StringArgumentType.greedyString())
                                                        .executes(ctx -> {
                                                            String url = StringArgumentType.getString(ctx, "url");
                                                            OllamaClient.setBaseUrl(url);
                                                            MinecraftClient client = MinecraftClient.getInstance();
                                                            client.execute(() ->
                                                                    client.inGameHud.getChatHud().addMessage(
                                                                            Text.literal("§aOllama URL set to: §e"
                                                                                    + OllamaClient.getBaseUrl())
                                                                    )
                                                            );
                                                            return 1;
                                                        })
                                                )
                                        )
                                )
                                .then(literal("get")
                                        .executes(ctx -> {
                                            MinecraftClient client = MinecraftClient.getInstance();
                                            client.execute(() ->
                                                    client.inGameHud.getChatHud().addMessage(
                                                            Text.literal("§7Current Ollama URL: §e"
                                                                    + OllamaClient.getBaseUrl())
                                                    )
                                            );
                                            return 1;
                                        })
                                )
                        )
        );
    }

    // Hello moderator ^^
    // wanna gimme your credit card information?

    private static void sendMessage(String userMessage) {
        MinecraftClient client = MinecraftClient.getInstance();

        client.execute(() ->
                client.inGameHud.getChatHud().addMessage(
                        Text.literal("§eYou -> §b[" + OllamaClient.getCurrentModel() + "]§f: " + userMessage)
                )
        );

        Thread.ofVirtual().start(() -> {
            try {
                String response = OllamaClient.ask(userMessage);
                client.execute(() ->
                        client.inGameHud.getChatHud().addMessage(
                                Text.literal("§b[" + OllamaClient.getCurrentModel() + "]§e: " + response)
                        )
                );
            } catch (Exception e) {
                client.execute(() ->
                        client.inGameHud.getChatHud().addMessage(
                                Text.literal("§cError: " + e.getMessage())
                        )
                );
            }
        });
    }
}