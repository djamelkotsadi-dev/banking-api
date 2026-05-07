package com.banking.controller;

import com.banking.dto.request.UpdateUtilisateurRequest;
import com.banking.dto.response.ApiResponse;
import com.banking.dto.response.UtilisateurResponse;
import com.banking.service.UtilisateurService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/utilisateurs")
@RequiredArgsConstructor
@Tag(name = "Utilisateurs", description = "CRUD complet des utilisateurs")
@SecurityRequirement(name = "bearerAuth")
public class UtilisateurController {

    private final UtilisateurService utilisateurService;

    // ─── GET ALL ───────────────────────────────────────────────────────────
    @GetMapping
    @Operation(summary = "Lister tous les utilisateurs")
    public ResponseEntity<ApiResponse<List<UtilisateurResponse>>> listerTous() {
        List<UtilisateurResponse> data = utilisateurService.listerUtilisateurs();
        return ResponseEntity.ok(
            ApiResponse.success(data.size() + " utilisateur(s) trouvé(s).", data));
    }

    // ─── GET ONE ───────────────────────────────────────────────────────────
    @GetMapping("/{id}")
    @Operation(summary = "Obtenir un utilisateur par son ID")
    public ResponseEntity<ApiResponse<UtilisateurResponse>> obtenir(
            @Parameter(description = "UUID de l'utilisateur") @PathVariable UUID id) {
        return ResponseEntity.ok(
            ApiResponse.success("Utilisateur trouvé.", utilisateurService.obtenirUtilisateur(id)));
    }

    // ─── UPDATE ────────────────────────────────────────────────────────────
    @PutMapping("/{id}")
    @Operation(
        summary = "Mettre à jour un utilisateur",
        description = "Tous les champs sont optionnels. Seuls les champs fournis sont modifiés."
    )
    public ResponseEntity<ApiResponse<UtilisateurResponse>> modifier(
            @Parameter(description = "UUID de l'utilisateur") @PathVariable UUID id,
            @RequestBody UpdateUtilisateurRequest request) {
        UtilisateurResponse data = utilisateurService.modifierUtilisateur(id, request);
        return ResponseEntity.ok(ApiResponse.success("Utilisateur mis à jour.", data));
    }

    // ─── DELETE ────────────────────────────────────────────────────────────
    @DeleteMapping("/{id}")
    @Operation(
        summary = "Supprimer un utilisateur",
        description = "Supprime l'utilisateur et tous ses comptes associés (CASCADE)."
    )
    public ResponseEntity<ApiResponse<Void>> supprimer(
            @Parameter(description = "UUID de l'utilisateur") @PathVariable UUID id) {
        utilisateurService.supprimerUtilisateur(id);
        return ResponseEntity.ok(ApiResponse.success("Utilisateur supprimé avec succès."));
    }
}