package io.github.antikytheramech.underhold.core;

/**
 * First gate of the spawn hook: which spawns Underhold handles at all. Server-independent.
 * Natural hostile spawns (phantoms excepted) go to the position check; zombie sieges are blocked
 * only when the option is on; everything else (patrols, raids, spawners, ...) is left to vanilla.
 */
public final class SpawnGate {

    /** Spawn reasons Underhold distinguishes; all others map to OTHER. */
    public enum Reason { NATURAL, VILLAGE_INVASION, OTHER }

    public enum Action {
        /** Not handled: vanilla decides. */
        IGNORE,
        /** Natural hostile spawn: decide by position (cover scan, structures). */
        EVALUATE,
        /** Zombie siege with block-village-sieges: true. */
        BLOCK_SIEGE
    }

    private SpawnGate() {}

    public static Action decide(Reason reason, boolean hostile, boolean phantom, boolean worldFiltered,
                                boolean blockSieges) {
        if (!worldFiltered) return Action.IGNORE;
        return switch (reason) {
            case NATURAL -> hostile && !phantom ? Action.EVALUATE : Action.IGNORE;
            case VILLAGE_INVASION -> blockSieges ? Action.BLOCK_SIEGE : Action.IGNORE;
            case OTHER -> Action.IGNORE;
        };
    }
}
