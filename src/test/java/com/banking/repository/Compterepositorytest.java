package com.banking.repository;

import com.banking.model.Compte;
import com.banking.model.Utilisateur;
import com.banking.enums.StatutCompte;
import com.banking.enums.TypeCompte;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.*;

/**
 * Tests d'intégration JPA pour CompteRepository.
 */
@DataJpaTest
@ActiveProfiles("test")
@DisplayName("CompteRepository — Tests JPA")
class CompteRepositoryTest {

    @Autowired
    private CompteRepository compteRepository;

    @Autowired
    private UtilisateurRepository utilisateurRepository;

    private Utilisateur utilisateur;

    @BeforeEach
    void setUp() {
        utilisateur = utilisateurRepository.save(Utilisateur.builder()
                .nom("Mbarga").prenom("Jean")
                .email("jean@banque.cm")
                .motDePasse("$2a$10$hashedPassword")
                .build());
    }

    // ════════════════════════════════════════════════════════════════════════
    // findByUtilisateurId
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("findByUtilisateurId()")
    class FindByUtilisateurIdTests {

        @Test
        @DisplayName("Retourne tous les comptes d'un utilisateur")
        void findByUtilisateurId_retourneComptesDeLUtilisateur() {
            compteRepository.save(buildCompte("CM0000000001", TypeCompte.COURANT));
            compteRepository.save(buildCompte("CM0000000002", TypeCompte.EPARGNE));

            List<Compte> comptes = compteRepository.findByUtilisateurId(utilisateur.getId());

            assertThat(comptes).hasSize(2);
            assertThat(comptes).extracting("typeCompte")
                    .containsExactlyInAnyOrder(TypeCompte.COURANT, TypeCompte.EPARGNE);
        }

        @Test
        @DisplayName("Retourne liste vide pour un utilisateur sans comptes")
        void findByUtilisateurId_aucunCompte_retourneVide() {
            List<Compte> comptes = compteRepository.findByUtilisateurId(utilisateur.getId());
            assertThat(comptes).isEmpty();
        }

        @Test
        @DisplayName("Ne retourne pas les comptes des autres utilisateurs")
        void findByUtilisateurId_neRetournePasComptesAutres() {
            Utilisateur autreUser = utilisateurRepository.save(Utilisateur.builder()
                    .nom("Autre").prenom("User").email("autre@banque.cm")
                    .motDePasse("hash2").build());

            // Compte pour l'autre utilisateur
            compteRepository.save(Compte.builder()
                    .utilisateur(autreUser).numeroCompte("CM9999999999")
                    .typeCompte(TypeCompte.COURANT).solde(BigDecimal.ZERO)
                    .devise("XAF").statut(StatutCompte.ACTIF).build());

            // Aucun compte pour notre utilisateur
            List<Compte> comptes = compteRepository.findByUtilisateurId(utilisateur.getId());
            assertThat(comptes).isEmpty();
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // existsByNumeroCompte
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("existsByNumeroCompte()")
    class ExistsByNumeroCompteTests {

        @Test
        @DisplayName("Retourne true pour un numéro existant")
        void existsByNumeroCompte_numeroExistant_retourneTrue() {
            compteRepository.save(buildCompte("CM1234567890", TypeCompte.COURANT));

            assertThat(compteRepository.existsByNumeroCompte("CM1234567890")).isTrue();
        }

        @Test
        @DisplayName("Retourne false pour un numéro inexistant")
        void existsByNumeroCompte_numeroInexistant_retourneFalse() {
            assertThat(compteRepository.existsByNumeroCompte("CM9999999999")).isFalse();
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // Contrainte UNIQUE numeroCompte
    // ════════════════════════════════════════════════════════════════════════
    @Test
    @DisplayName("Lève exception si deux comptes ont le même numéro")
    void save_numeroDuplique_leveException() {
        compteRepository.save(buildCompte("CM1234567890", TypeCompte.COURANT));

        assertThatThrownBy(() -> compteRepository.saveAndFlush(
                buildCompte("CM1234567890", TypeCompte.EPARGNE)))
                .isInstanceOf(Exception.class);
    }

    // ── Helper ───────────────────────────────────────────────────────────────

    private Compte buildCompte(String numero, TypeCompte type) {
        return Compte.builder()
                .utilisateur(utilisateur)
                .numeroCompte(numero)
                .typeCompte(type)
                .solde(BigDecimal.ZERO)
                .devise("XAF")
                .statut(StatutCompte.ACTIF)
                .build();
    }
}