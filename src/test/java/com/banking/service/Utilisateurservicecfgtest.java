package com.banking.service;

import com.banking.dto.request.RegisterRequest;
import com.banking.dto.request.UpdateUtilisateurRequest;
import com.banking.dto.response.UtilisateurResponse;
import com.banking.model.Utilisateur;
import com.banking.exception.BusinessException;
import com.banking.exception.ResourceNotFoundException;
import com.banking.repository.UtilisateurRepository;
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
 * ╔═══════════════════════════════════════════════════════════════════════════╗
 * ║   TESTS BASÉS SUR LE CONTROL FLOW GRAPH — UtilisateurService.java        ║
 * ╠═══════════════════════════════════════════════════════════════════════════╣
 * ║   creerUtilisateur()  : CC = 2  →  2 chemins                             ║
 * ║   CFG : N1→N2 ──[email existe]──▶ N3 (⚡)                               ║
 * ║               └──[libre]──▶ N4→N5→N6→N7 (✓)                             ║
 * ╠═══════════════════════════════════════════════════════════════════════════╣
 * ║   modifierUtilisateur() : CC = 7  →  5 chemins représentatifs            ║
 * ║   CFG : N1→N2→N3 ──[absent]──▶ N4 (⚡)                                  ║
 * ║                    └──[trouvé]──▶ N5 ──[email changé]──▶ N6            ║
 * ║                                        ──[pris]──▶ N7 (⚡)              ║
 * ║                                        ──[libre]──▶ N8..N17 (✓)         ║
 * ╚═══════════════════════════════════════════════════════════════════════════╝
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("CFG Tests — UtilisateurService [CC creer=2, modifier=7]")
class UtilisateurServiceCFGTest {

    @Mock private UtilisateurRepository utilisateurRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @InjectMocks private UtilisateurService utilisateurService;

