package com.bibliotech.security;

import javax.security.auth.callback.Callback;

/** Callback JAAS "maison" : transporte le token jusqu'au TokenLoginModule. */
public class TokenCallback implements Callback {

    private String token;

    public String getToken() { return token; }

    public void setToken(String token) { this.token = token; }
}