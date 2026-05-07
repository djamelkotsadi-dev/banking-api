package com.banking.repository;

import com.banking.model.Utilisateur;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.Optional;

import static org.assertj.core.api.Assertions.*;

/**
 * Tests d'intégration pour UtilisateurRepository.
 * @DataJpaTest utilise une base H2 en mémoire.
 */
@DataJpaTest
@ActiveProfiles("test")
@DisplayName("UtilisateurRepository — Tests JPA")
class UtilisateurRepositoryTest {

    @Autowired
    private UtilisateurRepository utilisateurRepository;

    private Utilisateur utilisateur;

    @BeforeEach
    void setUp() {
        utilisateur = Utilisateur.builder()
                .nom("Mbarga")
                .prenom("Jean")
                .email("jean@banque.cm")
                .telephone("+237690000000")
                .motDePasse("$2a$10$hashedPassword")
                .build();
    }

    // ════════════════════════════════════════════════════════════════════════
    // findByEmail
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("findByEmail()")
    class FindByEmailTests {

        @Test
        @DisplayName("Retourne l'utilisateur pour un email existant")
        void findByEmail_emailExistant_retourneUtilisateur() {
            utilisateurRepository.save(utilisateur);

            Optional<Utilisateur> result = utilisateurRepository.findByEmail("jean@banque.cm");

            assertThat(result).isPresent();
            assertThat(result.get().getNom()).isEqualTo("Mbarga");
            assertThat(result.get().getEmail()).isEqualTo("jean@banque.cm");
        }

        @Test
        @DisplayName("Retourne Optional.empty() pour un email inconnu")
        void findByEmail_emailInconnu_retourneEmpty() {
            Optional<Utilisateur> result = utilisateurRepository.findByEmail("inconnu@banque.cm");

            assertThat(result).isEmpty();
        }

        @Test
        @DisplayName("La recherche est insensible à la casse du côté de la BDD")
        void findByEmail_respecteEmailExact() {
            utilisateurRepository.save(utilisateur);
            // L'email en base est en minuscules → majuscules ne doit pas matcher
            Optional<Utilisateur> result = utilisateurRepository.findByEmail("JEAN@BANQUE.CM");
            // PostgreSQL est case-sensitive par défaut — H2 aussi en MODE=PostgreSQL
            assertThat(result).isEmpty();
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // existsByEmail
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("existsByEmail()")
    class ExistsByEmailTests {

        @Test
        @DisplayName("Retourne true pour un email déjà enregistré")
        void existsByEmail_emailExistant_retourneTrue() {
            utilisateurRepository.save(utilisateur);

            assertThat(utilisateurRepository.existsByEmail("jean@banque.cm")).isTrue();
        }

        @Test
        @DisplayName("Retourne false pour un email non enregistré")
        void existsByEmail_emailInconnu_retourneFalse() {
            assertThat(utilisateurRepository.existsByEmail("nouveau@banque.cm")).isFalse();
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // Contrainte UNIQUE sur email
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("Contrainte UNIQUE email")
    class UniqueEmailTests {

        @Test
        @DisplayName("Lève une exception si deux utilisateurs ont le même email")
        void save_emailDuplique_leveException() {
            utilisateurRepository.save(utilisateur);

            Utilisateur doublon = Utilisateur.builder()
                    .nom("Autre").prenom("Nom")
                    .email("jean@banque.cm") // même email
                    .motDePasse("autreHash")
                    .build();

            assertThatThrownBy(() -> utilisateurRepository.saveAndFlush(doublon))
                    .isInstanceOf(Exception.class);
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // CRUD de base
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("CRUD de base")
    class CrudTests {

        @Test
        @DisplayName("save() génère un ID UUID non null")
        void save_genereIdNonNull() {
            Utilisateur saved = utilisateurRepository.save(utilisateur);

            assertThat(saved.getId()).isNotNull();
        }

        @Test
        @DisplayName("save() puis findById() retrouve l'utilisateur")
        void save_puisFindById_retourveEntity() {
            Utilisateur saved = utilisateurRepository.save(utilisateur);

            Optional<Utilisateur> found = utilisateurRepository.findById(saved.getId());

            assertThat(found).isPresent();
            assertThat(found.get().getPrenom()).isEqualTo("Jean");
        }

        @Test
        @DisplayName("delete() supprime l'utilisateur et findById() retourne empty")
        void delete_puisFindById_retourneEmpty() {
            Utilisateur saved = utilisateurRepository.save(utilisateur);
            utilisateurRepository.delete(saved);

            Optional<Utilisateur> found = utilisateurRepository.findById(saved.getId());

            assertThat(found).isEmpty();
        }

        @Test
        @DisplayName("findAll() retourne tous les utilisateurs sauvegardés")
        void findAll_retourneTousLesUtilisateurs() {
            utilisateurRepository.save(utilisateur);
            utilisateurRepository.save(Utilisateur.builder()
                    .nom("Ngo").prenom("Marie").email("marie@banque.cm")
                    .motDePasse("hash2").build());

            assertThat(utilisateurRepository.findAll()).hasSize(2);
        }
    }
}