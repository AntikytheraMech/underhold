package io.github.antikytheramech.underhold.core;

import java.util.List;
import java.util.function.Consumer;
import java.util.regex.Pattern;

/** Structure classification and the spawn decision; free of server API so it can be unit-tested. */
public final class SpawnPolicy {

    public static final String VILLAGE = "village";
    public static final String DANGEROUS = "dangerous";
    public static final String ORDINARY = "ordinary";

    private final List<Pattern> villages;
    private final List<Pattern> dangerous;

    public SpawnPolicy(List<Pattern> villages, List<Pattern> dangerous) {
        this.villages = List.copyOf(villages);
        this.dangerous = List.copyOf(dangerous);
    }

    /** Village patterns win over dangerous ones. */
    public String classify(String id) {
        if (Glob.anyMatch(villages, id)) return VILLAGE;
        if (Glob.anyMatch(dangerous, id)) return DANGEROUS;
        return ORDINARY;
    }

    /**
     * @param sky    true if nothing above the position counts as cover
     * @param hits   structures whose bounding box contains the position
     * @param report receives explanation lines (may be null)
     */
    public Verdict decide(boolean sky, List<StructureHit> hits, Consumer<String> report) {
        Consumer<String> out = report != null ? report : s -> { };
        boolean dangerousHere = false;
        for (StructureHit h : hits) {
            String cls = classify(h.id());
            if (VILLAGE.equals(cls)) {
                boolean friendly = h.friendly().getAsBoolean();
                boolean inPiece = h.inPiece().getAsBoolean();
                out.accept(h.id() + ": village, " + (friendly ? "friendly" : "zombie/empty")
                        + (inPiece ? ", inside a piece" : ""));
                if (friendly) {
                    // houses (also dark interiors), roads, fields, open village ground
                    if (inPiece || sky) return Verdict.BLOCK_VILLAGE;
                } else {
                    dangerousHere = true;
                }
            } else if (DANGEROUS.equals(cls)) {
                out.accept(h.id() + ": dangerous");
                dangerousHere = true;
            } else {
                out.accept(h.id() + ": ordinary (surface rule)");
            }
        }
        if (dangerousHere) return Verdict.ALLOW_STRUCTURE;
        return sky ? Verdict.BLOCK_SURFACE : Verdict.ALLOW_UNDERGROUND;
    }
}
