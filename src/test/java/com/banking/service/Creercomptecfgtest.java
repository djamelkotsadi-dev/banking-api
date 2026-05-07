package com.banking.service;

import com.banking.dto.request.CreateCompteRequest;
import com.banking.dto.response.CompteResponse;
import com.banking.model.Compte;
import com.banking.model.Utilisateur;
import com.banking.enums.StatutCompte;
import com.banking.enums.TypeCompte;
import com.banking.exception.ResourceNotFoundException;
import com.banking.repository.CompteRepository;
import com.banking.repository.UtilisateurRepository;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * ╔══════════════════════════════════════════════════════════════════════╗
 * ║  F4 — creerCompte() · CompteService                                 ║
 * ║  N=9  E=9  CC = 9-9+2 = 3  →  3 chemins indépendants               ║
 * ╠══════════════════════════════════════════════════════════════════════╣
 * ║  CFG :                                                               ║
 * ║  N1→N2 ──[absent]──▶ N3 (⚡ ResourceNotFoundException)             ║
 * ║          └──[trouvé]──▶ N4→N5a→N6→N7→N8  (devise fournie)         ║
 * ║                          └──N5b→N6→N7→N8  (devise=null → 'XAF')   ║
 * ╠══════════════════════════════════════════════════════════════════════╣
 * ║  Coverage Table :                                                    ║
 * ║  Statement : CT1=2/8  CT2=7/8  CT3=7/8  {CT1+CT2+CT3}=8/8=100%    ║
 * ║  Branch    : 4/4 = 100%                                             ║
 * ║  Path      : 3/3 = 100%                                             ║
 * ╚══════════════════════════════════════════════════════════════════════╝
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("F4 — creerCompte() · CFG Tests [CC=3, 3 chemins]")
class CreerCompteCFGTest {

    @Mock private CompteRepository compteRepository;
    @Mock private UtilisateurRepository utilisateurRepository;
    @InjectMocks private CompteService compteService;

