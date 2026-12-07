package com.hasalp.ctoulel_finance_service.security;

/**
 * Principal attache a l'Authentication par le JwtAuthenticationFilter.
 * userId peut etre null pour un token plus ancien qui ne porterait pas
 * encore ce claim.
 */
public record AuthenticatedUser(String email, Long userId) {
}
