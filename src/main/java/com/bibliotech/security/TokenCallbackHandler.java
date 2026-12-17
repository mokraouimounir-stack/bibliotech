package com.bibliotech.security;

import javax.security.auth.callback.Callback;
import javax.security.auth.callback.CallbackHandler;
import javax.security.auth.callback.UnsupportedCallbackException;

/** Fournit le token (lu dans le header Authorization) au TokenLoginModule. */
public class TokenCallbackHandler implements CallbackHandler {

    private final String token;

    public TokenCallbackHandler(String token) {
        this.token = token;
    }

    @Override
    public void handle(Callback[] callbacks) throws UnsupportedCallbackException {
        for (Callback cb : callbacks) {
            if (cb instanceof TokenCallback tc) {
                tc.setToken(token);
            } else {
                throw new UnsupportedCallbackException(cb);
            }
        }
    }
}