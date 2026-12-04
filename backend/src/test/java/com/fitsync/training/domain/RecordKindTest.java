package com.fitsync.training.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

/** How each kind of record measures the working sets of one exercise in one workout (FR-08). */
class RecordKindTest {

    private static SetEntry set(int reps, String kg) {
        return SetEntry.working(Reps.of(reps), Weight.of(kg), Rpe.of("8"));
    }

    private static final List<SetEntry> SETS = List.of(set(5, "100"), set(8, "90"), set(15, "60"));

    @Test
    void theMaximumWeightIsTheHeaviestSet() {
        assertThat(RecordKind.MAX_WEIGHT.measure(SETS)).contains(RecordValue.of("100"));
    }

    @Test
    void theEstimatedOneRepMaxIsTheBestEpleyEstimateOfSetsOfAtMostTwelveReps() {
        // 100 × (1 + 5/30) = 116.7; 90 × (1 + 8/30) = 114; the 15-rep set is left out (60 × 1.5 = 90 anyway)
        assertThat(RecordKind.ESTIMATED_1RM.measure(SETS)).contains(RecordValue.of("116.7"));
        assertThat(RecordKind.ESTIMATED_1RM.measure(List.of(set(1, "140")))).contains(RecordValue.of("140"));
        assertThat(RecordKind.ESTIMATED_1RM.measure(List.of(set(20, "50")))).isEmpty();
        assertThat(RecordKind.ESTIMATED_1RM.measure(List.of(set(10, "0")))).isEmpty();        // bodyweight
    }

    @Test
    void theVolumeAddsUpWeightTimesRepsAndPassesAThousandKilograms() {
        assertThat(RecordKind.VOLUME.measure(SETS)).contains(RecordValue.of("2120"));   // 500 + 720 + 900
        assertThat(RecordKind.VOLUME.measure(List.of())).isEmpty();
    }
}
