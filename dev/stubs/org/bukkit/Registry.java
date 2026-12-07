package org.bukkit;
import org.bukkit.generator.structure.Structure;
public interface Registry<T extends Keyed> extends Iterable<T> {
    Registry<Structure> STRUCTURE = null;
    T get(NamespacedKey key);
}
