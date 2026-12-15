package com.bibliotech.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.bibliotech.model.Livre;
import com.bibliotech.model.ValidationException;
import com.bibliotech.persistence.LivreRepository;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Test unitaire du Service : le Repository est remplacé par un FAUX (mock Mockito).
 * Aucune base de données n'est utilisée : on teste uniquement les règles métier.
 */
@ExtendWith(MockitoExtension.class)
class LivreServiceTest {

    @Mock
    LivreRepository repo;          // faux repository, piloté par le test

    @InjectMocks
    LivreService service;          // le vrai Service, qui reçoit le faux repository

    @Test
    void creer_initialise_les_disponibles_au_total_et_sauvegarde() {
        Livre livre = new Livre("Effective Java", "Joshua Bloch", 2018, 3);
        livre.setExemplairesDisponibles(0);                  // valeur fausse volontaire
        when(repo.save(livre)).thenReturn(livre);

        Livre resultat = service.creer(livre);

        assertThat(resultat.getExemplairesDisponibles()).isEqualTo(3);   // règle métier appliquée
        verify(repo).save(livre);                                         // et bien sauvegardé
    }

    @Test
    void creer_un_livre_invalide_ne_sauvegarde_rien() {
        Livre invalide = new Livre("", "Bloch", 1200, 3);

        assertThatThrownBy(() -> service.creer(invalide))
                .isInstanceOf(ValidationException.class);

        verify(repo, never()).save(any());                   // rien n'est envoyé à la base
    }

    @Test
    void lister_delegue_au_repository() {
        when(repo.findAll()).thenReturn(List.of(new Livre("A", "B", 2000, 1)));

        assertThat(service.lister()).hasSize(1);
        verify(repo).findAll();
    }

    @Test
    void chercher_un_livre_inexistant_renvoie_vide() {
        when(repo.findById(99L)).thenReturn(Optional.empty());

        assertThat(service.chercher(99L)).isEmpty();
    }
}