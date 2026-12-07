package io.github.antikytheramech.underhold.core;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.IntFunction;

/**
 * Framework-free tests of the core logic (no dependencies, runs offline).
 * Usage: java -cp <classes> io.github.antikytheramech.underhold.core.CoreTest [path/to/config.yml]
 */
public final class CoreTest {

    private static int passed;
    private static final List<String> failures = new ArrayList<>();

    private static void check(boolean cond, String name) {
        if (cond) passed++;
        else failures.add(name);
    }

    private static void eq(Object expected, Object actual, String name) {
        check(expected.equals(actual), name + " (expected " + expected + ", got " + actual + ")");
    }

    private static final BooleanSupplier YES = () -> true;
    private static final BooleanSupplier NO = () -> false;
    private static final BooleanSupplier BOOM = () -> { throw new AssertionError("must not be evaluated"); };

    public static void main(String[] args) throws IOException {
        glob();
        coverScan();
        policy();
        spawnGate();
        if (args.length > 0) defaultConfig(Path.of(args[0]));
        System.out.println("CoreTest: " + passed + " passed, " + failures.size() + " failed");
        failures.forEach(f -> System.out.println("  FAIL " + f));
        if (!failures.isEmpty()) System.exit(1);
    }

    // ---------------------------------------------------------------- Glob

    private static boolean m(String pattern, String id) {
        return Glob.anyMatch(List.of(Glob.compile(pattern)), id);
    }

    private static void glob() {
        check(m("minecraft:igloo", "minecraft:igloo"), "glob exact");
        check(!m("minecraft:igloo", "minecraft:igloo2"), "glob exact is anchored");
        check(m("igloo", "minecraft:igloo"), "glob default namespace");
        check(m("minecraft:village_*", "minecraft:village_plains"), "glob trailing *");
        check(!m("minecraft:village_*", "towns_and_towers:village_forest"), "glob namespace respected");
        check(m("*:village_*", "towns_and_towers:village_forest"), "glob leading * across namespace");
        check(m("towns_and_towers:*village_*", "towns_and_towers:exclusives/village_classic"), "glob * across '/'");
        check(m("ns:*tavern*", "ns:tavern_oak"), "glob infix both sides");
        check(m("NS:Tavern_*", "ns:TAVERN_OAK"), "glob case-insensitive");
        check(m("ns:a.b", "ns:a.b") && !m("ns:a.b", "ns:axb"), "glob dot is literal");
        check(m("ns:*", "ns:x/y/z"), "glob namespace wildcard");
        check(!Glob.anyMatch(List.of(), "minecraft:igloo"), "glob empty list");
    }

    // ---------------------------------------------------------------- CoverScan

    private static IntFunction<BlockKind> column(Map<Integer, BlockKind> blocks) {
        return y -> blocks.getOrDefault(y, BlockKind.PASSABLE);
    }

    private static int scan(Map<Integer, BlockKind> col, int from, int top, boolean transparentCover, boolean fluidCover) {
        return CoverScan.findCoverY(from, top, column(col), transparentCover, fluidCover);
    }

    private static void coverScan() {
        Map<Integer, BlockKind> open = Map.of();
        eq(CoverScan.NONE, scan(open, 64, 63, false, true), "cover: open sky (top below spawn)");

        Map<Integer, BlockKind> cave = Map.of(70, BlockKind.SOLID, 90, BlockKind.SOLID);
        eq(70, scan(cave, 64, 90, false, true), "cover: first solid block");

        Map<Integer, BlockKind> forest = new LinkedHashMap<>();
        for (int y = 66; y <= 80; y++) forest.put(y, y % 3 == 0 ? BlockKind.CANOPY : BlockKind.PASSABLE);
        eq(CoverScan.NONE, scan(forest, 64, 80, false, true), "cover: canopy only = sky");
        forest.put(85, BlockKind.SOLID);
        eq(85, scan(forest, 64, 85, false, true), "cover: solid above canopy (overhang)");

        Map<Integer, BlockKind> glass = Map.of(68, BlockKind.TRANSPARENT);
        eq(CoverScan.NONE, scan(glass, 64, 68, false, true), "cover: glass not cover");
        eq(68, scan(glass, 64, 68, true, true), "cover: glass cover when configured");

        Map<Integer, BlockKind> water = Map.of(60, BlockKind.FLUID, 61, BlockKind.FLUID);
        eq(60, scan(water, 60, 61, false, true), "cover: fluid cover (drowned)");
        eq(CoverScan.NONE, scan(water, 60, 61, false, false), "cover: fluid not cover when configured");

        Map<Integer, BlockKind> mixed = Map.of(65, BlockKind.TRANSPARENT, 66, BlockKind.CANOPY, 67, BlockKind.SOLID);
        eq(67, scan(mixed, 64, 67, false, true), "cover: skips glass and canopy to solid");
        eq(CoverScan.NONE, scan(mixed, 64, 66, false, true), "cover: stops at top");

        // start of the scan from the feet position (1.0.1: partial blocks underfoot aren't cover)
        eq(64, CoverScan.startY(64.0), "startY: feet on a full block");
        eq(65, CoverScan.startY(64.9375), "startY: on a dirt path / farmland");
        eq(65, CoverScan.startY(64.5), "startY: on a bottom slab");
        eq(65, CoverScan.startY(64.125), "startY: on a snow layer");
        eq(64, CoverScan.startY(63.9999999), "startY: rounding noise below a boundary");
        eq(-12, CoverScan.startY(-12.0), "startY: negative boundary");
        eq(0, CoverScan.startY(-0.5), "startY: negative fraction");
        Map<Integer, BlockKind> path = Map.of(64, BlockKind.SOLID);
        eq(CoverScan.NONE, scan(path, CoverScan.startY(64.9375), 64, false, true),
                "cover: standing on a dirt path under open sky = sky-exposed");
        Map<Integer, BlockKind> slabRoof = Map.of(64, BlockKind.SOLID, 67, BlockKind.SOLID);
        eq(67, scan(slabRoof, CoverScan.startY(64.5), 67, false, true), "cover: on a slab under a roof = roof");
    }

