package com.banking.service;

import com.banking.dto.request.LoginRequest;
import com.banking.dto.request.RegisterRequest;
import com.banking.dto.response.AuthResponse;
import com.banking.dto.response.UtilisateurResponse;
import com.banking.model.Utilisateur;
import com.banking.exception.BusinessException;
import com.banking.repository.UtilisateurRepository;
import com.banking.security.JwtUtil;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthService — Tests unitaires")
class AuthServiceTest {

    @Mock private UtilisateurRepository utilisateurRepository;
    @Mock private UtilisateurService utilisateurService;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtUtil jwtUtil;
    @InjectMocks private AuthService authService;

    private Utilisateur utilisateur;
    private static final String EMAIL = "jean@banque.cm";
    private static final String MDP   = "secret123";
    private static final String HASH  = "$2a$10$hash";
    private static final String TOKEN = "eyJ.test.token";

    @BeforeEach void setUp() {
        utilisateur = Utilisateur.builder().id(UUID.randomUUID())
                .nom("Mbarga").prenom("Jean").email(EMAIL).motDePasse(HASH).build();
    }

    @Nested @DisplayName("register()")
    class RegisterTests {
        @Test @DisplayName("Délègue à UtilisateurService et retourne la réponse")
        void delegue() {
            RegisterRequest req = new RegisterRequest();
            req.setEmail(EMAIL);
            UtilisateurResponse expected = UtilisateurResponse.builder().id(utilisateur.getId()).email(EMAIL).build();
            when(utilisateurService.creerUtilisateur(any())).thenReturn(expected);
            assertThat(authService.register(req).getEmail()).isEqualTo(EMAIL);
            verify(utilisateurService).creerUtilisateur(req);
        }
    }

    @Nested @DisplayName("login()")
    class LoginTests {

        @Test @DisplayName("Connexion réussie retourne token et infos")
        void success() {
            when(utilisateurRepository.findByEmail(EMAIL)).thenReturn(Optional.of(utilisateur));
            when(passwordEncoder.matches(MDP, HASH)).thenReturn(true);
            when(jwtUtil.generateToken(EMAIL)).thenReturn(TOKEN);
            AuthResponse r = authService.login(req(EMAIL, MDP));
            assertThat(r.getToken()).isEqualTo(TOKEN);
            assertThat(r.getType()).isEqualTo("Bearer");
            assertThat(r.getEmail()).isEqualTo(EMAIL);
        }

        @Test @DisplayName("Email inconnu → BusinessException")
        void emailInconnu() {
            when(utilisateurRepository.findByEmail(anyString())).thenReturn(Optional.empty());
            assertThatThrownBy(() -> authService.login(req("x@x.cm", MDP)))
                    .isInstanceOf(BusinessException.class).hasMessageContaining("incorrect");
            verify(jwtUtil, never()).generateToken(any());
        }

        @Test @DisplayName("Mot de passe incorrect → BusinessException")
        void mdpIncorrect() {
            when(utilisateurRepository.findByEmail(EMAIL)).thenReturn(Optional.of(utilisateur));
            when(passwordEncoder.matches("mauvais", HASH)).thenReturn(false);
            assertThatThrownBy(() -> authService.login(req(EMAIL, "mauvais")))
                    .isInstanceOf(BusinessException.class);
            verify(jwtUtil, never()).generateToken(any());
        }

        @Test @DisplayName("generateToken appelé avec le bon email")
        void generateTokenBonEmail() {
            when(utilisateurRepository.findByEmail(EMAIL)).thenReturn(Optional.of(utilisateur));
            when(passwordEncoder.matches(MDP, HASH)).thenReturn(true);
            when(jwtUtil.generateToken(EMAIL)).thenReturn(TOKEN);
            authService.login(req(EMAIL, MDP));
            verify(jwtUtil).generateToken(EMAIL);
        }
    }

    private LoginRequest req(String email, String mdp) {
        LoginRequest r = new LoginRequest(); r.setEmail(email); r.setMotDePasse(mdp); return r;
    }
}