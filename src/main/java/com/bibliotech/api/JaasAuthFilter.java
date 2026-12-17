package com.bibliotech.api;

import com.bibliotech.api.erreurs.ErreurJson;
import com.bibliotech.security.JaasSecurityContext;
import com.bibliotech.security.TokenCallbackHandler;
import jakarta.annotation.Priority;
import jakarta.ws.rs.HttpMethod;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;

import javax.security.auth.Subject;
import javax.security.auth.login.LoginContext;
import javax.security.auth.login.LoginException;

/**
 * Filtre d'AUTHENTIFICATION exécuté avant chaque ressource :
 * - pas de header "Authorization: Bearer ..."  -> 401 "missing token"
 * - token invalide / expiré (TokenLoginModule)  -> 401 "invalid token"
 * - sinon : installe un SecurityContext (utilisateur + rôles). L'AUTORISATION (@RolesAllowed -> 403)
 *   est faite ensuite par RolesAllowedDynamicFeature, enregistré dans JerseyConfig.
 * Aucune session HTTP : l'utilisateur est reconstruit à chaque requête (stateless).
 */
@Provider
@Priority(Priorities.AUTHENTICATION)
public class JaasAuthFilter implements ContainerRequestFilter {

    private static final String PREFIXE = "Bearer ";

    @Override
    public void filter(ContainerRequestContext ctx) {
        if (estRoutePublique(ctx)) {
            return;
        }

        String auth = ctx.getHeaderString(HttpHeaders.AUTHORIZATION);
        if (auth == null || !auth.startsWith(PREFIXE)) {
            ctx.abortWith(non401("missing token"));
            return;
        }

        String token = auth.substring(PREFIXE.length()).trim();
        try {
            LoginContext loginCtx = new LoginContext("BiblioTechToken", new TokenCallbackHandler(token));
            loginCtx.login();                                        // -> TokenLoginModule
            Subject subject = loginCtx.getSubject();
            boolean https = ctx.getSecurityContext() != null && ctx.getSecurityContext().isSecure();
            ctx.setSecurityContext(new JaasSecurityContext(subject, https));
        } catch (LoginException e) {
            ctx.abortWith(non401("invalid token"));
        }
    }

    /**
     * Seule route sans token : POST /api/login (égalité STRICTE, pas startsWith : voir question bonus B.1).
     * getPath() renvoie le chemin relatif à /api, ex. "login" ou "livres/3".
     */
    private static boolean estRoutePublique(ContainerRequestContext ctx) {
        String chemin = ctx.getUriInfo().getPath();
        chemin = chemin.replaceAll("^/+", "").replaceAll("/+$", "");
        return HttpMethod.POST.equals(ctx.getMethod()) && "login".equals(chemin);
    }

    /** 401 + header WWW-Authenticate (indique au client QUEL schéma d'authentification utiliser). */
    private static Response non401(String message) {
        Response r = ErreurJson.reponse(401, "Unauthorized", message, null);
        return Response.fromResponse(r).header(HttpHeaders.WWW_AUTHENTICATE, "Bearer").build();
    }
}