    // ---------------------------------------------------------------- SpawnPolicy

    private static SpawnPolicy samplePolicy() {
        return new SpawnPolicy(
                Glob.compileAll(List.of("minecraft:village_*", "pack:*tavern*")),
                Glob.compileAll(List.of("minecraft:pillager_outpost", "pack:*")));
    }

    private static StructureHit hit(String id, BooleanSupplier inPiece, BooleanSupplier friendly) {
        return new StructureHit(id, inPiece, friendly);
    }

    // ---------------------------------------------------------------- SpawnGate

    private static void spawnGate() {
        SpawnGate.Reason N = SpawnGate.Reason.NATURAL, S = SpawnGate.Reason.VILLAGE_INVASION, O = SpawnGate.Reason.OTHER;
        SpawnGate.Action I = SpawnGate.Action.IGNORE, E = SpawnGate.Action.EVALUATE, B = SpawnGate.Action.BLOCK_SIEGE;
        for (boolean sieges : new boolean[] {false, true}) {
            String o = " (sieges " + sieges + ")";
            eq(E, SpawnGate.decide(N, true, false, true, sieges), "gate natural hostile evaluated" + o);
            eq(I, SpawnGate.decide(N, true, true, true, sieges), "gate phantom ignored" + o);
            eq(I, SpawnGate.decide(N, false, false, true, sieges), "gate natural passive ignored" + o);
            eq(I, SpawnGate.decide(N, true, false, false, sieges), "gate unfiltered world ignored" + o);
            eq(I, SpawnGate.decide(O, true, false, true, sieges), "gate other reasons (raid, patrol, spawner) ignored" + o);
            eq(I, SpawnGate.decide(S, true, false, false, sieges), "gate siege in unfiltered world ignored" + o);
        }
        eq(I, SpawnGate.decide(S, true, false, true, false), "gate siege vanilla by default");
        eq(B, SpawnGate.decide(S, true, false, true, true), "gate siege blocked with option");
    }

    private static void policy() {
        SpawnPolicy p = samplePolicy();
        eq("village", p.classify("minecraft:village_plains"), "classify village");
        eq("village", p.classify("pack:tavern_oak"), "classify village before dangerous");
        eq("dangerous", p.classify("pack:ruins"), "classify dangerous");
        eq("ordinary", p.classify("minecraft:ruined_portal"), "classify ordinary");

        eq(Verdict.BLOCK_SURFACE, p.decide(true, List.of(), null), "decide: open surface");
        eq(Verdict.ALLOW_UNDERGROUND, p.decide(false, List.of(), null), "decide: covered");
        eq(Verdict.BLOCK_SURFACE, p.decide(true, List.of(hit("minecraft:ruined_portal", BOOM, BOOM)), null),
                "decide: ordinary structure follows surface rule (lazy suppliers)");
        eq(Verdict.ALLOW_STRUCTURE, p.decide(true, List.of(hit("minecraft:pillager_outpost", BOOM, BOOM)), null),
                "decide: dangerous structure on open ground");
        eq(Verdict.BLOCK_VILLAGE, p.decide(false, List.of(hit("minecraft:village_plains", YES, YES)), null),
                "decide: friendly village, dark house interior");
        eq(Verdict.BLOCK_VILLAGE, p.decide(true, List.of(hit("minecraft:village_plains", NO, YES)), null),
                "decide: friendly village, open ground");
        eq(Verdict.ALLOW_UNDERGROUND, p.decide(false, List.of(hit("minecraft:village_plains", NO, YES)), null),
                "decide: cave below friendly village");
        eq(Verdict.ALLOW_STRUCTURE, p.decide(true, List.of(hit("minecraft:village_plains", YES, NO)), null),
                "decide: zombie/empty village is dangerous");
        eq(Verdict.BLOCK_VILLAGE, p.decide(true, List.of(
                        hit("minecraft:pillager_outpost", BOOM, BOOM), hit("minecraft:village_plains", NO, YES)), null),
                "decide: friendly village wins over overlapping dangerous structure");

        List<String> report = new ArrayList<>();
        p.decide(true, List.of(hit("minecraft:ruined_portal", NO, NO), hit("pack:ruins", NO, NO)), report::add);
        eq(List.of("minecraft:ruined_portal: ordinary (surface rule)", "pack:ruins: dangerous"), report, "decide: report lines");

        check(Verdict.BLOCK_SURFACE.blocks() && Verdict.BLOCK_VILLAGE.blocks()
                && !Verdict.ALLOW_STRUCTURE.blocks() && !Verdict.ALLOW_UNDERGROUND.blocks(), "verdict blocks()");
    }

