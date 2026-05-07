package com.banking.controller;

import com.banking.dto.request.UpdateUtilisateurRequest;
import com.banking.dto.response.UtilisateurResponse;
import com.banking.exception.ResourceNotFoundException;
import com.banking.security.JwtAuthFilter;
import com.banking.security.JwtUtil;
import com.banking.security.UserDetailsServiceImpl;
import com.banking.service.UtilisateurService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean; // CORRECTION : remplace @MockBean
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(UtilisateurController.class)
@ActiveProfiles("test")
@DisplayName("UtilisateurController — Tests MockMvc")
class UtilisateurControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private UtilisateurService utilisateurService;

    @MockitoBean
    private JwtUtil jwtUtil;

    @MockitoBean
    private JwtAuthFilter jwtAuthFilter;

    @MockitoBean
    private UserDetailsServiceImpl userDetailsService;

    private UtilisateurResponse mockResponse;
    private UUID userId;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        mockResponse = UtilisateurResponse.builder()
                .id(userId)
                .nom("Mbarga").prenom("Jean")
                .email("jean@banque.cm")
                .telephone("+237690000000")
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();
    }

    // ════════════════════════════════════════════════════════════════════════
    // GET /api/utilisateurs
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("GET /api/utilisateurs")
    class ListeTests {

        @Test
        @WithMockUser
        @DisplayName("Retourne 200 avec la liste des utilisateurs")
        void listerTous_retourne200() throws Exception {
            when(utilisateurService.listerUtilisateurs())
                    .thenReturn(List.of(mockResponse));

            mockMvc.perform(get("/api/utilisateurs"))
                    .andDo(print())
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data").isArray())
                    .andExpect(jsonPath("$.data[0].email").value("jean@banque.cm"));
        }

        @Test
        @WithMockUser
        @DisplayName("Retourne 200 avec une liste vide si aucun utilisateur")
        void listerTous_listeVide_retourne200() throws Exception {
            when(utilisateurService.listerUtilisateurs()).thenReturn(List.of());

            mockMvc.perform(get("/api/utilisateurs"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data").isArray())
                    .andExpect(jsonPath("$.data").isEmpty());
        }

        @Test
        @DisplayName("Retourne 401/403 sans authentification")
        void listerTous_sansAuth_accesDenie() throws Exception {
            mockMvc.perform(get("/api/utilisateurs"))
                    .andExpect(status().is4xxClientError());
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // GET /api/utilisateurs/{id}
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("GET /api/utilisateurs/{id}")
    class ObtenirTests {

        @Test
        @WithMockUser
        @DisplayName("Retourne 200 avec les données de l'utilisateur trouvé")
        void obtenir_idValide_retourne200() throws Exception {
            when(utilisateurService.obtenirUtilisateur(userId)).thenReturn(mockResponse);

            mockMvc.perform(get("/api/utilisateurs/" + userId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.id").value(userId.toString()))
                    .andExpect(jsonPath("$.data.nom").value("Mbarga"));
        }

        @Test
        @WithMockUser
        @DisplayName("Retourne 404 si l'utilisateur n'existe pas")
        void obtenir_idInconnu_retourne404() throws Exception {
            UUID unknownId = UUID.randomUUID();
            when(utilisateurService.obtenirUtilisateur(unknownId))
                    .thenThrow(new ResourceNotFoundException("Utilisateur introuvable : " + unknownId));

            mockMvc.perform(get("/api/utilisateurs/" + unknownId))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.success").value(false));
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // PUT /api/utilisateurs/{id}
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("PUT /api/utilisateurs/{id}")
    class ModifierTests {

        @Test
        @WithMockUser
        @DisplayName("Retourne 200 avec les données mises à jour")
        void modifier_donnéesValides_retourne200() throws Exception {
            UpdateUtilisateurRequest request = new UpdateUtilisateurRequest();
            request.setTelephone("+237699999999");

            when(utilisateurService.modifierUtilisateur(eq(userId), any()))
                    .thenReturn(mockResponse);

            mockMvc.perform(put("/api/utilisateurs/" + userId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true));
        }

        @Test
        @WithMockUser
        @DisplayName("Retourne 404 si l'utilisateur à modifier n'existe pas")
        void modifier_idInconnu_retourne404() throws Exception {
            UUID unknownId = UUID.randomUUID();
            when(utilisateurService.modifierUtilisateur(eq(unknownId), any()))
                    .thenThrow(new ResourceNotFoundException("Utilisateur introuvable"));

            mockMvc.perform(put("/api/utilisateurs/" + unknownId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{}"))
                    .andExpect(status().isNotFound());
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // DELETE /api/utilisateurs/{id}
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("DELETE /api/utilisateurs/{id}")
    class SupprimerTests {

        @Test
        @WithMockUser
        @DisplayName("Retourne 200 après suppression réussie")
        void supprimer_idValide_retourne200() throws Exception {
            doNothing().when(utilisateurService).supprimerUtilisateur(userId);

            mockMvc.perform(delete("/api/utilisateurs/" + userId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.message").value("Utilisateur supprimé avec succès."));
        }

        @Test
        @WithMockUser
        @DisplayName("Retourne 404 si l'utilisateur à supprimer n'existe pas")
        void supprimer_idInconnu_retourne404() throws Exception {
            UUID unknownId = UUID.randomUUID();
            doThrow(new ResourceNotFoundException("Utilisateur introuvable"))
                    .when(utilisateurService).supprimerUtilisateur(unknownId);

            mockMvc.perform(delete("/api/utilisateurs/" + unknownId))
                    .andExpect(status().isNotFound());
        }

        @Test
        @DisplayName("Retourne 403 sans authentification")
        void supprimer_sansAuth_accesDenie() throws Exception {
            mockMvc.perform(delete("/api/utilisateurs/" + userId))
                    .andExpect(status().is4xxClientError());
        }
    }
}