package tysc;

import com.mojang.blaze3d.platform.GlStateManager;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Locale;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawableHelper;
import org.lwjgl.BufferUtils;
import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

/** Paints each message onto the honey bubble with a TTF font, then draws it. */
public final class Bubbles {
    private static final int WIDTH = 200;
    private static final int HEIGHT = 66;
    private static final Map<String, Integer> TEXTURES = new HashMap<String, Integer>();
    private static BufferedImage background;
    private static Font font;
    private static boolean failed;

    private static final File CONFIG = FabricLoader.getInstance().getConfigDir().toFile();
    private static final File FONTS = new File(CONFIG, "tysc-fonts");
    private static final File CHOICE = new File(CONFIG, "tysc-font-choice.txt");
    private static boolean keyWasDown;

    public static void draw() {
        boolean down = Keyboard.isKeyDown(Keyboard.KEY_F8);
        if (down && !keyWasDown && MinecraftClient.getInstance().currentScreen == null) nextFont();
        keyWasDown = down;
        List<String> messages = ChatStore.visible();
        for (Iterator<Map.Entry<String, Integer>> it = TEXTURES.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<String, Integer> e = it.next();
            if (!messages.contains(e.getKey())) {
                GlStateManager.bindTexture(0);
                GL11.glDeleteTextures(e.getValue());
                it.remove();
            }
        }
        if (messages.isEmpty() || failed) return;
        if (background == null) load();
        if (failed) return;
        int y = 4;
        for (String message : messages) {
            Integer id = TEXTURES.get(message);
            if (id == null) {
                id = upload(paint(message));
                TEXTURES.put(message, id);
            }
            GlStateManager.enableBlend();
            GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
            GlStateManager.bindTexture(id);
            DrawableHelper.drawTexture(4, y, 0, 0, WIDTH, HEIGHT, WIDTH, HEIGHT);
            y += HEIGHT + 2;
        }
    }

    private static void load() {
        try (InputStream in = Bubbles.class.getResourceAsStream("/tysc_honey.png")) {
            if (in == null) throw new IOException("tysc_honey.png is missing");
            background = ImageIO.read(in);
        } catch (IOException e) {
            failed = true;
            System.out.println("[TYSC] Cannot load bubble: " + e);
            return;
        }
        FONTS.mkdirs();
        useFont(savedChoice());
    }

    /** Switches to the next font in config/tysc-fonts, then back to the default. */
    private static void nextFont() {
        FONTS.mkdirs();
        List<String> names = new ArrayList<String>();
        String[] files = FONTS.list();
        if (files != null) {
            for (String f : files) {
                if (f.toLowerCase(Locale.ROOT).matches(".*\\.(ttf|otf)")) names.add(f);
            }
        }
        Collections.sort(names);
        names.add(0, "");
        String next = names.get((names.indexOf(savedChoice()) + 1) % names.size());
        try {
            Files.write(CHOICE.toPath(), next.getBytes("UTF-8"));
        } catch (IOException e) {
            System.out.println("[TYSC] Cannot save the font choice: " + e);
        }
        useFont(next);
        for (int id : TEXTURES.values()) {
            GlStateManager.bindTexture(0);
            GL11.glDeleteTextures(id);
        }
        TEXTURES.clear();
        ChatStore.add("\u00a72[TYSC] Font: " + (next.isEmpty() ? "Default" : next));
    }

    private static String savedChoice() {
        try {
            return CHOICE.isFile() ? new String(Files.readAllBytes(CHOICE.toPath()), "UTF-8").trim() : "";
        } catch (IOException e) {
            return "";
        }
    }

    private static void useFont(String name) {
        font = new Font("SansSerif", Font.PLAIN, 50);
        if (name.isEmpty()) return;
        try {
            font = Font.createFont(Font.TRUETYPE_FONT, new File(FONTS, name)).deriveFont(56f);
        } catch (FontFormatException | IOException e) {
            System.out.println("[TYSC] Cannot read the font: " + e);
        }
    }

    private static BufferedImage paint(String message) {
        BufferedImage image = new BufferedImage(background.getWidth(), background.getHeight(),
                BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.drawImage(background, 0, 0, null);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setFont(font);
        FontMetrics metrics = g.getFontMetrics();

        int split = message.indexOf("\u00a7r");
        int nameEnd = split < 0 ? 0 : message.substring(0, split).replaceAll("\u00a7.", "").length();
        String text = message.replaceAll("\u00a7.", "");

        int x = 96, y = 112, line = 0;
        for (int i = 0; i < text.length(); i++) {
            String c = String.valueOf(text.charAt(i));
            int w = metrics.stringWidth(c);
            if (x + w > 690) {
                if (++line > 1) break;
                x = 96;
                y += 54;
            }
            g.setColor(i < nameEnd ? new Color(0x7A1400) : new Color(0x5A2406));
            g.drawString(c, x, y);
            x += w;
        }
        g.dispose();
        return image;
    }

    private static int upload(BufferedImage image) {
        int w = image.getWidth(), h = image.getHeight();
        ByteBuffer buffer = BufferUtils.createByteBuffer(w * h * 4);
        for (int argb : image.getRGB(0, 0, w, h, null, 0, w)) {
            buffer.put((byte) (argb >> 16)).put((byte) (argb >> 8)).put((byte) argb).put((byte) (argb >>> 24));
        }
        buffer.flip();
        int id = GL11.glGenTextures();
        GlStateManager.bindTexture(id);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, w, h, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, buffer);
        return id;
    }
}
