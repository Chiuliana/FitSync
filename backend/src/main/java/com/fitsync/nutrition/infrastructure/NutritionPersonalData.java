package com.fitsync.nutrition.infrastructure;

import com.fitsync.sharedkernel.PersonalData;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** GDPR (FR-30): a client's meals, water, recipes and calorie target. The food catalogue is not personal. */
@Component
class NutritionPersonalData implements PersonalData {

    private static final String MY_RECIPES = "SELECT id FROM nutrition.recipe WHERE owner_id = ?";

    private final JdbcClient jdbc;

    NutritionPersonalData(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public String module() {
        return "nutrition";
    }

    @Override
    public Map<String, List<Map<String, Object>>> export(UUID userId) {
        var data = new LinkedHashMap<String, List<Map<String, Object>>>();
        data.put("meals", rows("SELECT * FROM nutrition.meal_entry WHERE owner_id = ?", userId));
        data.put("water", rows("SELECT * FROM nutrition.water_entry WHERE owner_id = ?", userId));
        data.put("recipes", rows("SELECT * FROM nutrition.recipe WHERE owner_id = ?", userId));
        data.put("recipeItems", rows("SELECT * FROM nutrition.recipe_item WHERE recipe_id IN (" + MY_RECIPES + ")", userId));
        data.put("dailyTarget", rows("SELECT * FROM nutrition.daily_target WHERE owner_id = ?", userId));
        return data;
    }

    @Override
    public void erase(UUID userId) {
        jdbc.sql("DELETE FROM nutrition.meal_entry WHERE owner_id = ? OR recipe_id IN (" + MY_RECIPES + ")")
                .params(userId, userId).update();
        jdbc.sql("DELETE FROM nutrition.water_entry WHERE owner_id = ?").param(userId).update();
        jdbc.sql("DELETE FROM nutrition.daily_target WHERE owner_id = ?").param(userId).update();
        jdbc.sql("DELETE FROM nutrition.recipe_item WHERE sub_recipe_id IN (" + MY_RECIPES + ")").param(userId).update();
        jdbc.sql("DELETE FROM nutrition.recipe WHERE owner_id = ?").param(userId).update();   // items cascade
    }

    private List<Map<String, Object>> rows(String sql, UUID userId) {
        return jdbc.sql(sql).param(userId).query().listOfRows();
    }
}
