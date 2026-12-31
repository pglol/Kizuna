package net.pglol.katamod;

/** The city's things that do something to whoever's running on them (named play_...; what each does is told by its name). */
class Play extends CityKit.Thing {
    final String how;

    Play(Settings s, double[] box, String name) {
        super(s, box, false);
        how = name.substring(5);
    }
}
