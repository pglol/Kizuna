package net.pglol.katamod.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import net.pglol.kata.KataCore;
import net.pglol.katamod.Characters;
import net.pglol.katamod.wear.Persona;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * The little pictures in the character screens. Each is drawn once, on a thread of its own, when it's first looked at, and again only
 * when what it's of is different (till then the old one's shown); a few a frame are handed to the graphics card. All gone when the screen shuts.
 */
final class CharacterPortraits implements AutoCloseable {
    private static final int MOST = 320, A_FRAME = 4;
    private static final long UNSEEN = 400_000_000L;
    private static int made;

    private static final class Shot {
        Identifier id;
        NativeImageBackedTexture texture;
        int w, h;
        /** What the picture's of now. */
        String shown = "";
        boolean asked;
        volatile long seen;
        long since;
    }

    private record Done(Shot shot, String what, int w, int h, int[] argb) { }

    /** Kept by the place they're shown in, not by who they're of: so a change of colour is a change of picture and not a gap. */
    private final Map<String, Shot> shots = new LinkedHashMap<>(64, 0.75f, true);
    private final ConcurrentLinkedQueue<Done> done = new ConcurrentLinkedQueue<>();
    private final ExecutorService painter = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "Kata portraits");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        return t;
    });
    private volatile boolean closed;
    // (the painter's own: the last one drawn, for one that's turning)
    private String lastKey = "";
    private CharacterPicture.Model last;

    /** Each frame, before any are shown. */
    void frame() {
        for (int i = 0; i < A_FRAME; i++) {
            Done d = done.poll();
            if (d == null) break;
            d.shot.asked = false;
            if (d.argb == null || !shots.containsValue(d.shot)) continue;
            if (d.shot.texture == null || d.shot.w != d.w || d.shot.h != d.h) {
                free(d.shot);
                d.shot.w = d.w;
                d.shot.h = d.h;
                d.shot.texture = new NativeImageBackedTexture(new NativeImage(d.w, d.h, true));
                d.shot.id = Identifier.of("kata", "portrait/" + made++);
                MinecraftClient.getInstance().getTextureManager().registerTexture(d.shot.id, d.shot.texture);
                d.shot.since = System.nanoTime();
            }
            NativeImage img = d.shot.texture.getImage();
            if (img == null) continue;
            for (int k = 0; k < d.argb.length; k++) {
                int c = d.argb[k];
                img.setColor(k % d.w, k / d.w, c & 0xFF00FF00 | (c & 255) << 16 | c >> 16 & 255);
            }
            d.shot.texture.upload();
            d.shot.shown = d.what;
        }
        Iterator<Shot> it = shots.values().iterator();
        while (shots.size() > MOST && it.hasNext()) {
            Shot s = it.next();
            if (System.nanoTime() - s.seen < UNSEEN) break;
            it.remove();
            free(s);
        }
    }

    /** The picture for this place, or null while there's none yet. look: what they look like (Characters.json), and who it is if it has to be drawn. */
    Identifier of(String place, String look, java.util.function.Supplier<Persona> who, CharacterPicture.View view, float turn, int w, int h) {
        if (closed) return null;
        Shot s = shots.computeIfAbsent(place, k -> new Shot());
        s.seen = System.nanoTime();
        int t = Math.round(turn);
        String what = look + "|" + view + "|" + t + "|" + w + "x" + h;
        if (!s.asked && !s.shown.equals(what) && w > 0 && h > 0) {
            s.asked = true;
            String key = look;
            Persona p = who.get();
            painter.execute(() -> {
                int[] argb = null;
                // (scrolled past already: not worth drawing)
                if (!closed && System.nanoTime() - s.seen < UNSEEN) try {
                    if (!key.equals(lastKey)) {
                        last = CharacterPicture.Model.of(p);
                        lastKey = key;
                    }
                    argb = CharacterPicture.draw(last, view, t, w, h);
                } catch (RuntimeException e) {
                    KataCore.LOG.error("Couldn't draw a portrait of {}", key, e);
                    argb = new int[w * h];
                }
                done.add(new Done(s, what, w, h, argb));
            });
        }
        return s.id;
    }

    /** How long the picture in this place has been there, in seconds (they fade in). */
    float age(String place) {
        Shot s = shots.get(place);
        return s == null || s.id == null ? 0 : (System.nanoTime() - s.since) / 1e9f;
    }

    /** A copy, to be altered without altering them. */
    static Persona copy(Persona p) {
        Persona q = Characters.read(Characters.json(p));
        return q == null ? new Persona() : q;
    }

    private static void free(Shot s) {
        if (s.id != null) MinecraftClient.getInstance().getTextureManager().destroyTexture(s.id);
        s.id = null;
        s.texture = null;
    }

    @Override
    public void close() {
        closed = true;
        painter.shutdownNow();
        shots.values().forEach(CharacterPortraits::free);
        shots.clear();
        done.clear();
    }
}
