package io.github.antikytheramech.underhold.core;

import java.util.function.IntFunction;

/** Finds the first block that counts as cover in a column above a spawn position. */
public final class CoverScan {

    /** Returned when nothing counts as cover: the position is sky-exposed. */
    public static final int NONE = Integer.MIN_VALUE;

    private CoverScan() {}

    /**
     * First y to scan for an entity whose feet are at {@code feetY}. Feet inside a block cell
     * (standing on a dirt path, farmland, slab, soul sand, ...) mean that block is underfoot, not cover:
     * the scan starts one block higher. Feet exactly on a block boundary start at that block.
     */
    public static int startY(double feetY) {
        return (int) Math.ceil(feetY - 1e-6);
    }

    /**
     * @param fromY  spawn block y (the mob's feet)
     * @param topY   highest y that can hold cover; above it there are only leaves or non-motion-blocking
     *               blocks (Paper: heightmap MOTION_BLOCKING_NO_LEAVES)
     * @param kindAt block kind at a y of this column
     * @return y of the first cover block, or {@link #NONE}
     */
    public static int findCoverY(int fromY, int topY, IntFunction<BlockKind> kindAt,
                                 boolean transparentIsCover, boolean fluidsAreCover) {
        for (int y = fromY; y <= topY; y++) {
            switch (kindAt.apply(y)) {
                case SOLID:
                    return y;
                case FLUID:
                    if (fluidsAreCover) return y;
                    break;
                case TRANSPARENT:
                    if (transparentIsCover) return y;
                    break;
                default:
                    break;
            }
        }
        return NONE;
    }
}
