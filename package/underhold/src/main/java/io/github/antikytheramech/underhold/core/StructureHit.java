package io.github.antikytheramech.underhold.core;

import java.util.function.BooleanSupplier;

/**
 * A generated structure whose bounding box contains the spawn position.
 *
 * @param id       namespaced structure ID
 * @param inPiece  whether the position lies inside one of the structure's pieces (evaluated lazily)
 * @param friendly whether a living villager is inside the structure (evaluated lazily, villages only)
 */
public record StructureHit(String id, BooleanSupplier inPiece, BooleanSupplier friendly) {}
