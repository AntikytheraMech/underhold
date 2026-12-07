package io.github.antikytheramech.underhold.core;

/** Decision for a natural hostile spawn. */
public enum Verdict {
    ALLOW_UNDERGROUND(false),
    ALLOW_STRUCTURE(false),
    BLOCK_SURFACE(true),
    BLOCK_VILLAGE(true);

    private final boolean blocks;

    Verdict(boolean blocks) { this.blocks = blocks; }

    public boolean blocks() { return blocks; }
}
