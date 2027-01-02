package net.pglol.katamod.client;

import net.minecraft.text.Text;
import net.minecraft.text.TranslatableTextContent;
import net.pglol.kata.KataCore;

/**
 * Chat's for what players say and what a command answers, and nothing else: no deaths, no other mods talking about
 * themselves. Those go in the log. Who's come and who's gone is said in our own way (`look`).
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

    /** Somebody's come, or gone: a mark (theirs, if they're in your party) and a few words, in place of the yellow line. */
    public static Text look(Text t) {
        String key = key(t);
        boolean in = key.startsWith("multiplayer.player.joined"), out = key.equals("multiplayer.player.left");
        if (!in && !out || !(t.getContent() instanceof TranslatableTextContent c) || c.getArgs().length == 0) return t;
        Object who = c.getArgs()[0];
        String name = who instanceof Text x ? x.getString() : String.valueOf(who);
        int mark = PartyView.colour(name, in ? 0xE0A64A : 0x8E887C);
        return Text.empty()
            .append(Text.literal(in ? "\u25C6 " : "\u25C7 ").styled(s -> s.withColor(mark)))
            .append(Text.literal(name).styled(s -> s.withColor(in ? 0xF2ECE0 : 0xDAD3C6)))
            .append(Text.literal(in ? " just got into town" : " headed home").styled(s -> s.withColor(0xC4BDAF)));
    }

    public static boolean shows(Text t, boolean signed) {
        String key = key(t);
        if (key.startsWith("multiplayer.player.")) return true;
        boolean said = signed || key.startsWith("commands.message.display") || key.startsWith("chat.type.") && !key.startsWith("chat.type.advancement") && !key.equals("chat.type.admin");
        boolean never = key.startsWith("chat.type.advancement") || key.equals("chat.type.admin") || key.startsWith("death.");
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
