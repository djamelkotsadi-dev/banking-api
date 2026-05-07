package com.banking.controller;

import com.banking.dto.request.CreateCompteRequest;
import com.banking.dto.response.ApiResponse;
import com.banking.dto.response.CompteResponse;
import com.banking.service.CompteService;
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
@RequestMapping("/api/comptes")
@RequiredArgsConstructor
@Tag(name = "Comptes", description = "Gestion des comptes bancaires")
@SecurityRequirement(name = "bearerAuth")
public class CompteController {

    private final CompteService compteService;

    // ─── CREATE ────────────────────────────────────────────────────────────
    @PostMapping
    @Operation(
        summary = "Créer un compte bancaire",
        description = "Crée un compte COURANT ou EPARGNE pour un utilisateur existant."
    )
    public ResponseEntity<ApiResponse<CompteResponse>> creer(
            @Valid @RequestBody CreateCompteRequest request) {
        CompteResponse data = compteService.creerCompte(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Compte créé avec succès.", data));
    }

    // ─── GET ALL ───────────────────────────────────────────────────────────
    @GetMapping
    @Operation(summary = "Lister tous les comptes")
    public ResponseEntity<ApiResponse<List<CompteResponse>>> listerTous() {
        List<CompteResponse> data = compteService.listerTousComptes();
        return ResponseEntity.ok(
            ApiResponse.success(data.size() + " compte(s) trouvé(s).", data));
    }

    // ─── GET ONE ───────────────────────────────────────────────────────────
    @GetMapping("/{id}")
    @Operation(summary = "Obtenir un compte par son ID")
    public ResponseEntity<ApiResponse<CompteResponse>> obtenir(
            @Parameter(description = "UUID du compte") @PathVariable UUID id) {
        return ResponseEntity.ok(
            ApiResponse.success("Compte trouvé.", compteService.obtenirCompte(id)));
    }

    // ─── GET BY USER ───────────────────────────────────────────────────────
    @GetMapping("/utilisateur/{utilisateurId}")
    @Operation(summary = "Lister les comptes d'un utilisateur")
    public ResponseEntity<ApiResponse<List<CompteResponse>>> listerParUtilisateur(
            @Parameter(description = "UUID de l'utilisateur") @PathVariable UUID utilisateurId) {
        List<CompteResponse> data = compteService.listerComptesParUtilisateur(utilisateurId);
        return ResponseEntity.ok(
            ApiResponse.success(data.size() + " compte(s) trouvé(s).", data));
    }
}