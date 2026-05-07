package com.banking.dto.request;

import com.banking.enums.TypeTransaction;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * DTO pour dépôt ou retrait simple.
 * - Dépôt  : minimum 1 000 FCFA
 * - Retrait : minimum 1 000 000 FCFA  (validé dans le service)
 */
@Data
public class TransactionRequest {
    @NotNull(message = "L'ID du compte est obligatoire")
    private UUID compteId;

    @NotNull(message = "Le type de transaction est obligatoire")
    private TypeTransaction typeTransaction;

    @NotNull(message = "Le montant est obligatoire")
    @DecimalMin(value = "1000.00", message = "Le montant minimum est de 1 000 FCFA")
    private BigDecimal montant;

    private String description;
}
