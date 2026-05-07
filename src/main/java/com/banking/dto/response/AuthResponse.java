package com.banking.dto.response;

import lombok.Builder;
import lombok.Data;

import java.util.UUID;

@Data
@Builder
public class AuthResponse {
    private String token;
    private String type;
    private UUID id;
    private String nom;
    private String prenom;
    private String email;
}
