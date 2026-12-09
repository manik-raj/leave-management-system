package com.lms.employee;

import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class CredentialGeneratorTest {

    private final CredentialGenerator generator = new CredentialGenerator();

    @Test
    void usernameIsFirstInitialPlusLastName() {
        assertThat(generator.username("Neha Gupta", u -> false)).isEqualTo("ngupta");
        assertThat(generator.username("  Ravi  Kumar Sharma ", u -> false)).isEqualTo("rsharma");
        assertThat(generator.username("Madonna", u -> false)).isEqualTo("madonna");
    }

    @Test
    void usernameGetsNumericSuffixWhenTaken() {
        Set<String> taken = Set.of("ngupta", "ngupta2");
        assertThat(generator.username("Neha Gupta", taken::contains)).isEqualTo("ngupta3");
    }

    @Test
    void accentsAreRemoved() {
        assertThat(generator.username("José Álvarez", u -> false)).isEqualTo("jalvarez");
    }

    @RepeatedTest(20)
    void temporaryPasswordIsStrong() {
        String pw = generator.temporaryPassword();
        assertThat(pw).hasSize(12)
                .matches(".*[A-Z].*")
                .matches(".*[a-z].*")
                .matches(".*\\d.*")
                .matches(".*[^A-Za-z0-9].*");
    }
}
