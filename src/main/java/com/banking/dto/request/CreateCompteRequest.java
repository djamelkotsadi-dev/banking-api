package com.banking.dto.request;

import com.banking.enums.Banque;
import com.banking.enums.TypeCompte;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.UUID;

@Data
public class CreateCompteRequest {
    @NotNull(message = "L'ID utilisateur est obligatoire")
    private UUID utilisateurId;

    @NotNull(message = "Le type de compte est obligatoire")
    private TypeCompte typeCompte;

    @NotNull(message = "La banque est obligatoire")
    private Banque banque;

    private String devise = "XAF";
}
