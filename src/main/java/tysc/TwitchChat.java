package tysc;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.net.Socket;
import javax.net.ssl.SSLSocketFactory;

/** Read-only anonymous Twitch IRC client. No login or token needed. */
public final class TwitchChat implements Runnable {
    private final String channel;

    public TwitchChat(String channel) { this.channel = channel.toLowerCase(java.util.Locale.ROOT); }

    @Override
    public void run() {
        while (true) {
            try {
                connect();
            } catch (IOException e) {
                System.out.println("[TYSC] Twitch connection error: " + e);
            }
            try {
                Thread.sleep(5000);
            } catch (InterruptedException e) {
                return;
            }
        }
    }

    private void connect() throws IOException {
        Socket socket = SSLSocketFactory.getDefault().createSocket("irc.chat.twitch.tv", 6697);
        try {
            socket.setSoTimeout(360000);
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), "UTF-8"));
            Writer out = new OutputStreamWriter(socket.getOutputStream(), "UTF-8");
            send(out, "NICK justinfan" + (10000 + (int) (Math.random() * 80000)));
            send(out, "JOIN #" + channel);
            ChatStore.add("\u00a72[TYSC] Connecting to " + channel);
            String line;
            while ((line = in.readLine()) != null) {
                if (line.startsWith("PING")) {
                    send(out, "PONG" + line.substring(4));
                    continue;
                }
                String shown = format(line);
                if (shown != null) ChatStore.add(shown);
            }
        } finally {
            socket.close();
        }
    }

    private static void send(Writer out, String s) throws IOException {
        out.write(s + "\r\n");
        out.flush();
    }

    /** ":nick!user@host PRIVMSG #chan :text" to "nick: text", otherwise null. */
    static String format(String line) {
        int cmd = line.indexOf(" PRIVMSG #");
        int bang = line.indexOf('!');
        if (!line.startsWith(":") || cmd < 0 || bang < 0 || bang > cmd) return null;
        int colon = line.indexOf(" :", cmd);
        if (colon < 0) return null;
        String text = line.substring(colon + 2).replace("\u00a7", "");
        if (text.length() > 80) text = text.substring(0, 80) + "...";
        return "\u00a74" + line.substring(1, bang) + ":\u00a7r " + text;
    }
}
