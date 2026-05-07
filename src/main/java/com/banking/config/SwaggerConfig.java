package com.banking.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SwaggerConfig {

    @Bean
    public OpenAPI openAPI() {
        final String securitySchemeName = "bearerAuth";

        return new OpenAPI()
                .info(new Info()
                        .title("🏦 API Bancaire")
                        .version("1.0.0")
                        .description("""
                                ## API REST complète pour une application bancaire
                                
                                **Fonctionnalités :**
                                - ✅ CRUD complet des utilisateurs (créer, lire, modifier, supprimer)
                                - ✅ Authentification sécurisée JWT
                                - ✅ Création de comptes bancaires (COURANT / EPARGNE)
                                - ✅ Transactions atomiques : dépôt & retrait
                                - ✅ Historique des transactions avec filtrage
                                
                                **Procédure d'utilisation :**
                                1. `POST /api/auth/register` — créer un utilisateur
                                2. `POST /api/auth/login` — obtenir le token JWT
                                3. Cliquer **Authorize** → entrer `Bearer <votre_token>`
                                4. `POST /api/comptes` — créer un compte bancaire
                                5. `POST /api/transactions` — effectuer un dépôt ou retrait
                                """)
                        .contact(new Contact()
                                .name("Support Banque CM")
                                .email("support@banque.cm")))
                .addSecurityItem(new SecurityRequirement().addList(securitySchemeName))
                .components(new Components()
                        .addSecuritySchemes(securitySchemeName, new SecurityScheme()
                                .name(securitySchemeName)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Entrez le token JWT. Format : Bearer &lt;token&gt;")));
    }
}