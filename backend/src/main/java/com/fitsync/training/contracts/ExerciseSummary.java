package com.fitsync.training.contracts;

import java.util.UUID;

/**
 * An exercise of the catalogue, as other modules see it (FR-04): only JDK types; the type is the
 * {@code ExerciseType} name ({@code COMPOUND} or {@code ISOLATION}).
 */
public record ExerciseSummary(UUID id, String name, String type) {
}
