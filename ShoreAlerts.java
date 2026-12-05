package shore.alerts;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

public class ShoreAlerts implements ClientModInitializer {
    private final AlertHud hud = new AlertHud();
    private Pattern pattern;
    private String lastMessage = "(nothing yet)";

    @Override
    public void onInitializeClient() {
        pattern = loadPattern();
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("shorealerts", "alerts"), hud::render);

        // Only server (system) messages. Signed player chat uses a different event.
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay) return;
            lastMessage = message.getString();
            Donation d = Donation.parse(pattern, lastMessage);
            if (d != null && d.tier() > 0) hud.add(d);
        });

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> dispatcher.register(
            literal("shore")
                .then(literal("test")
                    .then(argument("name", StringArgumentType.word())
                        .then(argument("amount", StringArgumentType.word()).executes(c -> {
                            Donation d = new Donation(StringArgumentType.getString(c, "name"),
                                Donation.number(StringArgumentType.getString(c, "amount")));
                            if (d.tier() > 0) hud.add(d);
                            else c.getSource().sendFeedback(Component.literal("Use 10m or more, e.g. /shore test Steve 10b"));
                            return 1;
                        }))))
                .then(literal("last").executes(c -> {
                    c.getSource().sendFeedback(Component.literal("Last server message: [" + lastMessage + "]"));
                    return 1;
                }))
                .then(literal("reload").executes(c -> {
                    pattern = loadPattern();
                    c.getSource().sendFeedback(Component.literal("Shore alerts reloaded"));
                    return 1;
                }))));
    }

    private static Pattern loadPattern() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("shorealerts.txt");
        try {
            if (!Files.exists(file)) Files.writeString(file, Donation.DEFAULT_PATTERN);
            return Donation.compile(Files.readString(file).trim());
        } catch (Exception e) {
            System.err.println("[shorealerts] bad config, using default: " + e);
            return Donation.compile(Donation.DEFAULT_PATTERN);
        }
    }
}
