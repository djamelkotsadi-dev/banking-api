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
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * ╔══════════════════════════════════════════════════════════════════════════╗
 * ║   TESTS BASÉS SUR LE CONTROL FLOW GRAPH — effectuerTransaction()        ║
 * ║   TransactionService.java                                                ║
 * ╠══════════════════════════════════════════════════════════════════════════╣
 * ║   Complexité Cyclomatique (McCabe) : CC = E - N + 2P = 13 - 13 + 2 = 4 ║
 * ║   Chemins indépendants couverts   : 4 / 4   (100%)                      ║
 * ║   Branches couvertes              : 6 / 6   (100%)                      ║
 * ╠══════════════════════════════════════════════════════════════════════════╣
 * ║   CFG — Nœuds :                                                          ║
 * ║   N1→N2→N3 ──[≠ACTIF]──▶ N4 (⚡Exception)                              ║
 * ║            └──[ACTIF]──▶ N5→N6 ──[DEPOT]──▶ N7→N11→N12→N13           ║
 * ║                               └──[RETRAIT]─▶ N8 ──[insuf.]──▶ N9 (⚡) ║
 * ║                                               └──[OK]────▶ N10→N11...  ║
 * ╚══════════════════════════════════════════════════════════════════════════╝
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("CFG Tests — effectuerTransaction() [CC=4 → 4 chemins]")
class TransactionServiceCFGTest {

    @Mock private TransactionRepository transactionRepository;
    @Mock private CompteService compteService;
    @InjectMocks private TransactionService transactionService;

    private Compte compteActif;
    private Compte compteBloque;
    private UUID compteId;

    private static final BigDecimal SOLDE_INITIAL = new BigDecimal("100000.00");

    @BeforeEach
    void setUp() {
        compteId = UUID.randomUUID();

        Utilisateur user = Utilisateur.builder()
                .id(UUID.randomUUID()).nom("Mbarga").prenom("Jean")
                .email("jean@banque.cm").motDePasse("hash").build();

        compteActif = Compte.builder()
                .id(compteId).utilisateur(user)
                .numeroCompte("CM1234567890")
                .typeCompte(TypeCompte.COURANT)
                .solde(SOLDE_INITIAL)
                .devise("XAF")
                .statut(StatutCompte.ACTIF)
                .build();

        compteBloque = Compte.builder()
                .id(UUID.randomUUID()).utilisateur(user)
                .numeroCompte("CM9999999999")
                .typeCompte(TypeCompte.COURANT)
                .solde(SOLDE_INITIAL)
                .devise("XAF")
                .statut(StatutCompte.BLOQUE)
                .build();
    }

    // ════════════════════════════════════════════════════════════════════════
    // CHEMIN P1 : N1→N2→N3→N4
    // Condition : compte.getStatut() != ACTIF  ──▶  TRUE
    // Résultat  : BusinessException (compte inactif/bloqué)
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("P1 : N1→N2→N3→N4 — Compte non ACTIF (⚡ Exception)")
    class CheminP1 {

        @Test
        @DisplayName("P1a — Compte BLOQUÉ → BusinessException contient 'bloque'")
        void p1a_compteBloque() {
            when(compteService.findOrThrow(compteBloque.getId()))
                    .thenReturn(compteBloque);

            TransactionRequest req = buildRequest(
                    compteBloque.getId(), TypeTransaction.DEPOT, new BigDecimal("10000"));

            assertThatThrownBy(() -> transactionService.effectuerTransaction(req))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("bloque");

            // Aucune transaction ne doit être sauvegardée
            verify(transactionRepository, never()).save(any());
            // Le solde ne doit pas changer
            assertThat(compteBloque.getSolde()).isEqualByComparingTo(SOLDE_INITIAL);
        }

