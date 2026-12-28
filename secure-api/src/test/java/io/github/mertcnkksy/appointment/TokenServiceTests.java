package io.github.mertcnkksy.appointment;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.util.Base64;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TokenServiceTests {

    private final JwtConfig config = new JwtConfig();
    private final SecretKey key = config.jwtSigningKey("sentetik-test-anahtari-1-0123456789");
    private final SecretKey otherKey = config.jwtSigningKey("sentetik-test-anahtari-2-0123456789");
    private final JwtDecoder decoder = config.jwtDecoder(key);

    @Test
    void tokenCarriesUsername() {
        String token = issue(key, Clock.systemUTC());

        assertThat(decoder.decode(token).getSubject()).isEqualTo("ayse");
    }

    @Test
    void changedUsernameIsRejected() {
        String[] parts = issue(key, Clock.systemUTC()).split("\\.");
        String payload = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
        String forged = parts[0] + "." + encode(payload.replace("ayse", "mehmet")) + "." + parts[2];

        assertRejected(forged);
    }

    @Test
    void unsignedTokenIsRejected() {
        String payload = issue(key, Clock.systemUTC()).split("\\.")[1];

        assertRejected(encode("{\"alg\":\"none\",\"typ\":\"JWT\"}") + "." + payload + ".");
    }

    @Test
    void tokenFromAnotherKeyIsRejected() {
        assertRejected(issue(otherKey, Clock.systemUTC()));
    }

    @Test
    void expiredTokenIsRejected() {
        Clock twentyMinutesAgo = Clock.offset(Clock.systemUTC(), Duration.ofMinutes(-20));

        assertRejected(issue(key, twentyMinutesAgo));
    }

    @Test
    void shortSecretIsRejected() {
        assertThatThrownBy(() -> config.jwtSigningKey("kisa"))
                .isInstanceOf(IllegalStateException.class);
    }

    private String issue(SecretKey signingKey, Clock clock) {
        return new TokenService(config.jwtEncoder(signingKey), clock).issue("ayse", List.of("ROLE_USER"));
    }

    private void assertRejected(String token) {
        assertThatThrownBy(() -> decoder.decode(token)).isInstanceOf(JwtException.class);
    }

    private static String encode(String json) {
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }
}
