package com.bibliotech.security;

import com.bibliotech.model.Utilisateur;
import com.bibliotech.persistence.UtilisateurRepository;

import javax.security.auth.Subject;
import javax.security.auth.callback.Callback;
import javax.security.auth.callback.CallbackHandler;
import javax.security.auth.login.FailedLoginException;
import javax.security.auth.login.LoginException;
import javax.security.auth.spi.LoginModule;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * LoginModule JAAS "par token" (entrée BiblioTechToken de jaas.conf), appelé à CHAQUE requête :
 * 1. reçoit le token via TokenCallback ;
 * 2. le valide auprès du TokenStore (existe + pas expiré) -> userId ;
 * 3. recharge l'utilisateur en base (compte toujours actif ? rôles à jour ?) ;
 * 4. peuple le Subject avec UserPrincipal + RolePrincipal.
 */
public class TokenLoginModule implements LoginModule {

    private Subject subject;
    private CallbackHandler handler;

    private UserPrincipal user;
    private final Set<RolePrincipal> roles = new HashSet<>();
    private boolean succes;

    @Override
    public void initialize(Subject subject, CallbackHandler handler,
                           Map<String, ?> sharedState, Map<String, ?> options) {
        this.subject = subject;
        this.handler = handler;
    }

    @Override
    public boolean login() throws LoginException {
        TokenCallback tokenCb = new TokenCallback();
        try {
            handler.handle(new Callback[]{tokenCb});
        } catch (Exception e) {
            throw new LoginException("Impossible de lire le token : " + e.getMessage());
        }

        Long userId = TokenStore.valider(tokenCb.getToken())
                .orElseThrow(() -> new FailedLoginException("token invalide ou expiré"));

        Utilisateur dbUser = new UtilisateurRepository().findById(userId)
                .orElseThrow(() -> new FailedLoginException("utilisateur supprimé"));
        if (!dbUser.isActif()) {
            throw new FailedLoginException("compte désactivé");
        }

        Long etudiantId = dbUser.getEtudiant() != null ? dbUser.getEtudiant().getId() : null;
        user = new UserPrincipal(dbUser.getLogin(), dbUser.getId(), etudiantId);
        dbUser.getRoles().forEach(r -> roles.add(new RolePrincipal(r)));
        succes = true;
        return true;
    }

    @Override
    public boolean commit() {
        if (!succes) {
            return false;
        }
        subject.getPrincipals().add(user);
        subject.getPrincipals().addAll(roles);
        return true;
    }

    @Override
    public boolean abort() {
        if (!succes) {
            return false;
        }
        nettoyer();
        return true;
    }

    @Override
    public boolean logout() {
        if (user != null) {
            subject.getPrincipals().remove(user);
            subject.getPrincipals().removeAll(roles);
        }
        nettoyer();
        return true;
    }

    private void nettoyer() {
        user = null;
        roles.clear();
        succes = false;
    }
}