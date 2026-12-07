package org.bukkit;
import java.util.Collection;
import java.util.function.Predicate;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.util.BoundingBox;
public interface World {
    String getName();
    int getHighestBlockYAt(int x, int z, HeightMap heightMap);
    Block getBlockAt(int x, int y, int z);
    Collection<Entity> getNearbyEntities(BoundingBox boundingBox, Predicate<? super Entity> filter);
}
