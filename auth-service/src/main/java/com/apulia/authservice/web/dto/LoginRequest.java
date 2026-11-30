package com.apulia.authservice.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Corpo di {@code POST /auth/login}.
 *
 * <p>I limiti replicano quelli delle colonne ({@code username} 50 caratteri) e
 * fermano i payload abnormi prima di toccare il database.</p>
 */
public record LoginRequest(
        @NotBlank(message = "must not be blank")
        @Size(max = 50, message = "must be at most 50 characters")
        String username,

        @NotBlank(message = "must not be blank")
        @Size(max = 100, message = "must be at most 100 characters")
        String password) {
}
