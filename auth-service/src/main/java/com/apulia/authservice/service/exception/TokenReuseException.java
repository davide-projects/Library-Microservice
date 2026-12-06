package com.apulia.authservice.service.exception;

/**
 * Presentato un refresh token gia' revocato: possibile furto.
 */
public class TokenReuseException extends RuntimeException {

    public TokenReuseException() {
        super("Reuse of a revoked refresh token");
    }
}