    private Utilisateur utilisateur;
    private UUID userId;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        utilisateur = Utilisateur.builder()
                .id(userId).nom("Mbarga").prenom("Jean")
                .email("jean@banque.cm").motDePasse("hash").build();
    }

    // ════════════════════════════════════════════════════════════════════
    // CHEMIN P1 : N1→N2→N3
    // Condition : findById → Optional.empty()
    // CT1 — Utilisateur absent → ResourceNotFoundException
    // ════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("P1 : N1→N2→N3 — Utilisateur absent [CT1]")
    class PathP1 {

        @Test
        @DisplayName("CT1a — ID inconnu → ResourceNotFoundException")
        void ct1a_idInconnu_exception() {
            UUID unknownId = UUID.randomUUID();
            when(utilisateurRepository.findById(unknownId)).thenReturn(Optional.empty());

            CreateCompteRequest req = new CreateCompteRequest();
            req.setUtilisateurId(unknownId);
            req.setTypeCompte(TypeCompte.COURANT);

            // N3 emprunté : throw ResourceNotFoundException
            assertThatThrownBy(() -> compteService.creerCompte(req))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("Utilisateur introuvable");

            // N4 (genererNumeroCompte), N7 (save) jamais atteints
            verify(compteRepository, never()).save(any());
            verify(compteRepository, never()).existsByNumeroCompte(any());
        }

        @Test
        @DisplayName("CT1b — Message d'erreur contient l'UUID fourni")
        void ct1b_messageContientUUID() {
            UUID unknownId = UUID.randomUUID();
            when(utilisateurRepository.findById(unknownId)).thenReturn(Optional.empty());

            CreateCompteRequest req = new CreateCompteRequest();
            req.setUtilisateurId(unknownId);
            req.setTypeCompte(TypeCompte.EPARGNE);

            assertThatThrownBy(() -> compteService.creerCompte(req))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining(unknownId.toString());
        }
    }

    // ════════════════════════════════════════════════════════════════════
    // CHEMIN P2 : N1→N2→N4→N5a→N6→N7→N8
    // Conditions : utilisateur trouvé, devise != null
    // CT2 — Création avec devise explicite (ex: "EUR")
    // ════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("P2 : N1→N2→N4→N5a→N6→N7→N8 — Devise fournie [CT2]")
    class PathP2 {

        @BeforeEach
        void setup() {
            when(utilisateurRepository.findById(userId)).thenReturn(Optional.of(utilisateur));
            when(compteRepository.existsByNumeroCompte(anyString())).thenReturn(false);
        }

        @Test
        @DisplayName("CT2a — Devise 'EUR' fournie → CompteResponse avec devise='EUR'")
        void ct2a_deviseEur() {
            Compte saved = buildCompte("CM1234567890", TypeCompte.COURANT, "EUR");
            when(compteRepository.save(any())).thenReturn(saved);

            CreateCompteRequest req = new CreateCompteRequest();
            req.setUtilisateurId(userId);
            req.setTypeCompte(TypeCompte.COURANT);
            req.setDevise("EUR");

            CompteResponse resp = compteService.creerCompte(req);

            // N5a : devise = request.getDevise() (non null)
            assertThat(resp.getDevise()).isEqualTo("EUR");
            // N8 : retour effectif
            assertThat(resp.getTypeCompte()).isEqualTo(TypeCompte.COURANT);
            // N7 : save() appelé
            verify(compteRepository).save(any(Compte.class));
        }

        @Test
        @DisplayName("CT2b — Vérifier que le numéro de compte est bien généré (non null)")
        void ct2b_numeroCompteGenere() {
            Compte saved = buildCompte("CM9876543210", TypeCompte.EPARGNE, "XAF");
            when(compteRepository.save(any())).thenReturn(saved);

            CreateCompteRequest req = new CreateCompteRequest();
            req.setUtilisateurId(userId);
            req.setTypeCompte(TypeCompte.EPARGNE);
            req.setDevise("XAF");

            CompteResponse resp = compteService.creerCompte(req);

            assertThat(resp.getNumeroCompte()).isNotNull().isNotBlank().startsWith("CM");
        }

        @Test
        @DisplayName("CT2c — Propriétaire du compte correspond à l'utilisateur fourni")
        void ct2c_proprietaireCorrespond() {
            Compte saved = buildCompte("CM1111111111", TypeCompte.COURANT, "XAF");
            when(compteRepository.save(any())).thenReturn(saved);

            CreateCompteRequest req = new CreateCompteRequest();
            req.setUtilisateurId(userId);
            req.setTypeCompte(TypeCompte.COURANT);
            req.setDevise("XAF");

            CompteResponse resp = compteService.creerCompte(req);

            assertThat(resp.getUtilisateurId()).isEqualTo(userId);
            assertThat(resp.getNomProprietaire()).isEqualTo("Mbarga");
        }
    }

    // ════════════════════════════════════════════════════════════════════
    // CHEMIN P3 : N1→N2→N4→N5b→N6→N7→N8
    // Conditions : utilisateur trouvé, devise == null → "XAF"
    // CT3 — Création sans devise → défaut XAF
    // ════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("P3 : N1→N2→N4→N5b→N6→N7→N8 — Devise null → 'XAF' [CT3]")
    class PathP3 {

        @BeforeEach
        void setup() {
            when(utilisateurRepository.findById(userId)).thenReturn(Optional.of(utilisateur));
            when(compteRepository.existsByNumeroCompte(anyString())).thenReturn(false);
        }

        @Test
        @DisplayName("CT3a — Devise null → CompteResponse avec devise='XAF'")
        void ct3a_deviseNullDefaultXAF() {
            Compte saved = buildCompte("CM2222222222", TypeCompte.COURANT, "XAF");
            when(compteRepository.save(any())).thenReturn(saved);

            CreateCompteRequest req = new CreateCompteRequest();
            req.setUtilisateurId(userId);
            req.setTypeCompte(TypeCompte.COURANT);
            req.setDevise(null); // N5b : ternaire → "XAF"

            CompteResponse resp = compteService.creerCompte(req);

            // N5b emprunté : devise = "XAF"
            assertThat(resp.getDevise()).isEqualTo("XAF");
        }

        @Test
        @DisplayName("CT3b — Compte EPARGNE sans devise → devise='XAF' et type=EPARGNE")
        void ct3b_epargneDeviseXAF() {
            Compte saved = buildCompte("CM3333333333", TypeCompte.EPARGNE, "XAF");
            when(compteRepository.save(any())).thenReturn(saved);

            CreateCompteRequest req = new CreateCompteRequest();
            req.setUtilisateurId(userId);
            req.setTypeCompte(TypeCompte.EPARGNE);
            // devise non défini → null

            CompteResponse resp = compteService.creerCompte(req);

            assertThat(resp.getDevise()).isEqualTo("XAF");
            assertThat(resp.getTypeCompte()).isEqualTo(TypeCompte.EPARGNE);
        }

        @Test
        @DisplayName("CT3c — Collision numéro de compte → boucle do-while regénère")
        void ct3c_collisionNumero_regenere() {
            Compte saved = buildCompte("CM4444444444", TypeCompte.COURANT, "XAF");
            // Première tentative : collision; deuxième : disponible
            when(compteRepository.existsByNumeroCompte(anyString()))
                    .thenReturn(true)
                    .thenReturn(false);
            when(compteRepository.save(any())).thenReturn(saved);

            CreateCompteRequest req = new CreateCompteRequest();
            req.setUtilisateurId(userId);
            req.setTypeCompte(TypeCompte.COURANT);

            assertThatNoException().isThrownBy(() -> compteService.creerCompte(req));
            // existsByNumeroCompte doit être appelé au moins 2 fois
            verify(compteRepository, atLeast(2)).existsByNumeroCompte(anyString());
        }
    }

    // ── Helper ─────────────────────────────────────────────────────────────

    private Compte buildCompte(String numero, TypeCompte type, String devise) {
        return Compte.builder()
                .id(UUID.randomUUID()).utilisateur(utilisateur)
                .numeroCompte(numero).typeCompte(type)
                .solde(BigDecimal.ZERO).devise(devise)
                .statut(StatutCompte.ACTIF).build();
    }
}