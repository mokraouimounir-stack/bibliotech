package com.bibliotech.security;

import java.io.Serializable;
import java.security.Principal;
import java.util.Objects;

/**
 * Identité de l'utilisateur connecté, placée dans le Subject JAAS.
 * etudiantId = null pour un bibliothécaire (ADMIN sans fiche étudiant).
 */
public final class UserPrincipal implements Principal, Serializable {

    private static final long serialVersionUID = 1L;

    private final String login;
    private final Long userId;
    private final Long etudiantId;

    public UserPrincipal(String login, Long userId, Long etudiantId) {
        this.login = Objects.requireNonNull(login);
        this.userId = Objects.requireNonNull(userId);
        this.etudiantId = etudiantId;
    }

    @Override
    public String getName() { return login; }

    public Long getUserId() { return userId; }

    public Long getEtudiantId() { return etudiantId; }

    @Override
    public boolean equals(Object o) {
        return o instanceof UserPrincipal p && p.userId.equals(userId);
    }

    @Override
    public int hashCode() { return userId.hashCode(); }

    @Override
    public String toString() {
        return "UserPrincipal{login='" + login + "', userId=" + userId + ", etudiantId=" + etudiantId + "}";
    }
}