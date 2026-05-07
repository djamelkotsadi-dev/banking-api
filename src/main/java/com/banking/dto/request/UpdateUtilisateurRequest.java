package com.banking.dto.request;

import lombok.Data;

@Data
public class UpdateUtilisateurRequest {
    private String nom;
    private String prenom;
    private String email;
    private String telephone;
}