        @Test
        @DisplayName("P1b — Compte INACTIF → BusinessException contient 'inactif'")
        void p1b_compteInactif() {
            compteActif.setStatut(StatutCompte.INACTIF);
            when(compteService.findOrThrow(compteId)).thenReturn(compteActif);

            assertThatThrownBy(() -> transactionService.effectuerTransaction(
                            buildRequest(compteId, TypeTransaction.RETRAIT, new BigDecimal("5000"))))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("inactif");

            verify(transactionRepository, never()).save(any());
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // CHEMIN P2 : N1→N2→N3→N5→N6→N7→N11→N12→N13
    // Conditions : statut == ACTIF  ──▶  FALSE (chemin normal)
    //              typeTransaction == DEPOT  ──▶  TRUE
    // Résultat  : Solde augmenté, transaction enregistrée, réponse retournée
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("P2 : N1→N2→N3→N5→N6→N7→N11→N12→N13 — Dépôt réussi")
    class CheminP2 {

        @Test
        @DisplayName("P2a — Dépôt standard : solde augmente du montant exact")
        void p2a_depotSoldeAugmente() {
            BigDecimal montant = new BigDecimal("50000");
            when(compteService.findOrThrow(compteId)).thenReturn(compteActif);
            when(transactionRepository.save(any())).thenAnswer(inv -> {
                Transaction t = inv.getArgument(0);
                t = Transaction.builder()
                        .id(UUID.randomUUID()).compte(compteActif)
                        .typeTransaction(TypeTransaction.DEPOT).montant(montant)
                        .soldeAvant(SOLDE_INITIAL).soldeApres(SOLDE_INITIAL.add(montant))
                        .build();
                return t;
            });

            TransactionResponse resp = transactionService.effectuerTransaction(
                    buildRequest(compteId, TypeTransaction.DEPOT, montant));

            // N7 : apres = avant.add(montant)
            assertThat(resp.getSoldeApres()).isEqualByComparingTo("150000.00");
            assertThat(resp.getSoldeAvant()).isEqualByComparingTo("100000.00");
            assertThat(resp.getTypeTransaction()).isEqualTo(TypeTransaction.DEPOT);

            // N11 : compte.setSolde(apres)
            assertThat(compteActif.getSolde()).isEqualByComparingTo("150000.00");

            // N12 : save() appelé une fois
            verify(transactionRepository, times(1)).save(any(Transaction.class));
        }

        @Test
        @DisplayName("P2b — Dépôt de 0.01 XAF (montant minimal valide)")
        void p2b_depotMontantMinimal() {
            BigDecimal montant = new BigDecimal("0.01");
            when(compteService.findOrThrow(compteId)).thenReturn(compteActif);
            when(transactionRepository.save(any())).thenReturn(buildTransaction(
                    TypeTransaction.DEPOT, montant, SOLDE_INITIAL, SOLDE_INITIAL.add(montant)));

            assertThatNoException().isThrownBy(() ->
                    transactionService.effectuerTransaction(
                            buildRequest(compteId, TypeTransaction.DEPOT, montant)));

            assertThat(compteActif.getSolde())
                    .isEqualByComparingTo(SOLDE_INITIAL.add(montant));
        }

        @Test
        @DisplayName("P2c — Les champs de la transaction sauvegardée sont corrects (ArgumentCaptor)")
        void p2c_champsSauvegardesCorrects() {
            BigDecimal montant = new BigDecimal("25000");
            when(compteService.findOrThrow(compteId)).thenReturn(compteActif);
            when(transactionRepository.save(any())).thenReturn(
                    buildTransaction(TypeTransaction.DEPOT, montant, SOLDE_INITIAL, SOLDE_INITIAL.add(montant)));

            TransactionRequest req = buildRequest(compteId, TypeTransaction.DEPOT, montant);
            req.setDescription("Salaire mai 2026");
            transactionService.effectuerTransaction(req);

            // N12 : Vérifier les données passées à save()
            ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);
            verify(transactionRepository).save(captor.capture());
            Transaction saved = captor.getValue();

            assertThat(saved.getTypeTransaction()).isEqualTo(TypeTransaction.DEPOT);
            assertThat(saved.getMontant()).isEqualByComparingTo(montant);
            assertThat(saved.getSoldeAvant()).isEqualByComparingTo(SOLDE_INITIAL);
            assertThat(saved.getSoldeApres()).isEqualByComparingTo(SOLDE_INITIAL.add(montant));
            assertThat(saved.getDescription()).isEqualTo("Salaire mai 2026");
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // CHEMIN P3 : N1→N2→N3→N5→N6→N8→N9
    // Conditions : statut == ACTIF  ──▶  FALSE
    //              typeTransaction == DEPOT  ──▶  FALSE (RETRAIT)
    //              avant.compareTo(montant) < 0  ──▶  TRUE (insuffisant)
    // Résultat  : BusinessException (solde insuffisant)
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("P3 : N1→N2→N3→N5→N6→N8→N9 — Solde insuffisant (⚡ Exception)")
    class CheminP3 {

        @Test
        @DisplayName("P3a — Retrait > solde → BusinessException contient 'Solde insuffisant'")
        void p3a_retraitDepasseSolde() {
            BigDecimal montantExcessif = new BigDecimal("200000"); // > 100000
            when(compteService.findOrThrow(compteId)).thenReturn(compteActif);

            assertThatThrownBy(() -> transactionService.effectuerTransaction(
                            buildRequest(compteId, TypeTransaction.RETRAIT, montantExcessif)))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("Solde insuffisant")
                    .hasMessageContaining("XAF");

            // N9 : save() jamais appelé
            verify(transactionRepository, never()).save(any());

            // Solde inchangé après l'exception
            assertThat(compteActif.getSolde()).isEqualByComparingTo(SOLDE_INITIAL);
        }

        @Test
        @DisplayName("P3b — Retrait de solde + 1 centime → BusinessException")
        void p3b_retraitDepasseUnCentime() {
            BigDecimal montant = SOLDE_INITIAL.add(new BigDecimal("0.01"));
            when(compteService.findOrThrow(compteId)).thenReturn(compteActif);

            assertThatThrownBy(() -> transactionService.effectuerTransaction(
                            buildRequest(compteId, TypeTransaction.RETRAIT, montant)))
                    .isInstanceOf(BusinessException.class);

            verify(transactionRepository, never()).save(any());
        }

        @Test
        @DisplayName("P3c — Retrait depuis compte vide (solde=0) → BusinessException")
        void p3c_retraitCompteVide() {
            compteActif.setSolde(BigDecimal.ZERO);
            when(compteService.findOrThrow(compteId)).thenReturn(compteActif);

            assertThatThrownBy(() -> transactionService.effectuerTransaction(
                            buildRequest(compteId, TypeTransaction.RETRAIT, new BigDecimal("1"))))
                    .isInstanceOf(BusinessException.class);
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // CHEMIN P4 : N1→N2→N3→N5→N6→N8→N10→N11→N12→N13
    // Conditions : statut == ACTIF  ──▶  FALSE
    //              typeTransaction == DEPOT  ──▶  FALSE (RETRAIT)
    //              avant.compareTo(montant) < 0  ──▶  FALSE (suffisant)
    // Résultat  : Solde diminué, transaction enregistrée
    // ════════════════════════════════════════════════════════════════════════
    @Nested
    @DisplayName("P4 : N1→N2→N3→N5→N6→N8→N10→N11→N12→N13 — Retrait réussi")
    class CheminP4 {

        @Test
        @DisplayName("P4a — Retrait standard : solde diminue du montant exact")
        void p4a_retraitSoldeDiminue() {
            BigDecimal montant = new BigDecimal("30000");
            when(compteService.findOrThrow(compteId)).thenReturn(compteActif);
            when(transactionRepository.save(any())).thenReturn(
                    buildTransaction(TypeTransaction.RETRAIT, montant,
                            SOLDE_INITIAL, SOLDE_INITIAL.subtract(montant)));

            TransactionResponse resp = transactionService.effectuerTransaction(
                    buildRequest(compteId, TypeTransaction.RETRAIT, montant));

            // N10 : apres = avant.subtract(montant)
            assertThat(resp.getSoldeApres()).isEqualByComparingTo("70000.00");
            assertThat(resp.getSoldeAvant()).isEqualByComparingTo("100000.00");
            assertThat(resp.getTypeTransaction()).isEqualTo(TypeTransaction.RETRAIT);

            // N11 : compte.setSolde(apres)
            assertThat(compteActif.getSolde()).isEqualByComparingTo("70000.00");

            // N12 : save() appelé
            verify(transactionRepository).save(any());
        }

        @Test
        @DisplayName("P4b — Retrait du solde exact (solde résultant = 0.00)")
        void p4b_retraitSoldeTotalVide() {
            BigDecimal montant = SOLDE_INITIAL; // exactement le solde
            when(compteService.findOrThrow(compteId)).thenReturn(compteActif);
            when(transactionRepository.save(any())).thenReturn(
                    buildTransaction(TypeTransaction.RETRAIT, montant, SOLDE_INITIAL, BigDecimal.ZERO));

            assertThatNoException().isThrownBy(() ->
                    transactionService.effectuerTransaction(
                            buildRequest(compteId, TypeTransaction.RETRAIT, montant)));

            // N10 : 100000 - 100000 = 0
            assertThat(compteActif.getSolde()).isEqualByComparingTo(BigDecimal.ZERO);
        }

        @Test
        @DisplayName("P4c — Devise XAF présente dans le message d'erreur (test frontière)")
        void p4c_deviseXAFDansReponse() {
            BigDecimal montant = new BigDecimal("50000");
            when(compteService.findOrThrow(compteId)).thenReturn(compteActif);
            when(transactionRepository.save(any())).thenReturn(
                    buildTransaction(TypeTransaction.RETRAIT, montant,
                            SOLDE_INITIAL, SOLDE_INITIAL.subtract(montant)));

            TransactionResponse resp = transactionService.effectuerTransaction(
                    buildRequest(compteId, TypeTransaction.RETRAIT, montant));

            assertThat(resp.getDevise()).isEqualTo("XAF");
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private TransactionRequest buildRequest(UUID cid, TypeTransaction type, BigDecimal montant) {
        TransactionRequest r = new TransactionRequest();
        r.setCompteId(cid);
        r.setTypeTransaction(type);
        r.setMontant(montant);
        return r;
    }

    private Transaction buildTransaction(TypeTransaction type, BigDecimal montant,
                                          BigDecimal avant, BigDecimal apres) {
        return Transaction.builder()
                .id(UUID.randomUUID()).compte(compteActif)
                .typeTransaction(type).montant(montant)
                .soldeAvant(avant).soldeApres(apres).build();
    }
}