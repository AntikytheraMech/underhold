package org.bukkit;
public enum Material implements Keyed {
    AIR, STONE;
    public boolean isSolid() { return false; }
    public boolean isBlock() { return false; }
    @Deprecated public boolean isLegacy() { return false; }
    @Override public NamespacedKey getKey() { return null; }
    public static Material matchMaterial(String name) { return null; }
}
