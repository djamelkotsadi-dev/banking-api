package com.banking.service;

import com.banking.dto.request.TransactionRequest;
import com.banking.dto.response.TransactionResponse;
import com.banking.model.Compte;
import com.banking.model.Transaction;
import com.banking.model.Utilisateur;
import com.banking.enums.StatutCompte;
import com.banking.enums.TypeCompte;
import com.banking.enums.TypeTransaction;
import com.banking.exception.BusinessException;
import com.banking.repository.TransactionRepository;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Tests unitaires complets pour TransactionService.
 * Couvre : dépôt, retrait, erreurs métier, historique, détail.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("TransactionService — Tests unitaires")
class TransactionServiceTest {

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private CompteService compteService;

    @InjectMocks
    private TransactionService transactionService;

    private Compte compte;
    private UUID compteId;
    private static final BigDecimal SOLDE_INITIAL = new BigDecimal("100000.00");

    @BeforeEach
    void setUp() {
        compteId = UUID.randomUUID();
        Utilisateur user = Utilisateur.builder()
                .id(UUID.randomUUID()).nom("Mbarga").prenom("Jean")
                .email("jean@banque.cm").motDePasse("hash").build();

        compte = Compte.builder()
                .id(compteId).utilisateur(user)
                .numeroCompte("CM1234567890")
                .typeCompte(TypeCompte.COURANT)
                .solde(SOLDE_INITIAL)
                .devise("XAF")
                .statut(StatutCompte.ACTIF)
                .build();
    }

    // ════════════════════════════════════════════════════════════════════════
    // DÉPÔT
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("DÉPÔT — TypeTransaction.DEPOT")
    class DepotTests {

        @Test
        @DisplayName("Dépôt valide : solde augmente du montant déposé")
        void depot_soldeAugmente() {
            BigDecimal montant = new BigDecimal("50000");
            TransactionRequest request = buildRequest(TypeTransaction.DEPOT, montant);

            Transaction saved = buildTransaction(TypeTransaction.DEPOT, montant,
                    SOLDE_INITIAL, SOLDE_INITIAL.add(montant));

            when(compteService.findOrThrow(compteId)).thenReturn(compte);
            when(transactionRepository.save(any())).thenReturn(saved);

            TransactionResponse response = transactionService.effectuerTransaction(request);

            assertThat(response.getSoldeApres())
                    .isEqualByComparingTo(new BigDecimal("150000.00"));
            assertThat(response.getSoldeAvant())
                    .isEqualByComparingTo(SOLDE_INITIAL);
            assertThat(compte.getSolde())
                    .isEqualByComparingTo(new BigDecimal("150000.00"));
        }

        @Test
        @DisplayName("Dépôt valide : la transaction est enregistrée avec les bons champs")
        void depot_transactionEnregistreeCorrectement() {
            BigDecimal montant = new BigDecimal("25000");
            TransactionRequest request = buildRequest(TypeTransaction.DEPOT, montant);
            request.setDescription("Salaire mai");

            Transaction saved = buildTransaction(TypeTransaction.DEPOT, montant,
                    SOLDE_INITIAL, SOLDE_INITIAL.add(montant));

            when(compteService.findOrThrow(compteId)).thenReturn(compte);
            when(transactionRepository.save(any())).thenReturn(saved);

            transactionService.effectuerTransaction(request);

            ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);
            verify(transactionRepository).save(captor.capture());

            Transaction t = captor.getValue();
            assertThat(t.getTypeTransaction()).isEqualTo(TypeTransaction.DEPOT);
            assertThat(t.getMontant()).isEqualByComparingTo(montant);
            assertThat(t.getSoldeAvant()).isEqualByComparingTo(SOLDE_INITIAL);
            assertThat(t.getSoldeApres()).isEqualByComparingTo(SOLDE_INITIAL.add(montant));
        }

        @Test
        @DisplayName("Dépôt de montant minimal (0.01) est accepté")
        void depot_montantMinimal_accepte() {
            BigDecimal montant = new BigDecimal("0.01");
            TransactionRequest request = buildRequest(TypeTransaction.DEPOT, montant);

            Transaction saved = buildTransaction(TypeTransaction.DEPOT, montant,
                    SOLDE_INITIAL, SOLDE_INITIAL.add(montant));

            when(compteService.findOrThrow(compteId)).thenReturn(compte);
            when(transactionRepository.save(any())).thenReturn(saved);

            assertThatNoException().isThrownBy(() ->
                    transactionService.effectuerTransaction(request));
        }

