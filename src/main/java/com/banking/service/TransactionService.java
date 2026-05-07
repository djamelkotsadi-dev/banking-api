package com.banking.service;


import com.banking.dto.request.TransactionRequest;
import com.banking.dto.request.TransferRequest;
import com.banking.dto.response.TransactionResponse;
import com.banking.model.Compte;
import com.banking.model.Transaction;
import com.banking.enums.StatutCompte;
import com.banking.enums.TypeTransaction;
import com.banking.exception.BusinessException;
import com.banking.exception.ResourceNotFoundException;
import com.banking.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TransactionService {

    // ─── Règles métier ───────────────────────────────────────────────────
    /** Dépôt minimum : 1 000 FCFA */
    private static final BigDecimal DEPOT_MIN = new BigDecimal("1000");

    /** Retrait minimum : 1 000 000 FCFA */
    private static final BigDecimal RETRAIT_MIN = new BigDecimal("1000000");

    /** Taux de frais inter-bancaires : 1 % */
    private static final BigDecimal TAUX_FRAIS = new BigDecimal("0.01");

    /** Frais minimum inter-bancaires : 500 FCFA */
    private static final BigDecimal FRAIS_MIN = new BigDecimal("500");
    // ─────────────────────────────────────────────────────────────────────

    private final TransactionRepository transactionRepository;
    private final CompteService compteService;

    // ═══════════════════════════════════════════════════════════════════════
    //  DÉPÔT / RETRAIT SIMPLE
    // ═══════════════════════════════════════════════════════════════════════
    @Transactional
    public TransactionResponse effectuerTransaction(TransactionRequest request) {

        Compte compte = compteService.findOrThrow(request.getCompteId());

        // 1. Statut du compte
        if (compte.getStatut() != StatutCompte.ACTIF) {
            throw new BusinessException(
                    "Ce compte est " + compte.getStatut().name().toLowerCase()
                    + ". Opération impossible.");
        }

        BigDecimal montant = request.getMontant();

        // 2. Règles métier montant minimum
        if (request.getTypeTransaction() == TypeTransaction.DEPOT) {
            if (montant.compareTo(DEPOT_MIN) < 0) {
                throw new BusinessException(
                        "Le montant minimum pour un dépôt est de "
                        + DEPOT_MIN + " FCFA.");
            }
        } else if (request.getTypeTransaction() == TypeTransaction.RETRAIT) {
            if (montant.compareTo(RETRAIT_MIN) < 0) {
                throw new BusinessException(
                        "Le montant minimum pour un retrait est de "
                        + RETRAIT_MIN + " FCFA.");
            }
            if (compte.getSolde().compareTo(montant) < 0) {
                throw new BusinessException(
                        "Solde insuffisant. Solde actuel : "
                        + compte.getSolde() + " " + compte.getDevise());
            }
        } else {
            throw new BusinessException(
                    "Utilisez l'endpoint /transferts pour effectuer un transfert.");
        }

        BigDecimal soldeAvant = compte.getSolde();
        BigDecimal soldeApres = request.getTypeTransaction() == TypeTransaction.DEPOT
                ? soldeAvant.add(montant)
                : soldeAvant.subtract(montant);

        compte.setSolde(soldeApres);

        Transaction transaction = Transaction.builder()
                .compte(compte)
                .typeTransaction(request.getTypeTransaction())
                .montant(montant)
                .frais(BigDecimal.ZERO)
                .soldeAvant(soldeAvant)
                .soldeApres(soldeApres)
                .description(request.getDescription())
                .build();

        return toResponse(transactionRepository.save(transaction), compte);
    }

    // ═══════════════════════════════════════════════════════════════════════
    //  TRANSFERT ENTRE COMPTES
    // ═══════════════════════════════════════════════════════════════════════
    @Transactional
    public List<TransactionResponse> effectuerTransfert(TransferRequest request) {

        if (request.getCompteSourceId().equals(request.getCompteDestinataireId())) {
            throw new BusinessException("Impossible de transférer vers le même compte.");
        }

        Compte source = compteService.findOrThrow(request.getCompteSourceId());
        Compte dest   = compteService.findOrThrow(request.getCompteDestinataireId());

        // 1. Les deux comptes doivent être actifs
        if (source.getStatut() != StatutCompte.ACTIF) {
            throw new BusinessException("Le compte source est " + source.getStatut().name().toLowerCase() + ".");
        }
        if (dest.getStatut() != StatutCompte.ACTIF) {
            throw new BusinessException("Le compte destinataire est " + dest.getStatut().name().toLowerCase() + ".");
        }

        BigDecimal montant = request.getMontant();

        // 2. Calcul des frais inter-bancaires
        BigDecimal frais = BigDecimal.ZERO;
        if (source.getBanque() != dest.getBanque()) {
            frais = montant.multiply(TAUX_FRAIS).setScale(0, RoundingMode.CEILING);
            if (frais.compareTo(FRAIS_MIN) < 0) {
                frais = FRAIS_MIN;
            }
        }

        BigDecimal totalDebit = montant.add(frais); // ce que paie l'émetteur

        // 3. Vérification du solde source (montant + frais)
        if (source.getSolde().compareTo(totalDebit) < 0) {
            throw new BusinessException(
                    "Solde insuffisant. Solde actuel : " + source.getSolde()
                    + " " + source.getDevise()
                    + ". Montant total requis (montant + frais) : " + totalDebit + " FCFA.");
        }

        // 4. Débiter la source
        BigDecimal soldeAvantSource = source.getSolde();
        BigDecimal soldeApresSource = soldeAvantSource.subtract(totalDebit);
        source.setSolde(soldeApresSource);

        // 5. Créditer le destinataire
        BigDecimal soldeAvantDest = dest.getSolde();
        BigDecimal soldeApresDest = soldeAvantDest.add(montant);
        dest.setSolde(soldeApresDest);

        String desc = request.getDescription() != null ? request.getDescription() : "";

        // 6. Enregistrer les deux lignes de transaction
        Transaction txEmis = Transaction.builder()
                .compte(source)
                .typeTransaction(TypeTransaction.TRANSFERT_EMIS)
                .montant(montant)
                .frais(frais)
                .soldeAvant(soldeAvantSource)
                .soldeApres(soldeApresSource)
                .compteContrepartieId(dest.getId())
                .description("Transfert vers " + dest.getNumeroCompte()
                        + (dest.getBanque() != source.getBanque()
                                ? " (" + dest.getBanque().name() + ") — frais : " + frais + " FCFA"
                                : "")
                        + (desc.isEmpty() ? "" : " | " + desc))
                .build();

        Transaction txRecu = Transaction.builder()
                .compte(dest)
                .typeTransaction(TypeTransaction.TRANSFERT_RECU)
                .montant(montant)
                .frais(BigDecimal.ZERO)
                .soldeAvant(soldeAvantDest)
                .soldeApres(soldeApresDest)
                .compteContrepartieId(source.getId())
                .description("Transfert de " + source.getNumeroCompte()
                        + " (" + source.getBanque().name() + ")"
                        + (desc.isEmpty() ? "" : " | " + desc))
                .build();

        Transaction savedEmis = transactionRepository.save(txEmis);
        Transaction savedRecu = transactionRepository.save(txRecu);

        return List.of(toResponse(savedEmis, source), toResponse(savedRecu, dest));
    }

    // ═══════════════════════════════════════════════════════════════════════
    //  HISTORIQUE
    // ═══════════════════════════════════════════════════════════════════════
    @Transactional(readOnly = true)
    public List<TransactionResponse> historiqueCompte(UUID compteId) {
        Compte compte = compteService.findOrThrow(compteId);
        return transactionRepository
                .findByCompteIdOrderByCreatedAtDesc(compteId)
                .stream()
                .map(t -> toResponse(t, compte))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public TransactionResponse obtenirTransaction(UUID id) {
        Transaction t = transactionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Transaction introuvable : " + id));
        return toResponse(t, t.getCompte());
    }

    // ─── MAPPER ────────────────────────────────────────────────────────────
    private TransactionResponse toResponse(Transaction t, Compte compte) {
        BigDecimal frais = t.getFrais() != null ? t.getFrais() : BigDecimal.ZERO;
        return TransactionResponse.builder()
                .id(t.getId())
                .compteId(compte.getId())
                .numeroCompte(compte.getNumeroCompte())
                .typeTransaction(t.getTypeTransaction())
                .montant(t.getMontant())
                .frais(frais)
                .montantTotal(t.getMontant().add(frais))
                .soldeAvant(t.getSoldeAvant())
                .soldeApres(t.getSoldeApres())
                .devise(compte.getDevise())
                .compteContrepartieId(t.getCompteContrepartieId())
                .description(t.getDescription())
                .createdAt(t.getCreatedAt())
                .build();
    }
}
