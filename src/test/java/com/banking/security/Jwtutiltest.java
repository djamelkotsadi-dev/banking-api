package com.banking.security;

import org.junit.jupiter.api.*;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.*;

@DisplayName("JwtUtil — Tests unitaires")
class JwtUtilTest {

    private JwtUtil jwtUtil;
    private static final String SECRET = "TestSecretKeyPourLesTests2024BankApiCamerounLongueClef";
    private static final String EMAIL  = "jean@banque.cm";

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(jwtUtil, "secret", SECRET);
        ReflectionTestUtils.setField(jwtUtil, "expiration", 3_600_000L);
    }

    @Nested @DisplayName("Génération de token")
    class GenerationTests {

        @Test @DisplayName("Token non null et non vide")
        void tokenNonVide() {
            assertThat(jwtUtil.generateToken(EMAIL)).isNotBlank();
        }

        @Test @DisplayName("Format JWT en 3 parties")
        void formatJwtTroisParties() {
            assertThat(jwtUtil.generateToken(EMAIL).split("\\.")).hasSize(3);
        }

        @Test @DisplayName("Deux tokens différents pour le même email")
        void deuxTokensDifferents() throws Exception {
            String t1 = jwtUtil.generateToken(EMAIL);
            Thread.sleep(10);
            assertThat(jwtUtil.generateToken(EMAIL)).isNotEqualTo(t1);
        }
    }

    @Nested @DisplayName("Extraction des claims")
    class ExtractionTests {

        @Test @DisplayName("extractEmail retourne l'email exact")
        void emailExact() {
            assertThat(jwtUtil.extractEmail(jwtUtil.generateToken(EMAIL))).isEqualTo(EMAIL);
        }

        @Test @DisplayName("extractEmail fonctionne avec plusieurs formats")
        void diversFormats() {
            String[] emails = {"admin@banque.cm", "user.tag@example.co.cm"};
            for (String e : emails)
                assertThat(jwtUtil.extractEmail(jwtUtil.generateToken(e))).isEqualTo(e);
        }
    }

    @Nested @DisplayName("Validation de token")
    class ValidationTests {

        @Test @DisplayName("Token valide pour l'utilisateur correspondant")
        void tokenValide() {
            assertThat(jwtUtil.isTokenValid(jwtUtil.generateToken(EMAIL), buildUser(EMAIL))).isTrue();
        }

        @Test @DisplayName("Token invalide pour un autre utilisateur")
        void autreUtilisateur() {
            assertThat(jwtUtil.isTokenValid(jwtUtil.generateToken(EMAIL), buildUser("autre@banque.cm"))).isFalse();
        }

        @Test @DisplayName("Token malformé retourne false")
        void tokenMalforme() {
            assertThat(jwtUtil.isTokenValid("token.invalide.xxx", buildUser(EMAIL))).isFalse();
        }

        @Test @DisplayName("Token vide retourne false")
        void tokenVide() {
            assertThat(jwtUtil.isTokenValid("", buildUser(EMAIL))).isFalse();
        }
    }

    @Nested @DisplayName("Expiration")
    class ExpirationTests {

        @Test @DisplayName("Token expiré est invalide")
        void tokenExpire() throws Exception {
            JwtUtil j = new JwtUtil();
            ReflectionTestUtils.setField(j, "secret", SECRET);
            ReflectionTestUtils.setField(j, "expiration", 1L);
            String token = j.generateToken(EMAIL);
            Thread.sleep(20);
            assertThat(j.isTokenValid(token, buildUser(EMAIL))).isFalse();
        }
    }

    private UserDetails buildUser(String email) {
        return User.withUsername(email).password("hash").roles("USER").build();
    }
}