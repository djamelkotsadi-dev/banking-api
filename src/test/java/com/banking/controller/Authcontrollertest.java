package com.banking.controller;

import com.banking.dto.request.LoginRequest;
import com.banking.dto.request.RegisterRequest;
import com.banking.dto.response.AuthResponse;
import com.banking.dto.response.UtilisateurResponse;
import com.banking.exception.BusinessException;
import com.banking.security.JwtAuthFilter;
import com.banking.security.JwtUtil;
import com.banking.security.UserDetailsServiceImpl;
import com.banking.service.AuthService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean; // CORRECTION : remplace @MockBean
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AuthController.class)
@ActiveProfiles("test")
@DisplayName("AuthController — Tests MockMvc")
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private JwtUtil jwtUtil;

    @MockitoBean
    private JwtAuthFilter jwtAuthFilter;

    @MockitoBean
    private UserDetailsServiceImpl userDetailsService;

    // ════════════════════════════════════════════════════════════════════════
    // POST /api/auth/register
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("POST /api/auth/register")
    class RegisterTests {

        @Test
        @DisplayName("Retourne 201 avec les données de l'utilisateur créé")
        void register_donnéesValides_retourne201() throws Exception {
            RegisterRequest request = buildRegisterRequest(
                    "Mbarga", "Jean", "jean@banque.cm", "secret123");

            UtilisateurResponse mockResponse = UtilisateurResponse.builder()
                    .id(UUID.randomUUID()).nom("Mbarga").prenom("Jean")
                    .email("jean@banque.cm").build();

            when(authService.register(any())).thenReturn(mockResponse);

            mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andDo(print())
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.email").value("jean@banque.cm"))
                    .andExpect(jsonPath("$.data.nom").value("Mbarga"));
        }

        @Test
        @DisplayName("Retourne 400 si l'email est invalide")
        void register_emailInvalide_retourne400() throws Exception {
            RegisterRequest request = buildRegisterRequest(
                    "Mbarga", "Jean", "pas-un-email", "secret123");

            mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("Retourne 400 si le mot de passe est trop court (< 6 caractères)")
        void register_motDePasseTropCourt_retourne400() throws Exception {
            RegisterRequest request = buildRegisterRequest(
                    "Mbarga", "Jean", "jean@banque.cm", "12");

            mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("Retourne 400 si le nom est absent")
        void register_nomManquant_retourne400() throws Exception {
            RegisterRequest request = buildRegisterRequest(
                    null, "Jean", "jean@banque.cm", "secret123");

            mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("Retourne 400 si le corps de la requête est vide")
        void register_corpsVide_retourne400() throws Exception {
            mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{}"))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("Retourne 400 si l'email est déjà utilisé (BusinessException)")
        void register_emailDeja_retourne400() throws Exception {
            RegisterRequest request = buildRegisterRequest(
                    "Mbarga", "Jean", "jean@banque.cm", "secret123");

            when(authService.register(any()))
                    .thenThrow(new BusinessException("Un utilisateur avec cet email existe déjà."));

            mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.success").value(false));
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // POST /api/auth/login
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("POST /api/auth/login")
    class LoginTests {

        @Test
        @DisplayName("Retourne 200 avec le token JWT pour des credentials valides")
        void login_credentialsValides_retourne200AvecToken() throws Exception {
            LoginRequest request = buildLoginRequest("jean@banque.cm", "secret123");

            AuthResponse mockAuth = AuthResponse.builder()
                    .token("eyJhbGciOiJIUzI1NiJ9.test.token")
                    .type("Bearer")
                    .id(UUID.randomUUID())
                    .email("jean@banque.cm")
                    .nom("Mbarga").prenom("Jean")
                    .build();

            when(authService.login(any())).thenReturn(mockAuth);

            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.token").exists())
                    .andExpect(jsonPath("$.data.type").value("Bearer"))
                    .andExpect(jsonPath("$.data.email").value("jean@banque.cm"));
        }

        @Test
        @DisplayName("Retourne 400 si email ou mot de passe est absent")
        void login_champManquant_retourne400() throws Exception {
            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{}"))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("Retourne 400 si les credentials sont incorrects (BusinessException)")
        void login_credentialsIncorrects_retourne400() throws Exception {
            LoginRequest request = buildLoginRequest("jean@banque.cm", "mauvais");

            when(authService.login(any()))
                    .thenThrow(new BusinessException("Email ou mot de passe incorrect."));

            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.message").value("Email ou mot de passe incorrect."));
        }

        @Test
        @DisplayName("Retourne 400 si l'email n'est pas au bon format")
        void login_emailInvalide_retourne400() throws Exception {
            LoginRequest request = buildLoginRequest("pas-un-email", "secret123");

            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest());
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private RegisterRequest buildRegisterRequest(String nom, String prenom,
                                                  String email, String mdp) {
        RegisterRequest r = new RegisterRequest();
        r.setNom(nom);
        r.setPrenom(prenom);
        r.setEmail(email);
        r.setMotDePasse(mdp);
        return r;
    }

    private LoginRequest buildLoginRequest(String email, String mdp) {
        LoginRequest r = new LoginRequest();
        r.setEmail(email);
        r.setMotDePasse(mdp);
        return r;
    }
}