        @Test
        @DisplayName("Dépôt sur un compte INACTIF lève BusinessException")
        void depot_compteInactif_leveException() {
            compte.setStatut(StatutCompte.INACTIF);
            TransactionRequest request = buildRequest(TypeTransaction.DEPOT, new BigDecimal("10000"));

            when(compteService.findOrThrow(compteId)).thenReturn(compte);

            assertThatThrownBy(() -> transactionService.effectuerTransaction(request))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("inactif");

            verify(transactionRepository, never()).save(any());
        }

        @Test
        @DisplayName("Dépôt sur un compte BLOQUÉ lève BusinessException")
        void depot_compteBloque_leveException() {
            compte.setStatut(StatutCompte.BLOQUE);
            TransactionRequest request = buildRequest(TypeTransaction.DEPOT, new BigDecimal("5000"));

            when(compteService.findOrThrow(compteId)).thenReturn(compte);

            assertThatThrownBy(() -> transactionService.effectuerTransaction(request))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("bloque");

            verify(transactionRepository, never()).save(any());
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // RETRAIT
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("RETRAIT — TypeTransaction.RETRAIT")
    class RetraitTests {

        @Test
        @DisplayName("Retrait valide : solde diminue du montant retiré")
        void retrait_soldeDiminue() {
            BigDecimal montant = new BigDecimal("30000");
            TransactionRequest request = buildRequest(TypeTransaction.RETRAIT, montant);

            Transaction saved = buildTransaction(TypeTransaction.RETRAIT, montant,
                    SOLDE_INITIAL, SOLDE_INITIAL.subtract(montant));

            when(compteService.findOrThrow(compteId)).thenReturn(compte);
            when(transactionRepository.save(any())).thenReturn(saved);

            TransactionResponse response = transactionService.effectuerTransaction(request);

            assertThat(response.getSoldeApres())
                    .isEqualByComparingTo(new BigDecimal("70000.00"));
            assertThat(compte.getSolde())
                    .isEqualByComparingTo(new BigDecimal("70000.00"));
        }

        @Test
        @DisplayName("Retrait du solde exact (solde = 0 après) est accepté")
        void retrait_soldeTotalRetire_accepte() {
            BigDecimal montant = SOLDE_INITIAL; // retire tout
            TransactionRequest request = buildRequest(TypeTransaction.RETRAIT, montant);

            Transaction saved = buildTransaction(TypeTransaction.RETRAIT, montant,
                    SOLDE_INITIAL, BigDecimal.ZERO);

            when(compteService.findOrThrow(compteId)).thenReturn(compte);
            when(transactionRepository.save(any())).thenReturn(saved);

            assertThatNoException().isThrownBy(() ->
                    transactionService.effectuerTransaction(request));
            assertThat(compte.getSolde()).isEqualByComparingTo(BigDecimal.ZERO);
        }

        @Test
        @DisplayName("Retrait supérieur au solde lève BusinessException")
        void retrait_soldeInsuffisant_leveException() {
            BigDecimal montant = new BigDecimal("200000"); // > 100000
            TransactionRequest request = buildRequest(TypeTransaction.RETRAIT, montant);

            when(compteService.findOrThrow(compteId)).thenReturn(compte);

            assertThatThrownBy(() -> transactionService.effectuerTransaction(request))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("Solde insuffisant");

            verify(transactionRepository, never()).save(any());
            // Le solde ne doit pas avoir changé
            assertThat(compte.getSolde()).isEqualByComparingTo(SOLDE_INITIAL);
        }

        @Test
        @DisplayName("Retrait d'1 centime au-dessus du solde lève BusinessException")
        void retrait_unCentimeDePassement_leveException() {
            BigDecimal montant = SOLDE_INITIAL.add(new BigDecimal("0.01"));
            TransactionRequest request = buildRequest(TypeTransaction.RETRAIT, montant);

            when(compteService.findOrThrow(compteId)).thenReturn(compte);

            assertThatThrownBy(() -> transactionService.effectuerTransaction(request))
                    .isInstanceOf(BusinessException.class);
        }

        @Test
        @DisplayName("Retrait sur compte bloqué lève BusinessException")
        void retrait_compteBloque_leveException() {
            compte.setStatut(StatutCompte.BLOQUE);
            TransactionRequest request = buildRequest(TypeTransaction.RETRAIT, new BigDecimal("1000"));

            when(compteService.findOrThrow(compteId)).thenReturn(compte);

            assertThatThrownBy(() -> transactionService.effectuerTransaction(request))
                    .isInstanceOf(BusinessException.class);

            verify(transactionRepository, never()).save(any());
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // HISTORIQUE
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("HISTORIQUE — historiqueCompte()")
    class HistoriqueTests {

        @Test
        @DisplayName("Retourne la liste complète des transactions d'un compte")
        void historiqueCompte_retourneListe() {
            Transaction t1 = buildTransaction(TypeTransaction.DEPOT,
                    new BigDecimal("50000"), BigDecimal.ZERO, new BigDecimal("50000"));
            Transaction t2 = buildTransaction(TypeTransaction.RETRAIT,
                    new BigDecimal("10000"), new BigDecimal("50000"), new BigDecimal("40000"));

            when(compteService.findOrThrow(compteId)).thenReturn(compte);
            when(transactionRepository.findByCompteIdOrderByCreatedAtDesc(compteId))
                    .thenReturn(List.of(t2, t1)); // ordre DESC

            List<TransactionResponse> list = transactionService.historiqueCompte(compteId);

            assertThat(list).hasSize(2);
            assertThat(list.get(0).getTypeTransaction()).isEqualTo(TypeTransaction.RETRAIT);
            assertThat(list.get(1).getTypeTransaction()).isEqualTo(TypeTransaction.DEPOT);
        }

        @Test
        @DisplayName("Retourne une liste vide si aucune transaction")
        void historiqueCompte_aucuneTransaction_listeVide() {
            when(compteService.findOrThrow(compteId)).thenReturn(compte);
            when(transactionRepository.findByCompteIdOrderByCreatedAtDesc(compteId))
                    .thenReturn(List.of());

            List<TransactionResponse> list = transactionService.historiqueCompte(compteId);

            assertThat(list).isEmpty();
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // OBTENIR UNE TRANSACTION
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("DÉTAIL — obtenirTransaction()")
    class ObtenirTransactionTests {

        @Test
        @DisplayName("Retourne les détails d'une transaction existante")
        void obtenirTransaction_idValide_retourneDetails() {
            UUID transId = UUID.randomUUID();
            Transaction t = buildTransaction(TypeTransaction.DEPOT,
                    new BigDecimal("50000"), BigDecimal.ZERO, new BigDecimal("50000"));
            t.setId(transId);
            t.setCompte(compte);

            when(transactionRepository.findById(transId)).thenReturn(Optional.of(t));

            TransactionResponse response = transactionService.obtenirTransaction(transId);

            assertThat(response.getId()).isEqualTo(transId);
            assertThat(response.getMontant()).isEqualByComparingTo(new BigDecimal("50000"));
        }

        @Test
        @DisplayName("Lève ResourceNotFoundException si transaction introuvable")
        void obtenirTransaction_idInconnu_leveNotFoundException() {
            when(transactionRepository.findById(any())).thenReturn(Optional.empty());

            assertThatThrownBy(() -> transactionService.obtenirTransaction(UUID.randomUUID()))
                    .isInstanceOf(com.banking.exception.ResourceNotFoundException.class);
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private TransactionRequest buildRequest(TypeTransaction type, BigDecimal montant) {
        TransactionRequest r = new TransactionRequest();
        r.setCompteId(compteId);
        r.setTypeTransaction(type);
        r.setMontant(montant);
        return r;
    }

    private Transaction buildTransaction(TypeTransaction type, BigDecimal montant,
                                          BigDecimal avant, BigDecimal apres) {
        return Transaction.builder()
                .id(UUID.randomUUID())
                .compte(compte)
                .typeTransaction(type)
                .montant(montant)
                .soldeAvant(avant)
                .soldeApres(apres)
                .build();
    }
}