package com.banking.controller;

import com.banking.dto.request.TransactionRequest;
import com.banking.dto.request.TransferRequest;
import com.banking.dto.response.ApiResponse;
import com.banking.dto.response.TransactionResponse;
import com.banking.service.TransactionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/transactions")
@RequiredArgsConstructor
@Tag(name = "Transactions", description = "Dépôts, retraits et transferts d'argent — opérations atomiques")
@SecurityRequirement(name = "bearerAuth")
public class TransactionController {

    private final TransactionService transactionService;

    // ─── EFFECTUER UN DÉPÔT / RETRAIT ────────────────────────────────────
    @PostMapping
    @Operation(
        summary = "Effectuer un dépôt ou un retrait",
        description = """
            Opération **atomique** sur un seul compte.
            
            **Règles métier :**
            - **DEPOT**  : montant minimum **1 000 FCFA**
            - **RETRAIT** : montant minimum **1 000 000 FCFA**
            - Le compte doit être ACTIF
            - Le solde doit être suffisant pour un retrait
            
            Pour les transferts entre comptes, utilisez `POST /api/transactions/transferts`.
            """
    )
    public ResponseEntity<ApiResponse<TransactionResponse>> effectuer(
            @Valid @RequestBody TransactionRequest request) {
        TransactionResponse data = transactionService.effectuerTransaction(request);
        String msg = request.getTypeTransaction().name().equals("DEPOT")
                ? "Dépôt effectué avec succès."
                : "Retrait effectué avec succès.";
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(msg, data));
    }

    // ─── TRANSFERT ENTRE COMPTES ──────────────────────────────────────────
    @PostMapping("/transferts")
    @Operation(
        summary = "Transférer de l'argent entre deux comptes",
        description = """
            Effectue un transfert atomique entre deux comptes.
            
            **Règles métier :**
            - Montant minimum : **1 000 FCFA**
            - **Même banque** → aucun frais
            - **Banques différentes** → frais de **1 %** du montant (minimum **500 FCFA**)
            - Les deux comptes doivent être ACTIF
            - Le compte source doit avoir un solde ≥ montant + frais
            
            Retourne deux transactions : TRANSFERT_EMIS (source) et TRANSFERT_RECU (destinataire).
            """
    )
    public ResponseEntity<ApiResponse<List<TransactionResponse>>> transferer(
            @Valid @RequestBody TransferRequest request) {
        List<TransactionResponse> data = transactionService.effectuerTransfert(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Transfert effectué avec succès.", data));
    }

    // ─── HISTORIQUE D'UN COMPTE ────────────────────────────────────────────
    @GetMapping("/compte/{compteId}")
    @Operation(
        summary = "Historique des transactions d'un compte",
        description = "Retourne toutes les transactions triées par date décroissante."
    )
    public ResponseEntity<ApiResponse<List<TransactionResponse>>> historique(
            @Parameter(description = "UUID du compte") @PathVariable UUID compteId) {
        List<TransactionResponse> data = transactionService.historiqueCompte(compteId);
        return ResponseEntity.ok(
            ApiResponse.success(data.size() + " transaction(s) trouvée(s).", data));
    }

    // ─── DÉTAIL UNE TRANSACTION ────────────────────────────────────────────
    @GetMapping("/{id}")
    @Operation(summary = "Détails d'une transaction par son ID")
    public ResponseEntity<ApiResponse<TransactionResponse>> obtenir(
            @Parameter(description = "UUID de la transaction") @PathVariable UUID id) {
        return ResponseEntity.ok(
            ApiResponse.success("Transaction trouvée.", transactionService.obtenirTransaction(id)));
    }
}
