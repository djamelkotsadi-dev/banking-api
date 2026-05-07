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

import java.time.LocalDateTime;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("UtilisateurService — Tests unitaires")
class UtilisateurServiceTest {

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
                .motDePasse("$2a$10$hash")
                .createdAt(LocalDateTime.now()).updatedAt(LocalDateTime.now()).build();
    }

    // ── CREATE ────────────────────────────────────────────────────────────

    @Nested @DisplayName("CREATE")
    class Create {

        @Test @DisplayName("Crée un utilisateur avec succès")
        void success() {
            when(utilisateurRepository.existsByEmail(anyString())).thenReturn(false);
            when(passwordEncoder.encode(anyString())).thenReturn("$2a$10$hash");
            when(utilisateurRepository.save(any())).thenReturn(utilisateur);

            UtilisateurResponse r = utilisateurService.creerUtilisateur(buildRequest());
            assertThat(r.getEmail()).isEqualTo("jean@banque.cm");
        }

        @Test @DisplayName("Mot de passe hashé avant sauvegarde (ArgumentCaptor)")
        void motDePasseHashe() {
            when(utilisateurRepository.existsByEmail(anyString())).thenReturn(false);
            when(passwordEncoder.encode("secret123")).thenReturn("$2a$10$hash");
            when(utilisateurRepository.save(any())).thenReturn(utilisateur);

            utilisateurService.creerUtilisateur(buildRequest());

            ArgumentCaptor<Utilisateur> cap = ArgumentCaptor.forClass(Utilisateur.class);
            verify(utilisateurRepository).save(cap.capture());
            assertThat(cap.getValue().getMotDePasse()).isEqualTo("$2a$10$hash");
        }

        @Test @DisplayName("Email déjà utilisé → BusinessException")
        void emailDuplique() {
            when(utilisateurRepository.existsByEmail("jean@banque.cm")).thenReturn(true);
            assertThatThrownBy(() -> utilisateurService.creerUtilisateur(buildRequest()))
                    .isInstanceOf(BusinessException.class).hasMessageContaining("existe déjà");
            verify(utilisateurRepository, never()).save(any());
        }

        @Test @DisplayName("save() appelé une seule fois")
        void saveUneSeuleFois() {
            when(utilisateurRepository.existsByEmail(anyString())).thenReturn(false);
            when(passwordEncoder.encode(any())).thenReturn("hash");
            when(utilisateurRepository.save(any())).thenReturn(utilisateur);
            utilisateurService.creerUtilisateur(buildRequest());
            verify(utilisateurRepository, times(1)).save(any());
        }
    }

    // ── READ ──────────────────────────────────────────────────────────────

    @Nested @DisplayName("READ")
    class Read {

        @Test @DisplayName("listerUtilisateurs retourne la liste complète")
        void listeComplete() {
            when(utilisateurRepository.findAll()).thenReturn(List.of(utilisateur));
            assertThat(utilisateurService.listerUtilisateurs()).hasSize(1);
        }

        @Test @DisplayName("listerUtilisateurs retourne liste vide si aucun")
        void listeVide() {
            when(utilisateurRepository.findAll()).thenReturn(List.of());
            assertThat(utilisateurService.listerUtilisateurs()).isEmpty();
        }

        @Test @DisplayName("obtenirUtilisateur par ID valide")
        void parIdValide() {
            when(utilisateurRepository.findById(userId)).thenReturn(Optional.of(utilisateur));
            assertThat(utilisateurService.obtenirUtilisateur(userId).getId()).isEqualTo(userId);
        }

        @Test @DisplayName("ID inconnu → ResourceNotFoundException")
        void idInconnu() {
            when(utilisateurRepository.findById(any())).thenReturn(Optional.empty());
            assertThatThrownBy(() -> utilisateurService.obtenirUtilisateur(UUID.randomUUID()))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    // ── UPDATE ────────────────────────────────────────────────────────────

    @Nested @DisplayName("UPDATE")
    class Update {

        @Test @DisplayName("Modifie le téléphone uniquement")
        void telephoneSeul() {
            UpdateUtilisateurRequest req = new UpdateUtilisateurRequest();
            req.setTelephone("+237699999999");
            when(utilisateurRepository.findById(userId)).thenReturn(Optional.of(utilisateur));
            when(utilisateurRepository.save(any())).thenReturn(utilisateur);
            utilisateurService.modifierUtilisateur(userId, req);
            verify(utilisateurRepository).save(argThat(u -> "+237699999999".equals(u.getTelephone())));
        }

        @Test @DisplayName("Nouvel email déjà utilisé → BusinessException")
        void emailDejaUtilise() {
            UpdateUtilisateurRequest req = new UpdateUtilisateurRequest();
            req.setEmail("autre@banque.cm");
            when(utilisateurRepository.findById(userId)).thenReturn(Optional.of(utilisateur));
            when(utilisateurRepository.existsByEmail("autre@banque.cm")).thenReturn(true);
            assertThatThrownBy(() -> utilisateurService.modifierUtilisateur(userId, req))
                    .isInstanceOf(BusinessException.class);
            verify(utilisateurRepository, never()).save(any());
        }

        @Test @DisplayName("Même email accepté sans erreur")
        void memeEmail() {
            UpdateUtilisateurRequest req = new UpdateUtilisateurRequest();
            req.setEmail("jean@banque.cm");
            when(utilisateurRepository.findById(userId)).thenReturn(Optional.of(utilisateur));
            when(utilisateurRepository.save(any())).thenReturn(utilisateur);
            assertThatNoException().isThrownBy(() -> utilisateurService.modifierUtilisateur(userId, req));
        }

        @Test @DisplayName("ID inconnu → ResourceNotFoundException")
        void idInconnu() {
            when(utilisateurRepository.findById(any())).thenReturn(Optional.empty());
            assertThatThrownBy(() -> utilisateurService.modifierUtilisateur(UUID.randomUUID(), new UpdateUtilisateurRequest()))
                    .isInstanceOf(ResourceNotFoundException.class);
        }
    }

    // ── DELETE ────────────────────────────────────────────────────────────

    @Nested @DisplayName("DELETE")
    class Delete {

        @Test @DisplayName("Supprime avec succès")
        void success() {
            when(utilisateurRepository.findById(userId)).thenReturn(Optional.of(utilisateur));
            utilisateurService.supprimerUtilisateur(userId);
            verify(utilisateurRepository).delete(utilisateur);
        }

        @Test @DisplayName("ID inconnu → ResourceNotFoundException, delete jamais appelé")
        void idInconnu() {
            when(utilisateurRepository.findById(any())).thenReturn(Optional.empty());
            assertThatThrownBy(() -> utilisateurService.supprimerUtilisateur(UUID.randomUUID()))
                    .isInstanceOf(ResourceNotFoundException.class);
            verify(utilisateurRepository, never()).delete(any());
        }
    }

    private RegisterRequest buildRequest() {
        RegisterRequest r = new RegisterRequest();
        r.setNom("Mbarga"); r.setPrenom("Jean");
        r.setEmail("jean@banque.cm"); r.setMotDePasse("secret123");
        return r;
    }
}