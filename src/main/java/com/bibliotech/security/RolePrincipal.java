package com.bibliotech.security;

import java.io.Serializable;
import java.security.Principal;
import java.util.Objects;

/** Un rôle de l'utilisateur connecté ("USER", "ADMIN"), placé dans le Subject JAAS. */
public final class RolePrincipal implements Principal, Serializable {

    private static final long serialVersionUID = 1L;

    private final String role;

    public RolePrincipal(String role) {
        this.role = Objects.requireNonNull(role);
    }

    @Override
    public String getName() { return role; }

    @Override
    public boolean equals(Object o) {
        return o instanceof RolePrincipal r && r.role.equals(role);
    }

    @Override
    public int hashCode() { return role.hashCode(); }

    @Override
    public String toString() { return "RolePrincipal{" + role + "}"; }
}