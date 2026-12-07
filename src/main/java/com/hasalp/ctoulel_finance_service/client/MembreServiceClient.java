package com.hasalp.ctoulel_finance_service.client;

import com.hasalp.ctoulel_finance_service.security.TenantContext;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Appel inter-service finance-service -> member-service, pour resoudre le
 * membreId de l'utilisateur courant (verification "ne voit que ses propres
 * cotisations" pour le role USER). Le token du caller et le tenant courant
 * sont transmis tels quels : member-service applique ses propres regles
 * d'authentification/isolation tenant sur cet appel comme sur tout autre.
 */
@Component
public class MembreServiceClient {

    private final RestClient restClient;
    private final HttpServletRequest request;

    public MembreServiceClient(RestClient.Builder loadBalancedRestClientBuilder, HttpServletRequest request) {
        this.restClient = loadBalancedRestClientBuilder.baseUrl("lb://member-service").build();
        this.request = request;
    }

    /**
     * Null si cet utilisateur n'a aucune fiche membre associee.
     */
    public Long findOwnMembreId(Long userId) {
        return restClient.get()
                .uri("/api/membres/by-user/{userId}", userId)
                .header(HttpHeaders.AUTHORIZATION, request.getHeader(HttpHeaders.AUTHORIZATION))
                .header("X-Tenant-Id", String.valueOf(TenantContext.get()))
                .exchange((req, res) -> {
                    if (res.getStatusCode() == HttpStatusCode.valueOf(404)) {
                        return null;
                    }
                    return res.bodyTo(MembreResponse.class).memberId();
                });
    }

    private record MembreResponse(Long memberId) {
    }
}
