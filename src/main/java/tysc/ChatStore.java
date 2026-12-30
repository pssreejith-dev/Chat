package tysc;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Thread-safe list of recent messages. */
public final class ChatStore {
    private static final int MAX_LINES = 3;
    private static final long LIFETIME_MS = 15000;
    private static final ArrayDeque<Entry> ENTRIES = new ArrayDeque<Entry>();

    private static final class Entry {
        final String text;
        final long time = System.currentTimeMillis();
        Entry(String text) { this.text = text; }
    }

    public static synchronized void add(String text) {
        ENTRIES.addLast(new Entry(text));
        while (ENTRIES.size() > MAX_LINES) ENTRIES.removeFirst();
    }

    public static synchronized List<String> visible() {
        long now = System.currentTimeMillis();
        for (Iterator<Entry> it = ENTRIES.iterator(); it.hasNext(); ) {
            if (now - it.next().time > LIFETIME_MS) it.remove();
        }
        List<String> out = new ArrayList<String>(ENTRIES.size());
        for (Entry e : ENTRIES) out.add(e.text);
        return out;
    }
}
