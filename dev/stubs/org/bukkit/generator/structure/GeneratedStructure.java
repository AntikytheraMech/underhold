package org.bukkit.generator.structure;
import java.util.Collection;
import org.bukkit.util.BoundingBox;
public interface GeneratedStructure {
    Structure getStructure();
    BoundingBox getBoundingBox();
    Collection<StructurePiece> getPieces();
}
