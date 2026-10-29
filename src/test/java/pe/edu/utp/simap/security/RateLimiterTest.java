package pe.edu.utp.simap.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Rate limiting (token bucket)")
class RateLimiterTest {

    private final RateLimiter limiter = new RateLimiter();

    @Test
    @DisplayName("permite N peticiones por minuto y bloquea la siguiente con Retry-After")
    void bloqueaAlSuperarElLimite() {
        for (int i = 0; i < 3; i++) {
            assertThat(limiter.consumir("login", "10.0.0.1", 3).permitido()).isTrue();
        }
        RateLimiter.Resultado r = limiter.consumir("login", "10.0.0.1", 3);
        assertThat(r.permitido()).isFalse();
        assertThat(r.esperarSegundos()).isGreaterThanOrEqualTo(1);
    }

    @Test
    @DisplayName("cada IP y cada categoría tienen su propia cubeta")
    void cubetasIndependientes() {
        for (int i = 0; i < 3; i++) limiter.consumir("login", "10.0.0.1", 3);
        assertThat(limiter.consumir("login", "10.0.0.2", 3).permitido()).isTrue();
        assertThat(limiter.consumir("api", "10.0.0.1", 3).permitido()).isTrue();
    }
}
