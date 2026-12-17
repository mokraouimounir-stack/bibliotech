package com.bibliotech.security;

import javax.security.auth.callback.Callback;
import javax.security.auth.callback.CallbackHandler;
import javax.security.auth.callback.NameCallback;
import javax.security.auth.callback.PasswordCallback;
import javax.security.auth.callback.UnsupportedCallbackException;

/**
 * Fournit au LoginModule le login et le mot de passe reçus dans POST /api/login.
 * (JAAS ne passe jamais les identifiants directement : il les "demande" via des callbacks.)
 */
public class SimpleCallbackHandler implements CallbackHandler {

    private final String login;
    private final char[] password;

    public SimpleCallbackHandler(String login, String password) {
        this.login = login;
        this.password = password == null ? new char[0] : password.toCharArray();
    }

    @Override
    public void handle(Callback[] callbacks) throws UnsupportedCallbackException {
        for (Callback cb : callbacks) {
            if (cb instanceof NameCallback nc) {
                nc.setName(login);
            } else if (cb instanceof PasswordCallback pc) {
                pc.setPassword(password);
            } else {
                throw new UnsupportedCallbackException(cb);
            }
        }
    }
}