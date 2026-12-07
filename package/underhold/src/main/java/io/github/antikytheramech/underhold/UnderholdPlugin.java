package io.github.antikytheramech.underhold;

import io.github.antikytheramech.underhold.core.BlockKind;
import io.github.antikytheramech.underhold.core.CoverScan;
import io.github.antikytheramech.underhold.core.Glob;
import io.github.antikytheramech.underhold.core.SpawnGate;
import io.github.antikytheramech.underhold.core.SpawnPolicy;
import io.github.antikytheramech.underhold.core.StructureHit;
import io.github.antikytheramech.underhold.core.Verdict;
import org.bukkit.Bukkit;
import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Phantom;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.generator.structure.GeneratedStructure;
import org.bukkit.generator.structure.Structure;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Pattern;

/**
 * Underhold: natural hostile spawns only underground and in dangerous structures;
 * friendly villages stay safe; zombie sieges optionally blocked; phantoms and all other spawns are untouched.
 */
public final class UnderholdPlugin extends JavaPlugin implements Listener {

    private static final String PREFIX = "[Underhold] ";
    private static final List<String> SUBCOMMANDS = List.of("check", "list", "reload");

    private record CacheEntry(boolean friendly, long time) {}

    private Set<String> worlds = Set.of();
    private SpawnPolicy policy = new SpawnPolicy(List.of(), List.of());
    private final Set<Material> canopy = EnumSet.noneOf(Material.class);
    private final Set<Material> transparent = EnumSet.noneOf(Material.class);
    private boolean transparentIsCover = false;
    private boolean fluidsAreCover = false;
    private boolean blockSieges = true;
    private long cacheMs = 10_000;
    private boolean debug;
    private int dangerousCount;
    private int villageCount;
    private final Map<String, CacheEntry> villageCache = new HashMap<>();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        loadSettings();
        getServer().getPluginManager().registerEvents(this, this);
        getServer().getScheduler().runTaskTimer(this, () -> {
            long now = System.currentTimeMillis();
            villageCache.values().removeIf(c -> now - c.time() > cacheMs);
        }, 1200L, 1200L);
    }

    private void loadSettings() {
        reloadConfig();
        FileConfiguration c = getConfig();
        // add keys introduced in newer versions to an existing config.yml; existing values are kept
        c.options().copyDefaults(true);
        saveConfig();

        worlds = new HashSet<>(c.getStringList("worlds"));
        List<String> dangerous = c.getStringList("dangerous-structures");
        List<String> villages = c.getStringList("village-structures");
        policy = new SpawnPolicy(Glob.compileAll(villages), Glob.compileAll(dangerous));
        dangerousCount = dangerous.size();
        villageCount = villages.size();
        transparentIsCover = c.getBoolean("transparent-blocks-count-as-cover", false);
        fluidsAreCover = c.getBoolean("fluids-count-as-cover", false);
        blockSieges = c.getBoolean("block-village-sieges", true);
        cacheMs = Math.max(1, c.getLong("village-cache-seconds", 10)) * 1000L;
        debug = c.getBoolean("debug", false);
        parseBlocks(c.getStringList("canopy-blocks"), "canopy-blocks", canopy);
        parseBlocks(c.getStringList("transparent-blocks"), "transparent-blocks", transparent);
        villageCache.clear();
        getLogger().info("worlds=" + worlds + " dangerous=" + dangerousCount
                + " village patterns=" + villageCount + " canopy blocks=" + canopy.size()
                + " transparent blocks=" + transparent.size() + (transparentIsCover ? " (cover)" : " (not cover)")
                + " village sieges=" + (blockSieges ? "blocked" : "vanilla"));
    }

    /** Entries: "ns:id", "ns:*pattern*" (wildcard), "#ns:tag"; namespace defaults to minecraft. */
    private void parseBlocks(List<String> entries, String key, Set<Material> out) {
        out.clear();
        for (String entry : entries) {
            String e = entry.trim().toLowerCase(Locale.ROOT);
            if (e.startsWith("#")) {
                NamespacedKey k = NamespacedKey.fromString(e.substring(1));
                Tag<Material> tag = k == null ? null : Bukkit.getTag(Tag.REGISTRY_BLOCKS, k, Material.class);
                if (tag != null) out.addAll(tag.getValues());
                else getLogger().warning("unknown block tag in " + key + ": " + entry);
            } else if (e.contains("*")) {
                Pattern pat = Glob.compile(e);
                int before = out.size();
                for (Material m : Material.values()) {
                    if (!m.isLegacy() && m.isBlock() && pat.matcher(m.getKey().toString()).matches()) out.add(m);
                }
                if (out.size() == before) getLogger().warning("pattern matches no block in " + key + ": " + entry);
            } else {
                Material m = Material.matchMaterial(e);
                if (m != null && m.isBlock()) out.add(m);
                else getLogger().warning("unknown block in " + key + ": " + entry);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSpawn(CreatureSpawnEvent e) {
        // Natural hostile spawns by position; sieges only with the option; patrols, raids, spawners etc. untouched
        SpawnGate.Reason reason = switch (e.getSpawnReason()) {
            case NATURAL -> SpawnGate.Reason.NATURAL;
            case VILLAGE_INVASION -> SpawnGate.Reason.VILLAGE_INVASION;
            default -> SpawnGate.Reason.OTHER;
        };
        Location l = e.getLocation();
        SpawnGate.Action action = SpawnGate.decide(reason, e.getEntity() instanceof Enemy,
                e.getEntity() instanceof Phantom, worlds.contains(l.getWorld().getName()), blockSieges);
        if (action == SpawnGate.Action.IGNORE) return;
        if (action == SpawnGate.Action.BLOCK_SIEGE) {
            e.setCancelled(true);
            if (debug) {
                getLogger().info(e.getEntityType() + " @ " + l.getBlockX() + " " + l.getBlockY() + " " + l.getBlockZ()
                        + " -> siege blocked");
            }
            return;
        }

        Verdict v = evaluate(l, null);
        if (v.blocks()) e.setCancelled(true);
        if (debug) {
            getLogger().info(e.getEntityType() + " @ " + l.getBlockX() + " " + l.getBlockY() + " " + l.getBlockZ() + " -> " + v);
        }
    }

    private BlockKind kindOf(Block b) {
        if (b.isLiquid()) return BlockKind.FLUID;
        Material m = b.getType();
        if (!m.isSolid()) return BlockKind.PASSABLE;
        if (canopy.contains(m)) return BlockKind.CANOPY;
        if (transparent.contains(m)) return BlockKind.TRANSPARENT;
        return BlockKind.SOLID;
    }

    /** Decision for a natural hostile spawn at l; report != null collects explanation lines. */
    private Verdict evaluate(Location l, List<String> report) {
        World w = l.getWorld();
        int x = l.getBlockX();
        int z = l.getBlockZ();
        // Above this height there are only leaves or non-motion-blocking blocks
        int top = w.getHighestBlockYAt(x, z, HeightMap.MOTION_BLOCKING_NO_LEAVES);
        int coverY = CoverScan.findCoverY(CoverScan.startY(l.getY()), top, y -> kindOf(w.getBlockAt(x, y, z)),
                transparentIsCover, fluidsAreCover);
        boolean sky = coverY == CoverScan.NONE;
        if (report != null) {
            report.add(sky ? "sky-exposed (only air/canopy above)"
                    : "covered by " + w.getBlockAt(x, coverY, z).getType().getKey() + " at y " + coverY);
        }

        Vector v = l.toVector();
        List<StructureHit> hits = new ArrayList<>();
        for (GeneratedStructure s : l.getChunk().getStructures()) {
            if (!s.getBoundingBox().contains(v)) continue;
            String id = s.getStructure().getKey().toString().toLowerCase(Locale.ROOT);
            hits.add(new StructureHit(id,
                    () -> s.getPieces().stream().anyMatch(p -> p.getBoundingBox().contains(v)),
                    () -> isFriendly(w, s)));
        }
        return policy.decide(sky, hits, report == null ? null : report::add);
    }

    /** Friendly = at least one living villager inside the structure's bounding box (cached). */
    private boolean isFriendly(World w, GeneratedStructure s) {
        BoundingBox bb = s.getBoundingBox();
        String key = w.getName() + ":" + (int) bb.getMinX() + "," + (int) bb.getMinZ()
                + "," + (int) bb.getMaxX() + "," + (int) bb.getMaxZ();
        long now = System.currentTimeMillis();
        CacheEntry c = villageCache.get(key);
        if (c != null && now - c.time() < cacheMs) return c.friendly();
        boolean friendly = !w.getNearbyEntities(bb, ent -> ent instanceof Villager).isEmpty();
        villageCache.put(key, new CacheEntry(friendly, now));
        return friendly;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (args.length == 0) return false;
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "reload" -> {
                loadSettings();
                sender.sendMessage(PREFIX + "config reloaded");
            }
            case "list" -> list(sender, args.length >= 2 ? args[1].toLowerCase(Locale.ROOT) : "");
            case "check" -> check(sender);
            default -> {
                return false;
            }
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        if (args.length == 1) {
            String p = args[0].toLowerCase(Locale.ROOT);
            return SUBCOMMANDS.stream().filter(s -> s.startsWith(p)).toList();
        }
        return List.of();
    }

    private void check(CommandSender sender) {
        if (!(sender instanceof Player p)) {
            sender.sendMessage(PREFIX + "/underhold check must be run by a player");
            return;
        }
        Location l = p.getLocation();
        boolean active = worlds.contains(l.getWorld().getName());
        List<String> r = new ArrayList<>();
        Verdict v = evaluate(l, r);
        sender.sendMessage(PREFIX + "world " + l.getWorld().getName() + (active ? " (filtered)" : " (not filtered)"));
        r.forEach(line -> sender.sendMessage(PREFIX + line));
        sender.sendMessage(PREFIX + "hostile natural spawn here: " + (active ? v : "ALLOW (world not filtered)"));
        sender.sendMessage(PREFIX + "zombie sieges: " + (active && blockSieges ? "blocked" : "vanilla")
                + " (block-village-sieges: " + blockSieges + ")");
    }

    /** Full list goes to a file: RCON responses are truncated at about 4 KB. */
    private void list(CommandSender sender, String filter) {
        Map<String, String> rows = new TreeMap<>();
        for (Structure st : Registry.STRUCTURE) {
            String id = st.getKey().toString().toLowerCase(Locale.ROOT);
            if (id.contains(filter)) rows.put(id, policy.classify(id));
        }
        List<String> lines = new ArrayList<>();
        Map<String, Integer> counts = new TreeMap<>();
        rows.forEach((id, cls) -> {
            lines.add(cls + "\t" + id);
            counts.merge(cls, 1, Integer::sum);
        });
        Path file = getDataFolder().toPath().resolve("structures.txt");
        try {
            Files.write(file, lines, StandardCharsets.UTF_8);
        } catch (IOException ex) {
            sender.sendMessage(PREFIX + "could not write " + file + ": " + ex.getMessage());
        }
        if (rows.size() <= 25) rows.forEach((id, cls) -> sender.sendMessage(PREFIX + cls + "  " + id));
        sender.sendMessage(PREFIX + rows.size() + " structures" + (filter.isEmpty() ? "" : " matching '" + filter + "'")
                + " " + counts + "; full list: plugins/" + getName() + "/structures.txt");
    }
}
