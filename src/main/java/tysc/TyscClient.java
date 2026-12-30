package tysc;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;

public class TyscClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("tysc-twitch.txt");
        try {
            if (!Files.exists(file)) Files.write(file, new byte[0]);
            String channel = new String(Files.readAllBytes(file), Charset.forName("UTF-8"))
                    .replace("\uFEFF", "").trim().replace("#", "");
            if (!channel.matches("[A-Za-z0-9_]{1,25}")) {
                ChatStore.add("\u00a74[TYSC] Put your channel name in config/tysc-twitch.txt and restart");
                return;
            }
            Thread t = new Thread(new TwitchChat(channel), "tysc-twitch");
            t.setDaemon(true);
            t.start();
        } catch (IOException e) {
            System.out.println("[TYSC] Cannot read config: " + e);
        }
    }
}
