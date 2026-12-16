package com.bibliotech.model;

import jakarta.json.bind.Jsonb;
import jakarta.json.bind.JsonbBuilder;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Exercice 7.3 : relation bidirectionnelle Livre <-> Emprunt et sérialisation JSON.
 * Sans protection : Livre -> emprunts -> livre -> emprunts -> ... boucle infinie.
 */
class CycleJsonTest {

    @Test
    void serialiser_un_livre_avec_ses_emprunts_ne_boucle_pas() throws Exception {
        // Un livre avec un emprunt, relié dans LES DEUX sens (comme Hibernate le fait)
        Livre livre = new Livre("Clean Code", "Robert C. Martin", 2008, 3);
        Emprunt emprunt = new Emprunt(livre, null, LocalDate.now(), LocalDate.now().plusDays(14));
        livre.getEmprunts().add(emprunt);

        try (Jsonb jsonb = JsonbBuilder.create()) {
            String json = jsonb.toJson(livre);
            System.out.println("JSON produit : " + json);

            assertThat(json).contains("Clean Code");
            assertThat(json).doesNotContain("emprunts");   // la collection n'est plus envoyée
        }
    }
}