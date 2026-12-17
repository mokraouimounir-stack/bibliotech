package com.bibliotech.security;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PasswordHasherTest {

    /** Le hash du compte "admin" inséré par sql/securite.sql (mot de passe : "secret"). */
    private static final String HASH_ADMIN =
            "$2a$10$F94DzQ1jw23lVKva5uTSV..hkGGPOXjTA/ZJUZcCYOR7IIPAs.UG2";

    @Test
    void le_bon_mot_de_passe_est_accepte() {
        assertThat(PasswordHasher.verify("secret", HASH_ADMIN)).isTrue();
    }

    @Test
    void un_mauvais_mot_de_passe_est_refuse() {
        assertThat(PasswordHasher.verify("Secret", HASH_ADMIN)).isFalse();
        assertThat(PasswordHasher.verify("", HASH_ADMIN)).isFalse();
        assertThat(PasswordHasher.verify(null, HASH_ADMIN)).isFalse();
    }

    @Test
    void deux_hash_du_meme_mot_de_passe_sont_differents_grace_au_sel() {
        String h1 = PasswordHasher.hash("secret");
        String h2 = PasswordHasher.hash("secret");

        assertThat(h1).isNotEqualTo(h2);                         // sel aléatoire
        assertThat(PasswordHasher.verify("secret", h1)).isTrue();  // mais les deux sont valides
        assertThat(PasswordHasher.verify("secret", h2)).isTrue();
    }
}