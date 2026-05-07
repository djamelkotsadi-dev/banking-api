package com.banking.controller;

import com.banking.dto.request.TransactionRequest;
import com.banking.dto.response.TransactionResponse;
import com.banking.enums.TypeTransaction;
import com.banking.exception.BusinessException;
import com.banking.exception.ResourceNotFoundException;
import com.banking.security.JwtAuthFilter;
import com.banking.security.JwtUtil;
import com.banking.security.UserDetailsServiceImpl;
import com.banking.service.TransactionService;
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

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TransactionController.class)
@ActiveProfiles("test")
@DisplayName("TransactionController — Tests MockMvc")
class TransactionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private TransactionService transactionService;

    @MockitoBean
    private JwtUtil jwtUtil;

    @MockitoBean
    private JwtAuthFilter jwtAuthFilter;

    @MockitoBean
    private UserDetailsServiceImpl userDetailsService;

    private UUID compteId;
    private TransactionResponse mockDepot;
    private TransactionResponse mockRetrait;

    @BeforeEach
    void setUp() {
        compteId = UUID.randomUUID();

        mockDepot = TransactionResponse.builder()
                .id(UUID.randomUUID()).compteId(compteId)
                .numeroCompte("CM1234567890")
                .typeTransaction(TypeTransaction.DEPOT)
                .montant(new BigDecimal("50000"))
                .soldeAvant(BigDecimal.ZERO)
                .soldeApres(new BigDecimal("50000"))
                .devise("XAF")
                .description("Dépôt initial")
                .createdAt(LocalDateTime.now())
                .build();

        mockRetrait = TransactionResponse.builder()
                .id(UUID.randomUUID()).compteId(compteId)
                .numeroCompte("CM1234567890")
                .typeTransaction(TypeTransaction.RETRAIT)
                .montant(new BigDecimal("10000"))
                .soldeAvant(new BigDecimal("50000"))
                .soldeApres(new BigDecimal("40000"))
                .devise("XAF")
                .createdAt(LocalDateTime.now())
                .build();
    }

    // ════════════════════════════════════════════════════════════════════════
    // POST /api/transactions
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("POST /api/transactions")
    class EffectuerTests {

        @Test
        @WithMockUser
        @DisplayName("Dépôt valide : retourne 201 avec solde mis à jour")
        void depot_valide_retourne201() throws Exception {
            TransactionRequest request = buildRequest(
                    compteId, TypeTransaction.DEPOT, new BigDecimal("50000"), "Dépôt initial");

            when(transactionService.effectuerTransaction(any())).thenReturn(mockDepot);

            mockMvc.perform(post("/api/transactions")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andDo(print())
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.message").value("Dépôt effectué avec succès."))
                    .andExpect(jsonPath("$.data.typeTransaction").value("DEPOT"))
                    .andExpect(jsonPath("$.data.soldeApres").value(50000));
        }

        @Test
        @WithMockUser
        @DisplayName("Retrait valide : retourne 201 avec message de retrait")
        void retrait_valide_retourne201() throws Exception {
            TransactionRequest request = buildRequest(
                    compteId, TypeTransaction.RETRAIT, new BigDecimal("10000"), null);

            when(transactionService.effectuerTransaction(any())).thenReturn(mockRetrait);

            mockMvc.perform(post("/api/transactions")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.message").value("Retrait effectué avec succès."))
                    .andExpect(jsonPath("$.data.typeTransaction").value("RETRAIT"));
        }

        @Test
        @WithMockUser
        @DisplayName("Retourne 400 si solde insuffisant (BusinessException)")
        void retrait_soldeInsuffisant_retourne400() throws Exception {
            TransactionRequest request = buildRequest(
                    compteId, TypeTransaction.RETRAIT, new BigDecimal("999999"), null);

            when(transactionService.effectuerTransaction(any()))
                    .thenThrow(new BusinessException("Solde insuffisant. Solde actuel : 50000 XAF"));

            mockMvc.perform(post("/api/transactions")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.message").value("Solde insuffisant. Solde actuel : 50000 XAF"));
        }

        @Test
        @WithMockUser
        @DisplayName("Retourne 400 si le montant est absent")
        void transaction_montantManquant_retourne400() throws Exception {
            String body = "{\"compteId\":\"" + compteId + "\",\"typeTransaction\":\"DEPOT\"}";

            mockMvc.perform(post("/api/transactions")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @WithMockUser
        @DisplayName("Retourne 400 si le montant est négatif ou nul")
        void transaction_montantNul_retourne400() throws Exception {
            TransactionRequest request = buildRequest(
                    compteId, TypeTransaction.DEPOT, BigDecimal.ZERO, null);

            mockMvc.perform(post("/api/transactions")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @WithMockUser
        @DisplayName("Retourne 404 si le compte n'existe pas")
        void transaction_compteInconnu_retourne404() throws Exception {
            TransactionRequest request = buildRequest(
                    UUID.randomUUID(), TypeTransaction.DEPOT, new BigDecimal("1000"), null);

            when(transactionService.effectuerTransaction(any()))
                    .thenThrow(new ResourceNotFoundException("Compte introuvable"));

            mockMvc.perform(post("/api/transactions")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isNotFound());
        }

        @Test
        @DisplayName("Retourne 403 sans authentification")
        void transaction_sansAuth_accesDenie() throws Exception {
            mockMvc.perform(post("/api/transactions")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{}"))
                    .andExpect(status().is4xxClientError());
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // GET /api/transactions/compte/{compteId}
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("GET /api/transactions/compte/{compteId}")
    class HistoriqueTests {

        @Test
        @WithMockUser
        @DisplayName("Retourne 200 avec la liste des transactions")
        void historique_compteValide_retourne200() throws Exception {
            when(transactionService.historiqueCompte(compteId))
                    .thenReturn(List.of(mockRetrait, mockDepot));

            mockMvc.perform(get("/api/transactions/compte/" + compteId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data").isArray())
                    .andExpect(jsonPath("$.data.length()").value(2));
        }

        @Test
        @WithMockUser
        @DisplayName("Retourne 200 avec liste vide si aucune transaction")
        void historique_aucuneTransaction_listeVide() throws Exception {
            when(transactionService.historiqueCompte(compteId)).thenReturn(List.of());

            mockMvc.perform(get("/api/transactions/compte/" + compteId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data").isEmpty());
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // GET /api/transactions/{id}
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("GET /api/transactions/{id}")
    class DetailTests {

        @Test
        @WithMockUser
        @DisplayName("Retourne 200 avec le détail de la transaction")
        void obtenir_idValide_retourne200() throws Exception {
            UUID transId = mockDepot.getId();
            when(transactionService.obtenirTransaction(transId)).thenReturn(mockDepot);

            mockMvc.perform(get("/api/transactions/" + transId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.id").value(transId.toString()))
                    .andExpect(jsonPath("$.data.typeTransaction").value("DEPOT"));
        }

        @Test
        @WithMockUser
        @DisplayName("Retourne 404 si la transaction n'existe pas")
        void obtenir_idInconnu_retourne404() throws Exception {
            UUID unknownId = UUID.randomUUID();
            when(transactionService.obtenirTransaction(unknownId))
                    .thenThrow(new ResourceNotFoundException("Transaction introuvable"));

            mockMvc.perform(get("/api/transactions/" + unknownId))
                    .andExpect(status().isNotFound());
        }
    }

    // ── Helper ───────────────────────────────────────────────────────────────

    private TransactionRequest buildRequest(UUID cid, TypeTransaction type,
                                             BigDecimal montant, String desc) {
        TransactionRequest r = new TransactionRequest();
        r.setCompteId(cid);
        r.setTypeTransaction(type);
        r.setMontant(montant);
        r.setDescription(desc);
        return r;
    }
}