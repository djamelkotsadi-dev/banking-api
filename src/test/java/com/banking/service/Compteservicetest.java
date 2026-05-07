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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Tests unitaires complets pour CompteService.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("CompteService — Tests unitaires")
class CompteServiceTest {

    @Mock
    private CompteRepository compteRepository;

    @Mock
    private UtilisateurRepository utilisateurRepository;

    @InjectMocks
    private CompteService compteService;

    private Utilisateur utilisateur;
    private Compte compteCourant;
    private Compte compteEpargne;
    private UUID userId;
    private UUID compteId;

    @BeforeEach
    void setUp() {
        userId   = UUID.randomUUID();
        compteId = UUID.randomUUID();

        utilisateur = Utilisateur.builder()
                .id(userId).nom("Mbarga").prenom("Jean")
                .email("jean@banque.cm").motDePasse("hash").build();

        compteCourant = Compte.builder()
                .id(compteId).utilisateur(utilisateur)
                .numeroCompte("CM1234567890")
                .typeCompte(TypeCompte.COURANT)
                .solde(BigDecimal.ZERO)
                .devise("XAF")
                .statut(StatutCompte.ACTIF)
                .build();

        compteEpargne = Compte.builder()
                .id(UUID.randomUUID()).utilisateur(utilisateur)
                .numeroCompte("CM9876543210")
                .typeCompte(TypeCompte.EPARGNE)
                .solde(new BigDecimal("50000.00"))
                .devise("XAF")
                .statut(StatutCompte.ACTIF)
                .build();
    }

    // ════════════════════════════════════════════════════════════════════════
    // CREATE
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("CREATE — creerCompte()")
    class CreateTests {

        @Test
        @DisplayName("Crée un compte COURANT avec succès")
        void creerCompte_courant_success() {
            CreateCompteRequest request = buildRequest(userId, TypeCompte.COURANT, "XAF");
            when(utilisateurRepository.findById(userId)).thenReturn(Optional.of(utilisateur));
            when(compteRepository.existsByNumeroCompte(anyString())).thenReturn(false);
            when(compteRepository.save(any(Compte.class))).thenReturn(compteCourant);

            CompteResponse response = compteService.creerCompte(request);

            assertThat(response).isNotNull();
            assertThat(response.getTypeCompte()).isEqualTo(TypeCompte.COURANT);
            assertThat(response.getDevise()).isEqualTo("XAF");
            assertThat(response.getStatut()).isEqualTo(StatutCompte.ACTIF);
        }

        @Test
        @DisplayName("Crée un compte EPARGNE avec succès")
        void creerCompte_epargne_success() {
            CreateCompteRequest request = buildRequest(userId, TypeCompte.EPARGNE, "XAF");
            when(utilisateurRepository.findById(userId)).thenReturn(Optional.of(utilisateur));
            when(compteRepository.existsByNumeroCompte(anyString())).thenReturn(false);
            when(compteRepository.save(any())).thenReturn(compteEpargne);

            CompteResponse response = compteService.creerCompte(request);

            assertThat(response.getTypeCompte()).isEqualTo(TypeCompte.EPARGNE);
        }

        @Test
        @DisplayName("Le numéro de compte généré est unique — regénère si collision")
        void creerCompte_collisionNumero_regenere() {
            CreateCompteRequest request = buildRequest(userId, TypeCompte.COURANT, "XAF");
            when(utilisateurRepository.findById(userId)).thenReturn(Optional.of(utilisateur));
            // 1ère tentative : collision, 2ème : OK
            when(compteRepository.existsByNumeroCompte(anyString()))
                    .thenReturn(true)
                    .thenReturn(false);
            when(compteRepository.save(any())).thenReturn(compteCourant);

            compteService.creerCompte(request);

            // existsByNumeroCompte appelé au moins 2 fois (collision + succès)
            verify(compteRepository, atLeast(2)).existsByNumeroCompte(anyString());
        }

        @Test
        @DisplayName("Lève ResourceNotFoundException si l'utilisateur n'existe pas")
        void creerCompte_utilisateurInexistant_leveNotFoundException() {
            CreateCompteRequest request = buildRequest(UUID.randomUUID(), TypeCompte.COURANT, "XAF");
            when(utilisateurRepository.findById(any())).thenReturn(Optional.empty());

            assertThatThrownBy(() -> compteService.creerCompte(request))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("Utilisateur");

            verify(compteRepository, never()).save(any());
        }

