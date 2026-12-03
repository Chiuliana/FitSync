package com.fitsync.nutrition.infrastructure;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fitsync.nutrition.domain.Food;
import com.fitsync.nutrition.domain.FoodCatalog;
import com.fitsync.nutrition.domain.FoodId;
import com.fitsync.nutrition.domain.FoodSearch;
import com.fitsync.nutrition.domain.Macros;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * <b>Adapter pattern</b>: makes the Open Food Facts API look like the domain's {@link FoodCatalog} port (FR-10;
 * specification, section 8, pattern 7).
 * <p>
 * The two sides do not fit: the domain asks for {@link Food}s with exact {@link Macros} per 100 g; Open Food Facts'
 * search service ({@code search.openfoodfacts.org}) answers with its own JSON: a list of {@code hits}, where a
 * product has a barcode ({@code code}), a {@code product_name}, {@code brands} (a list, or text in older answers), and
 * a {@code nutriments} map whose values may be numbers with float noise ({@code 8.899999618530273}), text, or missing
 * ({@code "energy-kcal_100g"}, {@code "proteins_100g"}, ...). This class translates one into the other, and nothing
 * outside it knows the Open Food Facts format.
 * <p>
 * The newer search service is used instead of the legacy {@code /cgi/search.pl}, which answered "503 temporarily
 * unavailable" to most requests when this adapter was written (3 December 2026). Switching changed only this class.
 * <p>
 * The translation is defensive, because the database is filled in by volunteers: a product without a name, a barcode
 * or one of the four values, or with impossible values (more than 100 g of macros in 100 g), is left out. When the
 * energy is given only in kilojoules it is converted (1 kcal = 4.184 kJ). Any failure of the call (timeout, error
 * status, unreadable answer) gives an empty list, as the port requires.
 */
class OpenFoodFactsAdapter implements FoodCatalog {

    private static final Logger log = LoggerFactory.getLogger(OpenFoodFactsAdapter.class);

    static final String SEARCH_PATH = "/search";
    private static final String FIELDS = "code,product_name,brands,nutriments";
    private static final BigDecimal KJ_PER_KCAL = new BigDecimal("4.184");
    private static final int MAX_EXTERNAL_ID_LENGTH = 50;

    private final RestClient http;

    /** @param http a client with the API's base URL, the User-Agent and the timeouts already set */
    OpenFoodFactsAdapter(RestClient http) {
        this.http = Objects.requireNonNull(http, "http must not be null");
    }

    @Override
    public List<Food> search(FoodSearch search, int limit) {
        if (limit <= 0) {
            return List.of();
        }
        try {
            SearchResponse response = http.get()
                    .uri(uri -> uri.path(SEARCH_PATH)
                            .queryParam("q", search.text())
                            .queryParam("page_size", limit)
                            .queryParam("fields", FIELDS)
                            .build())
                    .retrieve()
                    .body(SearchResponse.class);
            if (response == null || response.hits() == null) {
                return List.of();
            }
            return response.hits().stream()
                    .map(OpenFoodFactsAdapter::toFood)
                    .flatMap(Optional::stream)
                    .limit(limit)
                    .toList();
        } catch (RestClientException failure) {
            // Not an error for the client: the local results are still shown.
            log.warn("Open Food Facts search for '{}' failed: {}", search.text(), failure.getMessage());
            return List.of();
        }
    }

    /** One product in FitSync's terms, or empty when it cannot be trusted. */
    static Optional<Food> toFood(Product product) {
        if (product == null || isBlank(product.code()) || product.code().strip().length() > MAX_EXTERNAL_ID_LENGTH
                || isBlank(product.productName()) || product.nutriments() == null) {
            return Optional.empty();
        }
        Map<String, Object> values = product.nutriments();
        var kcal = number(values.get("energy-kcal_100g"))
                .or(() -> number(values.get("energy-kj_100g")).map(kj -> kj.divide(KJ_PER_KCAL, 2, RoundingMode.HALF_UP)));
        var protein = number(values.get("proteins_100g"));
        var carbs = number(values.get("carbohydrates_100g"));
        var fat = number(values.get("fat_100g"));
        if (kcal.isEmpty() || protein.isEmpty() || carbs.isEmpty() || fat.isEmpty()) {
            return Optional.empty();
        }
        try {
            var macros = new Macros(twoDecimals(kcal.get()), twoDecimals(protein.get()), twoDecimals(carbs.get()),
                    twoDecimals(fat.get()));
            return Optional.of(Food.external(FoodId.newId(), name(product), macros, product.code().strip()));
        } catch (IllegalArgumentException impossibleValues) {
            return Optional.empty();
        }
    }

    /** "Oat flakes" from brands ["Acme", "Acme Foods"] becomes "Oat flakes (Acme)", cut to the longest allowed name. */
    private static String name(Product product) {
        String name = product.productName().strip();
        String brand = firstBrand(product.brands());
        if (!brand.isEmpty() && !name.toLowerCase(Locale.ROOT).contains(brand.toLowerCase(Locale.ROOT))) {
            name = name + " (" + brand + ")";
        }
        return name.length() <= Food.MAX_NAME_LENGTH ? name : name.substring(0, Food.MAX_NAME_LENGTH).strip();
    }

    /** The first brand, whether {@code brands} is a list (["Arla", "Arla Foods"]) or text ("Arla, Arla Foods"). */
    private static String firstBrand(Object brands) {
        Object first = brands instanceof List<?> list ? (list.isEmpty() ? null : list.getFirst()) : brands;
        if (!(first instanceof String text)) {
            return "";
        }
        return text.split(",")[0].strip();
    }

    /** A value of the {@code nutriments} map: a number, a number written as text, or nothing usable. */
    private static Optional<BigDecimal> number(Object value) {
        if (value instanceof Number number) {
            return Optional.of(new BigDecimal(number.toString()));
        }
        if (value instanceof String text && !text.isBlank()) {
            try {
                return Optional.of(new BigDecimal(text.strip()));
            } catch (NumberFormatException notANumber) {
                return Optional.empty();
            }
        }
        return Optional.empty();
    }

    private static BigDecimal twoDecimals(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    private static boolean isBlank(String text) {
        return text == null || text.isBlank();
    }

    /** The part of the search answer FitSync reads. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record SearchResponse(List<Product> hits) {
    }

    /** One product of the answer; {@code brands} is a list or text, {@code nutriments} values numbers or text. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record Product(String code, @JsonProperty("product_name") String productName, Object brands,
                   Map<String, Object> nutriments) {
    }
}
