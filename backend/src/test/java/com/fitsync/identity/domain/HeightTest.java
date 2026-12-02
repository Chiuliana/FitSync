package com.fitsync.identity.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import com.fitsync.sharedkernel.Result;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class HeightTest {

    @ParameterizedTest
    @ValueSource(ints = {100, 175, 250})
    void acceptsAHumanHeightInCentimetres(int cm) {
        assertThat(Height.parse(cm)).isEqualTo(Result.success(new Height(cm)));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(ints = {0, 99, 251, 1750})
    void refusesAMissingOrImpossibleHeight(Integer cm) {
        assertThat(Height.parse(cm)).isEqualTo(Result.failure(IdentityErrors.HEIGHT_OUT_OF_RANGE));
    }

    @Test
    void cannotBeBuiltOutOfRangeEvenDirectly() {
        assertThatIllegalArgumentException().isThrownBy(() -> new Height(1750));
    }
}
