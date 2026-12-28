package io.github.mertcnkksy.appointment;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Import(TestDatabaseConfig.class)
class UserServiceTests {

    private static final String PASSWORD = "sentetik-parola-1";

    @Autowired
    private UserService userService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void passwordIsStoredAsHash() {
        UserAccount account = userService.register("hash_testi", PASSWORD);

        assertThat(account.getPasswordHash()).doesNotContain(PASSWORD);
        assertThat(passwordEncoder.matches(PASSWORD, account.getPasswordHash())).isTrue();
    }

    @Test
    void samePasswordGetsDifferentHashes() {
        UserAccount first = userService.register("tuz_testi_1", PASSWORD);
        UserAccount second = userService.register("tuz_testi_2", PASSWORD);

        assertThat(first.getPasswordHash()).isNotEqualTo(second.getPasswordHash());
    }

    @Test
    void usernameMustBeUnique() {
        userService.register("tekil_testi", PASSWORD);

        assertThatThrownBy(() -> userService.register("tekil_testi", PASSWORD))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}