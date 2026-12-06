package com.apulia.authservice.security;

/**
 * Tipo di token emesso da auth-service.
 * Il claim {@code typ} impedisce di usare un refresh token al posto di un access token.
 */
public enum TokenType {

    ACCESS,

    REFRESH

}
