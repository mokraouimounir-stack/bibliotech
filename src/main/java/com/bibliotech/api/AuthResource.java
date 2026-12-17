package com.bibliotech.api;

import com.bibliotech.api.dto.LoginRequest;
import com.bibliotech.api.erreurs.ErreurJson;
import com.bibliotech.security.RolePrincipal;
import com.bibliotech.security.SimpleCallbackHandler;
import com.bibliotech.security.TokenStore;
import com.bibliotech.security.UserPrincipal;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import javax.security.auth.Subject;
import javax.security.auth.login.LoginContext;
import javax.security.auth.login.LoginException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

/**
 * POST /api/login : authentification par JAAS (DbLoginModule), puis émission d'un token.
 * Le serveur ne crée AUCUNE session HTTP : le client renverra le token à chaque requête.
 */
@Path("/login")
public class AuthResource {

    private static final Logger LOG = Logger.getLogger(AuthResource.class.getName());

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Response login(LoginRequest req) {
        if (req == null || req.login() == null || req.password() == null) {
            return ErreurJson.reponse(400, "Bad Request", "login et password sont obligatoires", null);
        }
        try {
            LoginContext ctx = new LoginContext("BiblioTechLogin",
                    new SimpleCallbackHandler(req.login(), req.password()));
            ctx.login();                                    // -> DbLoginModule.login() puis commit()
            Subject subject = ctx.getSubject();

            String token = TokenStore.issue(subject);
            UserPrincipal user = subject.getPrincipals(UserPrincipal.class).iterator().next();
            List<String> roles = subject.getPrincipals(RolePrincipal.class).stream()
                    .map(RolePrincipal::getName).sorted().toList();

            LOG.info("Connexion réussie : " + user.getName());     // jamais le mot de passe ni le token dans les logs

            Map<String, Object> corps = new LinkedHashMap<>();
            corps.put("token", token);
            corps.put("expiresIn", TokenStore.DUREE_VIE.toSeconds());
            corps.put("user", user.getName());
            corps.put("roles", roles);
            return Response.ok(corps).build();

        } catch (LoginException e) {
            LOG.info("Échec de connexion pour le login '" + req.login() + "'");
            // Message volontairement vague : on ne dit pas si c'est le login ou le mot de passe qui est faux
            return ErreurJson.reponse(401, "Unauthorized", "auth failed", null);
        }
    }
}