    private Utilisateur utilisateur;
    private UUID userId;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        utilisateur = Utilisateur.builder()
                .id(userId).nom("Mbarga").prenom("Jean")
                .email("jean@banque.cm").telephone("+237690000000")
                .motDePasse("$2a$10$hash").build();
    }

    // ════════════════════════════════════════════════════════════════════════
    //  creerUtilisateur() — CC = 2
    // ════════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("creerUtilisateur() — CC=2")
    class CreerUtilisateur {

        // ── CHEMIN C-P1 : N1→N2→N3
        // Condition : existsByEmail == TRUE
        @Nested
        @DisplayName("C-P1 : N1→N2→N3 — Email déjà utilisé (⚡)")
        class CP1 {

            @Test
            @DisplayName("C-P1a — Email existant → BusinessException, save() jamais appelé")
            void emailExistant_exception() {
                when(utilisateurRepository.existsByEmail("jean@banque.cm")).thenReturn(true);

                assertThatThrownBy(() -> utilisateurService.creerUtilisateur(buildRegisterRequest()))
                        .isInstanceOf(BusinessException.class)
                        .hasMessageContaining("existe déjà");

                verify(utilisateurRepository, never()).save(any());
                verify(passwordEncoder, never()).encode(any());
            }
        }

        // ── CHEMIN C-P2 : N1→N2→N4→N5→N6→N7
        // Condition : existsByEmail == FALSE
        @Nested
        @DisplayName("C-P2 : N1→N2→N4→N5→N6→N7 — Création réussie (✓)")
        class CP2 {

            @Test
            @DisplayName("C-P2a — Email libre → utilisateur créé et retourné")
            void emailLibre_creeEtRetourne() {
                when(utilisateurRepository.existsByEmail(anyString())).thenReturn(false);
                when(passwordEncoder.encode("secret123")).thenReturn("$2a$10$hash");
                when(utilisateurRepository.save(any())).thenReturn(utilisateur);

                UtilisateurResponse resp = utilisateurService.creerUtilisateur(buildRegisterRequest());

                assertThat(resp.getEmail()).isEqualTo("jean@banque.cm");
                assertThat(resp.getNom()).isEqualTo("Mbarga");
            }

            @Test
            @DisplayName("C-P2b — Mot de passe hashé (jamais stocké en clair)")
            void motDePasseHashe() {
                when(utilisateurRepository.existsByEmail(anyString())).thenReturn(false);
                when(passwordEncoder.encode("secret123")).thenReturn("$2a$10$hash");
                when(utilisateurRepository.save(any())).thenReturn(utilisateur);

                utilisateurService.creerUtilisateur(buildRegisterRequest());

                ArgumentCaptor<Utilisateur> cap = ArgumentCaptor.forClass(Utilisateur.class);
                verify(utilisateurRepository).save(cap.capture());
                assertThat(cap.getValue().getMotDePasse())
                        .isEqualTo("$2a$10$hash")
                        .doesNotContain("secret123");
            }

            @Test
            @DisplayName("C-P2c — N4 : encode() appelé avant N6 : save()")
            void ordreEncodeAvantSave() {
                when(utilisateurRepository.existsByEmail(anyString())).thenReturn(false);
                when(passwordEncoder.encode(any())).thenReturn("hash");
                when(utilisateurRepository.save(any())).thenReturn(utilisateur);

                utilisateurService.creerUtilisateur(buildRegisterRequest());

                InOrder order = inOrder(passwordEncoder, utilisateurRepository);
                order.verify(passwordEncoder).encode(any());
                order.verify(utilisateurRepository).save(any());
            }
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    //  modifierUtilisateur() — CC = 7
    // ════════════════════════════════════════════════════════════════════════

    @Nested
    @DisplayName("modifierUtilisateur() — CC=7")
    class ModifierUtilisateur {

        // ── CHEMIN M-P1 : N1→N2→N3→N4
        // Condition : findById retourne Optional.empty()
        @Nested
        @DisplayName("M-P1 : N1→N2→N3→N4 — ID introuvable (⚡)")
        class MP1 {

            @Test
            @DisplayName("M-P1a — ID inconnu → ResourceNotFoundException")
            void idInconnu_exception() {
                UUID unknownId = UUID.randomUUID();
                when(utilisateurRepository.findById(unknownId)).thenReturn(Optional.empty());

                assertThatThrownBy(() ->
                        utilisateurService.modifierUtilisateur(unknownId, new UpdateUtilisateurRequest()))
                        .isInstanceOf(ResourceNotFoundException.class)
                        .hasMessageContaining("introuvable");

                verify(utilisateurRepository, never()).save(any());
            }
        }

        // ── CHEMIN M-P2 : N1→N2→N3→N5→N6→N7
        // Conditions : findById OK, email changé, email déjà pris
        @Nested
        @DisplayName("M-P2 : N1→N2→N3→N5→N6→N7 — Email déjà pris (⚡)")
        class MP2 {

            @Test
            @DisplayName("M-P2a — Nouvel email pris par un autre → BusinessException")
            void emailDejaUtilise_exception() {
                when(utilisateurRepository.findById(userId)).thenReturn(Optional.of(utilisateur));
                when(utilisateurRepository.existsByEmail("autre@banque.cm")).thenReturn(true);

                UpdateUtilisateurRequest req = new UpdateUtilisateurRequest();
                req.setEmail("autre@banque.cm");

                assertThatThrownBy(() -> utilisateurService.modifierUtilisateur(userId, req))
                        .isInstanceOf(BusinessException.class)
                        .hasMessageContaining("déjà utilisé");

                verify(utilisateurRepository, never()).save(any());
            }
        }

        // ── CHEMIN M-P3 : Mise à jour complète (tous les champs)
        // Conditions : findById OK, email changé et libre, tous champs non-null
        @Nested
        @DisplayName("M-P3 : Mise à jour complète — tous les champs (✓)")
        class MP3 {

            @Test
            @DisplayName("M-P3a — Tous les champs modifiés → save() avec nouvelles valeurs")
            void tousChamps_modifies() {
                when(utilisateurRepository.findById(userId)).thenReturn(Optional.of(utilisateur));
                when(utilisateurRepository.existsByEmail("nouveau@banque.cm")).thenReturn(false);
                when(utilisateurRepository.save(any())).thenReturn(utilisateur);

                UpdateUtilisateurRequest req = new UpdateUtilisateurRequest();
                req.setNom("Biya");
                req.setPrenom("Paul");
                req.setEmail("nouveau@banque.cm");
                req.setTelephone("+237699999999");

                utilisateurService.modifierUtilisateur(userId, req);

                ArgumentCaptor<Utilisateur> cap = ArgumentCaptor.forClass(Utilisateur.class);
                verify(utilisateurRepository).save(cap.capture());

                Utilisateur saved = cap.getValue();
                assertThat(saved.getNom()).isEqualTo("Biya");
                assertThat(saved.getPrenom()).isEqualTo("Paul");
                assertThat(saved.getEmail()).isEqualTo("nouveau@banque.cm");
                assertThat(saved.getTelephone()).isEqualTo("+237699999999");
            }
        }

        // ── CHEMIN M-P4 : Mise à jour partielle (un seul champ)
        // Conditions : findById OK, email non changé, un seul champ fourni
        @Nested
        @DisplayName("M-P4 : Mise à jour partielle — téléphone seul (✓)")
        class MP4 {

            @Test
            @DisplayName("M-P4a — Seul le téléphone fourni → les autres champs inchangés")
            void telephoneSeul_autresInchanges() {
                when(utilisateurRepository.findById(userId)).thenReturn(Optional.of(utilisateur));
                when(utilisateurRepository.save(any())).thenReturn(utilisateur);

                UpdateUtilisateurRequest req = new UpdateUtilisateurRequest();
                req.setTelephone("+237699999999");

                utilisateurService.modifierUtilisateur(userId, req);

                ArgumentCaptor<Utilisateur> cap = ArgumentCaptor.forClass(Utilisateur.class);
                verify(utilisateurRepository).save(cap.capture());

                // Téléphone modifié
                assertThat(cap.getValue().getTelephone()).isEqualTo("+237699999999");
                // Autres champs inchangés (N10, N12, N13 non traversés)
                assertThat(cap.getValue().getNom()).isEqualTo("Mbarga");
                assertThat(cap.getValue().getPrenom()).isEqualTo("Jean");
                assertThat(cap.getValue().getEmail()).isEqualTo("jean@banque.cm");
            }

            @Test
            @DisplayName("M-P4b — Aucun champ fourni (objet vide) → save() avec données originales")
            void aucunChamp_donneesOriginales() {
                when(utilisateurRepository.findById(userId)).thenReturn(Optional.of(utilisateur));
                when(utilisateurRepository.save(any())).thenReturn(utilisateur);

                utilisateurService.modifierUtilisateur(userId, new UpdateUtilisateurRequest());

                verify(utilisateurRepository).save(argThat(u ->
                        "Mbarga".equals(u.getNom()) && "jean@banque.cm".equals(u.getEmail())));
            }
        }

        // ── CHEMIN M-P5 : Email identique à l'actuel
        // Condition : req.email != null && req.email == u.email → vérification doublon sautée
        @Nested
        @DisplayName("M-P5 : Même email fourni → pas de vérification doublon (✓)")
        class MP5 {

            @Test
            @DisplayName("M-P5a — Email fourni == email actuel → existsByEmail jamais appelé")
            void memeEmail_pasDeDupliCheck() {
                when(utilisateurRepository.findById(userId)).thenReturn(Optional.of(utilisateur));
                when(utilisateurRepository.save(any())).thenReturn(utilisateur);

                UpdateUtilisateurRequest req = new UpdateUtilisateurRequest();
                req.setEmail("jean@banque.cm"); // même que l'actuel

                assertThatNoException().isThrownBy(() ->
                        utilisateurService.modifierUtilisateur(userId, req));

                // N6 (existsByEmail) jamais traversé
                verify(utilisateurRepository, never()).existsByEmail(any());
            }
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private RegisterRequest buildRegisterRequest() {
        RegisterRequest r = new RegisterRequest();
        r.setNom("Mbarga"); r.setPrenom("Jean");
        r.setEmail("jean@banque.cm"); r.setMotDePasse("secret123");
        return r;
    }
}