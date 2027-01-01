package net.pglol.katamod.client;

import net.minecraft.text.Text;
import net.minecraft.text.TranslatableTextContent;
import net.pglol.kata.KataCore;

/**
 * Chat's for what players say and what a command answers, and nothing else: no deaths, no comings and goings, no other mods talking about
 * themselves. Those go in the log.
 */
public final class ChatOnly {
    private ChatOnly() {}

    /** An answer comes at once, or after a moment if there's work in it. */
    private static final long ANSWER = 12_000_000_000L;
    private static long asked;
    private static boolean ever;

    /** A command's been typed. */
    public static void asked() {
        asked = System.nanoTime();
        ever = true;
    }

    public static boolean shows(Text t, boolean signed) {
        String key = key(t);
        boolean said = signed || key.startsWith("commands.message.display") || key.startsWith("chat.type.") && !key.startsWith("chat.type.advancement") && !key.equals("chat.type.admin");
        boolean never = key.startsWith("chat.type.advancement") || key.equals("chat.type.admin") || key.startsWith("death.") || key.startsWith("multiplayer.player.");
        String s = t.getString();
        boolean ok = said
            || key.startsWith("chat.disabled") || key.startsWith("chat.cannotSend") || key.startsWith("chat.filtered") // (why what you typed didn't go)
            || s.startsWith("[Debug]") || s.startsWith("[hit] ") || s.startsWith("[kata] ") // (asked for by a key or a switch, and going on after it)
            || !never && ever && System.nanoTime() - asked < ANSWER;
        if (!ok) KataCore.LOG.info("[not chat] {}", s.replace('\n', ' '));
        return ok;
    }

    private static String key(Text t) {
        return t.getContent() instanceof TranslatableTextContent c ? c.getKey() : "";
    }
}
