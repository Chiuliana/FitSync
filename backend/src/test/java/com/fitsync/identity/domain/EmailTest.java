package com.fitsync.identity.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import com.fitsync.sharedkernel.Result;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class EmailTest {

    @Test
    void isStoredTrimmedAndInLowercaseSoTheSameAddressIsOneAccount() {
        assertThat(Email.parse("  Ana.Pop@Example.COM ")).isEqualTo(Result.success(new Email("ana.pop@example.com")));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"ana", "ana@", "@example.com", "ana@example", "ana pop@example.com", "ana@@example.com"})
    void rejectsMalformedAddresses(String raw) {
        assertThat(Email.parse(raw)).isEqualTo(Result.failure(IdentityErrors.EMAIL_INVALID));
    }

    @Test
    void rejectsAddressesLongerThan254Characters() {
        String tooLong = "a".repeat(250) + "@x.ro";

        assertThat(Email.parse(tooLong)).isEqualTo(Result.failure(IdentityErrors.EMAIL_INVALID));
    }

    @Test
    void theConstructorIsForTrustedDataAndThrowsOnInvalidValues() {
        assertThatIllegalArgumentException().isThrownBy(() -> new Email("not-an-email"));
    }
}
