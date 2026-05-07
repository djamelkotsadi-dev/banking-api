package com.banking.service;

import com.banking.dto.request.LoginRequest;
import com.banking.dto.response.AuthResponse;
import com.banking.model.Utilisateur;
import com.banking.exception.BusinessException;
import com.banking.repository.UtilisateurRepository;
import com.banking.security.JwtUtil;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * ╔═════════════════════════════════════════════════════════════════════╗
 * ║   TESTS BASÉS SUR LE CONTROL FLOW GRAPH — login()                  ║
 * ║   AuthService.java                                                  ║
 * ╠═════════════════════════════════════════════════════════════════════╣
 * ║   CC = E - N + 2P = 7 - 8 + 2 = 3  (3 chemins indépendants)       ║
 * ║   Couverture chemins : 3/3 = 100%                                   ║
 * ╠═════════════════════════════════════════════════════════════════════╣
 * ║   CFG :                                                             ║
 * ║   N1→N2→N3 ──[absent]──────────────────▶ N4 (⚡ email inconnu)    ║
 * ║              └──[trouvé]──▶ N5 ──[faux]──▶ N6 (⚡ mdp incorrect)  ║
 * ║                              └──[correct]──▶ N7→N8 (✓ token)      ║
 * ╚═════════════════════════════════════════════════════════════════════╝
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("CFG Tests — login() [CC=3 → 3 chemins]")
class AuthServiceCFGTest {

    @Mock private UtilisateurRepository utilisateurRepository;
    @Mock private UtilisateurService utilisateurService;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtUtil jwtUtil;
    @InjectMocks private AuthService authService;

    private Utilisateur utilisateur;
    private static final String EMAIL = "jean@banque.cm";
    private static final String MDP   = "secret123";
    private static final String HASH  = "$2a$10$hash";
    private static final String TOKEN = "eyJhbGciOiJIUzI1NiJ9.payload.signature";

    @BeforeEach
    void setUp() {
        utilisateur = Utilisateur.builder()
                .id(UUID.randomUUID()).nom("Mbarga").prenom("Jean")
                .email(EMAIL).motDePasse(HASH).build();
    }

    // ════════════════════════════════════════════════════════════════════════
    // CHEMIN P1 : N1→N2→N3→N4
    // Condition : Optional.isPresent()  ──▶  FALSE (email absent)
    // Résultat  : BusinessException levée par orElseThrow
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("P1 : N1→N2→N3→N4 — Email inconnu (⚡ Exception)")
    class CheminP1 {

        @Test
        @DisplayName("P1a — Email non enregistré → BusinessException 'incorrect'")
        void p1a_emailInconnu() {
            when(utilisateurRepository.findByEmail("inconnu@banque.cm"))
                    .thenReturn(Optional.empty());

            assertThatThrownBy(() -> authService.login(req("inconnu@banque.cm", MDP)))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("incorrect");

            // N5 (passwordEncoder.matches) ne doit JAMAIS être appelé
            verify(passwordEncoder, never()).matches(any(), any());
            // N7 (jwtUtil.generateToken) ne doit JAMAIS être appelé
            verify(jwtUtil, never()).generateToken(any());
        }

