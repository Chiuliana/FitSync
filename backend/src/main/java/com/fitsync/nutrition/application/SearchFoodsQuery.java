package com.fitsync.nutrition.application;

/** Query FR-10: find foods by name, e.g. {@code "oat"} or {@code "chicken breast"}. */
public record SearchFoodsQuery(String query) {
}
