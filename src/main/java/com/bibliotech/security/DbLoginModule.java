package com.bibliotech.security;

import com.bibliotech.model.Utilisateur;
import com.bibliotech.persistence.UtilisateurRepository;

import javax.security.auth.Subject;
import javax.security.auth.callback.Callback;
import javax.security.auth.callback.CallbackHandler;
import javax.security.auth.callback.NameCallback;
import javax.security.auth.callback.PasswordCallback;
import javax.security.auth.login.FailedLoginException;
import javax.security.auth.login.LoginException;
import javax.security.auth.spi.LoginModule;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * LoginModule JAAS "login + mot de passe" (entrée BiblioTechLogin de jaas.conf).
 * login()  : vérifie le compte en base (existe, actif, mot de passe BCrypt correct)
 * commit() : ajoute UserPrincipal + RolePrincipal au Subject
 */
public class DbLoginModule implements LoginModule {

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
        NameCallback nameCb = new NameCallback("login");
        PasswordCallback pwdCb = new PasswordCallback("password", false);
        try {
            handler.handle(new Callback[]{nameCb, pwdCb});
        } catch (Exception e) {
            throw new LoginException("Impossible de lire les identifiants : " + e.getMessage());
        }

        String login = nameCb.getName();
        String password = pwdCb.getPassword() == null ? "" : new String(pwdCb.getPassword());
        pwdCb.clearPassword();                                  // on efface le mot de passe de la mémoire

        if (login == null || login.isBlank()) {
            throw new FailedLoginException("login vide");
        }

        Utilisateur dbUser = new UtilisateurRepository().findByLogin(login)
                .orElseThrow(() -> new FailedLoginException("utilisateur inconnu"));

        if (!dbUser.isActif()) {
            throw new FailedLoginException("compte désactivé");
        }
        if (!PasswordHasher.verify(password, dbUser.getPassword())) {
            throw new FailedLoginException("mot de passe incorrect");
        }

        // l'etudiantId peut être null (bibliothécaire pur)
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