        @Test
        @DisplayName("P1b — Plusieurs tentatives avec des emails inconnus → toujours exception")
        void p1b_multiplesEmailsInconnus() {
            when(utilisateurRepository.findByEmail(anyString())).thenReturn(Optional.empty());

            String[] emails = { "a@x.cm", "b@x.cm", "c@x.cm" };
            for (String email : emails) {
                assertThatThrownBy(() -> authService.login(req(email, MDP)))
                        .isInstanceOf(BusinessException.class);
            }

            verify(passwordEncoder, never()).matches(any(), any());
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // CHEMIN P2 : N1→N2→N3→N5→N6
    // Conditions : Optional.isPresent()  ──▶  TRUE (email trouvé)
    //              passwordEncoder.matches()  ──▶  FALSE (mot de passe faux)
    // Résultat  : BusinessException (mauvais mot de passe)
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("P2 : N1→N2→N3→N5→N6 — Mot de passe incorrect (⚡ Exception)")
    class CheminP2 {

        @Test
        @DisplayName("P2a — Email correct, mot de passe faux → BusinessException")
        void p2a_mdpIncorrect() {
            when(utilisateurRepository.findByEmail(EMAIL)).thenReturn(Optional.of(utilisateur));
            when(passwordEncoder.matches("mauvais_mdp", HASH)).thenReturn(false);

            assertThatThrownBy(() -> authService.login(req(EMAIL, "mauvais_mdp")))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("incorrect");

            // N5 : matches() appelé exactement une fois
            verify(passwordEncoder, times(1)).matches("mauvais_mdp", HASH);
            // N7 : generateToken ne doit pas être appelé
            verify(jwtUtil, never()).generateToken(any());
        }

        @Test
        @DisplayName("P2b — Email correct, mot de passe vide → BusinessException")
        void p2b_mdpVide() {
            when(utilisateurRepository.findByEmail(EMAIL)).thenReturn(Optional.of(utilisateur));
            when(passwordEncoder.matches("", HASH)).thenReturn(false);

            assertThatThrownBy(() -> authService.login(req(EMAIL, "")))
                    .isInstanceOf(BusinessException.class);

            verify(jwtUtil, never()).generateToken(any());
        }

        @Test
        @DisplayName("P2c — Même message d'erreur que email inconnu (sécurité anti-énumération)")
        void p2c_memeMessageErreur() {
            // P1 : email inconnu
            when(utilisateurRepository.findByEmail("inconnu@x.cm")).thenReturn(Optional.empty());
            String msgEmailInconnu = "";
            try { authService.login(req("inconnu@x.cm", MDP)); }
            catch (BusinessException e) { msgEmailInconnu = e.getMessage(); }

            // P2 : mauvais mot de passe
            when(utilisateurRepository.findByEmail(EMAIL)).thenReturn(Optional.of(utilisateur));
            when(passwordEncoder.matches("mauvais", HASH)).thenReturn(false);
            String msgMdpFaux = "";
            try { authService.login(req(EMAIL, "mauvais")); }
            catch (BusinessException e) { msgMdpFaux = e.getMessage(); }

            // Même message → pas d'information sur l'existence du compte
            assertThat(msgEmailInconnu).isEqualTo(msgMdpFaux);
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // CHEMIN P3 : N1→N2→N3→N5→N7→N8
    // Conditions : Optional.isPresent()  ──▶  TRUE
    //              passwordEncoder.matches()  ──▶  TRUE
    // Résultat  : AuthResponse avec token JWT
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("P3 : N1→N2→N3→N5→N7→N8 — Connexion réussie (✓ Token retourné)")
    class CheminP3 {

        @BeforeEach
        void setUpSuccess() {
            when(utilisateurRepository.findByEmail(EMAIL)).thenReturn(Optional.of(utilisateur));
            when(passwordEncoder.matches(MDP, HASH)).thenReturn(true);
            when(jwtUtil.generateToken(EMAIL)).thenReturn(TOKEN);
        }

        @Test
        @DisplayName("P3a — AuthResponse contient le token JWT")
        void p3a_tokenPresent() {
            AuthResponse resp = authService.login(req(EMAIL, MDP));

            assertThat(resp.getToken()).isEqualTo(TOKEN);
        }

        @Test
        @DisplayName("P3b — Type du token est 'Bearer'")
        void p3b_typeBearer() {
            AuthResponse resp = authService.login(req(EMAIL, MDP));

            assertThat(resp.getType()).isEqualTo("Bearer");
        }

        @Test
        @DisplayName("P3c — AuthResponse contient les bonnes infos utilisateur")
        void p3c_infosUtilisateur() {
            AuthResponse resp = authService.login(req(EMAIL, MDP));

            assertThat(resp.getEmail()).isEqualTo(EMAIL);
            assertThat(resp.getNom()).isEqualTo("Mbarga");
            assertThat(resp.getPrenom()).isEqualTo("Jean");
            assertThat(resp.getId()).isEqualTo(utilisateur.getId());
        }

        @Test
        @DisplayName("P3d — generateToken() appelé avec l'email exact de l'utilisateur")
        void p3d_generateTokenAvecBonEmail() {
            authService.login(req(EMAIL, MDP));

            verify(jwtUtil).generateToken(EMAIL);
        }

        @Test
        @DisplayName("P3e — Séquence d'appels : findByEmail → matches → generateToken")
        void p3e_sequenceAppels() {
            authService.login(req(EMAIL, MDP));

            InOrder inOrder = inOrder(utilisateurRepository, passwordEncoder, jwtUtil);
            inOrder.verify(utilisateurRepository).findByEmail(EMAIL);
            inOrder.verify(passwordEncoder).matches(MDP, HASH);
            inOrder.verify(jwtUtil).generateToken(EMAIL);
        }
    }

    // ── Helper ───────────────────────────────────────────────────────────────

    private LoginRequest req(String email, String mdp) {
        LoginRequest r = new LoginRequest();
        r.setEmail(email);
        r.setMotDePasse(mdp);
        return r;
    }
}