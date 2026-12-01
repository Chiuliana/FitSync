package com.fitsync.sharedkernel;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import org.junit.jupiter.api.Test;

class EntityTest {

    private static final class Session extends Entity<String> {
        private final String notes;

        Session(String id, String notes) {
            super(id);
            this.notes = notes;
        }
    }

    private static final class Meal extends Entity<String> {
        Meal(String id) {
            super(id);
        }
    }

    @Test
    void entitiesWithTheSameIdAreEqualEvenIfOtherFieldsDiffer() {
        var before = new Session("s-1", "felt heavy");
        var after = new Session("s-1", "felt light");

        assertThat(before).isEqualTo(after).hasSameHashCodeAs(after);
    }

    @Test
    void entitiesWithDifferentIdsAreNotEqual() {
        assertThat(new Session("s-1", "")).isNotEqualTo(new Session("s-2", ""));
    }

    @Test
    void entitiesOfDifferentClassesAreNotEqualEvenWithTheSameId() {
        assertThat(new Session("x-1", "")).isNotEqualTo(new Meal("x-1"));
    }

    @Test
    void anEntityIsEqualToItselfAndNeverToNull() {
        var session = new Session("s-1", "");

        assertThat(session.equals(session)).isTrue();
        assertThat(session.equals(null)).isFalse();
    }

    @Test
    void anEntityMustHaveAnId() {
        assertThatNullPointerException().isThrownBy(() -> new Meal(null)).withMessageContaining("id");
    }
}
