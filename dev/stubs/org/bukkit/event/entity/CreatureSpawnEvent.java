package org.bukkit.event.entity;
import org.bukkit.Location;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
public class CreatureSpawnEvent {
    public enum SpawnReason { NATURAL, SPAWNER, PATROL, RAID, VILLAGE_INVASION }
    public SpawnReason getSpawnReason() { return null; }
    public LivingEntity getEntity() { return null; }
    public EntityType getEntityType() { return null; }
    public Location getLocation() { return null; }
    public void setCancelled(boolean cancel) {}
}