        @Test
        @DisplayName("La devise par défaut est XAF si non précisée")
        void creerCompte_sansDivise_utiliseXAF() {
            CreateCompteRequest request = buildRequest(userId, TypeCompte.COURANT, null);
            when(utilisateurRepository.findById(userId)).thenReturn(Optional.of(utilisateur));
            when(compteRepository.existsByNumeroCompte(anyString())).thenReturn(false);
            when(compteRepository.save(any())).thenReturn(compteCourant);

            compteService.creerCompte(request);

            ArgumentCaptor<Compte> captor = ArgumentCaptor.forClass(Compte.class);
            verify(compteRepository).save(captor.capture());
            assertThat(captor.getValue().getDevise()).isEqualTo("XAF");
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // READ
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("READ — lister et obtenir")
    class ReadTests {

        @Test
        @DisplayName("listerTousComptes() retourne tous les comptes")
        void listerTousComptes_retourneListe() {
            when(compteRepository.findAll()).thenReturn(List.of(compteCourant, compteEpargne));

            List<CompteResponse> list = compteService.listerTousComptes();

            assertThat(list).hasSize(2);
            assertThat(list).extracting("typeCompte")
                    .containsExactlyInAnyOrder(TypeCompte.COURANT, TypeCompte.EPARGNE);
        }

        @Test
        @DisplayName("listerComptesParUtilisateur() retourne les comptes du bon utilisateur")
        void listerComptesParUtilisateur_utilisateurExistant_retourneSesComptes() {
            when(utilisateurRepository.existsById(userId)).thenReturn(true);
            when(compteRepository.findByUtilisateurId(userId))
                    .thenReturn(List.of(compteCourant, compteEpargne));

            List<CompteResponse> list = compteService.listerComptesParUtilisateur(userId);

            assertThat(list).hasSize(2);
            assertThat(list).allMatch(c -> c.getUtilisateurId().equals(userId));
        }

        @Test
        @DisplayName("listerComptesParUtilisateur() lève exception si utilisateur inexistant")
        void listerComptesParUtilisateur_utilisateurInconnu_leveNotFoundException() {
            when(utilisateurRepository.existsById(any())).thenReturn(false);

            assertThatThrownBy(() -> compteService.listerComptesParUtilisateur(UUID.randomUUID()))
                    .isInstanceOf(ResourceNotFoundException.class);
        }

        @Test
        @DisplayName("obtenirCompte() retourne les détails du compte par ID")
        void obtenirCompte_idValide_retourneDetails() {
            when(compteRepository.findById(compteId)).thenReturn(Optional.of(compteCourant));

            CompteResponse response = compteService.obtenirCompte(compteId);

            assertThat(response.getId()).isEqualTo(compteId);
            assertThat(response.getNumeroCompte()).isEqualTo("CM1234567890");
            assertThat(response.getSolde()).isEqualByComparingTo(BigDecimal.ZERO);
        }

        @Test
        @DisplayName("obtenirCompte() lève ResourceNotFoundException si ID inconnu")
        void obtenirCompte_idInconnu_leveNotFoundException() {
            when(compteRepository.findById(any())).thenReturn(Optional.empty());

            assertThatThrownBy(() -> compteService.obtenirCompte(UUID.randomUUID()))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("Compte");
        }

        @Test
        @DisplayName("findOrThrow() retourne le compte existant")
        void findOrThrow_compteExistant_retourneCompte() {
            when(compteRepository.findById(compteId)).thenReturn(Optional.of(compteCourant));

            Compte result = compteService.findOrThrow(compteId);

            assertThat(result.getId()).isEqualTo(compteId);
        }
    }

    // ── Helper ───────────────────────────────────────────────────────────────

    private CreateCompteRequest buildRequest(UUID uid, TypeCompte type, String devise) {
        CreateCompteRequest r = new CreateCompteRequest();
        r.setUtilisateurId(uid);
        r.setTypeCompte(type);
        r.setDevise(devise);
        return r;
    }
}