    // ---------------------------------------------------------------- shipped config.yml

    /** Minimal reader for top-level string lists ("key:" followed by "  - item" lines). */
    static List<String> yamlList(List<String> lines, String key) {
        List<String> out = new ArrayList<>();
        boolean in = false;
        for (String raw : lines) {
            String line = raw.stripTrailing();
            if (line.isEmpty() || line.stripLeading().startsWith("#")) continue;
            if (!line.startsWith(" ")) {
                in = line.equals(key + ":");
                continue;
            }
            if (in && line.stripLeading().startsWith("- ")) {
                String v = line.stripLeading().substring(2).trim();
                if (v.startsWith("\"") && v.endsWith("\"")) v = v.substring(1, v.length() - 1);
                out.add(v);
            }
        }
        return out;
    }

    /** Structure IDs from a real world (vanilla, Towns and Towers, Dungeons and Taverns) and their expected class. */
    private static void defaultConfig(Path config) throws IOException {
        List<String> lines = Files.readAllLines(config, StandardCharsets.UTF_8);
        List<String> villages = yamlList(lines, "village-structures");
        List<String> dangerous = yamlList(lines, "dangerous-structures");
        check(!villages.isEmpty() && !dangerous.isEmpty(), "config: lists present");
        SpawnPolicy p = new SpawnPolicy(Glob.compileAll(villages), Glob.compileAll(dangerous));

        Map<String, String> expected = new LinkedHashMap<>();
        expected.put("minecraft:village_plains", "village");
        expected.put("minecraft:pillager_outpost", "dangerous");
        expected.put("minecraft:swamp_hut", "dangerous");
        expected.put("minecraft:stronghold", "dangerous");
        expected.put("minecraft:monument", "dangerous");   // guardians; needed since fluids are not cover by default
        expected.put("minecraft:ruined_portal", "ordinary");
        expected.put("minecraft:fortress", "ordinary");
        expected.put("towns_and_towers:pillager_outpost_forest", "dangerous");
        expected.put("towns_and_towers:exclusives/pillager_outpost_classic", "dangerous");
        expected.put("towns_and_towers:village_ocean", "village");
        expected.put("towns_and_towers:exclusives/village_piglin", "village");
        expected.put("towns_and_towers:mimic_desert", "ordinary");
        expected.put("towns_and_towers:wreckage_ocean", "ordinary");
        expected.put("nova_structures:tavern_oak", "village");
        expected.put("nova_structures:village_birch", "village");
        expected.put("nova_structures:hamlet", "dangerous");            // Nether structure, no villagers expected
        expected.put("nova_structures:underground_house", "dangerous"); // no villagers (server check)
        expected.put("nova_structures:remnant_classic_village", "dangerous");
        expected.put("nova_structures:jungle_ruins", "dangerous");
        expected.put("nova_structures:mangrove_witch_hut", "dangerous");
        expected.forEach((id, cls) -> eq(cls, p.classify(id), "config: " + id));

        List<String> canopy = yamlList(lines, "canopy-blocks");
        check(canopy.contains("#minecraft:logs") && canopy.contains("#minecraft:leaves"), "config: canopy tags");
        check(yamlList(lines, "transparent-blocks").contains("#minecraft:impermeable"), "config: transparent tag");
        check(lines.contains("transparent-blocks-count-as-cover: false"), "config: glass not cover by default");
        check(lines.contains("fluids-count-as-cover: false"), "config: fluids not cover by default");
        check(lines.contains("block-village-sieges: true"), "config: sieges blocked by default");
        check(!villages.contains("nova_structures:hamlet") && !villages.contains("nova_structures:underground_house"),
              "config: hamlet and underground_house not listed as villages");
        check(yamlList(lines, "worlds").equals(List.of("world")), "config: worlds default");
    }
}
