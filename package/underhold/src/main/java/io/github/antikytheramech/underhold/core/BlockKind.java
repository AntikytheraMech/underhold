package io.github.antikytheramech.underhold.core;

/** How a block above a spawn position is treated by the cover scan. */
public enum BlockKind {
    /** Air and blocks that don't block motion (grass, flowers, vines, torches, ...): never cover. */
    PASSABLE,
    /** Tree canopy from {@code canopy-blocks}: never cover. */
    CANOPY,
    /** {@code transparent-blocks}: cover only if {@code transparent-blocks-count-as-cover}. */
    TRANSPARENT,
    /** Water, lava: cover only if {@code fluids-count-as-cover}. */
    FLUID,
    /** Any other motion-blocking block: cover. */
    SOLID
}
