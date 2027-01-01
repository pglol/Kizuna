package net.pglol.katamod.wear;

/** Where something's worn, in the order it's put on (what comes later goes over what came before). */
public enum Slot {
    SOCKS("Socks"), BOTTOM("Bottoms"), TOP("Tops"), SHOES("Shoes"), OUTER("Jackets"), NECK("Neck"), HANDS("Hands"), BAG("Bags"), EYES("Glasses"), EARS("Ears"), HEAD("Hats");

    public final String label;

    Slot(String label) {
        this.label = label;
    }
}
