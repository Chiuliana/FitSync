package com.fitsync.nutrition.infrastructure;

import java.net.URI;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Settings for the Open Food Facts adapter, read from {@code fitsync.nutrition.open-food-facts.*} (FR-10).
 *
 * @param enabled        {@code false} turns external search off (the tests do this, so they never call the
 *                       internet); the local catalogue keeps working
 * @param baseUrl        the API's address
 * @param userAgent      Open Food Facts asks every client to name itself, so it can contact the owner of a misbehaving
 *                       app; a generic name is used, never personal data
 * @param connectTimeout how long to wait for a connection
 * @param readTimeout    how long to wait for an answer; a client typing a food name should not wait longer
 */
@ConfigurationProperties("fitsync.nutrition.open-food-facts")
record OpenFoodFactsProperties(
        @DefaultValue("true") boolean enabled,
        @DefaultValue("https://search.openfoodfacts.org") URI baseUrl,
        @DefaultValue("FitSync/0.1 (master's project)") String userAgent,
        @DefaultValue("2s") Duration connectTimeout,
        @DefaultValue("3s") Duration readTimeout) {
}
