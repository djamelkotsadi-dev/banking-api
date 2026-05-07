package com.banking.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * DTO pour un transfert entre deux comptes.
 * Si les comptes appartiennent à la même banque : aucun frais.
 * Sinon : frais de 1% du montant (minimum 500 FCFA).
 */
@Data
public class TransferRequest {

    @NotNull(message = "L'ID du compte source est obligatoire")
    private UUID compteSourceId;

    @NotNull(message = "L'ID du compte destinataire est obligatoire")
    private UUID compteDestinataireId;

    @NotNull(message = "Le montant est obligatoire")
    @DecimalMin(value = "1000.00", message = "Le montant minimum de transfert est de 1 000 FCFA")
    private BigDecimal montant;

    private String description;
}
