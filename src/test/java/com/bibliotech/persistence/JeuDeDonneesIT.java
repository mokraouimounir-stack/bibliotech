package com.bibliotech.persistence;

import com.bibliotech.model.Utilisateur;
import com.bibliotech.security.PasswordHasher;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** Vérifie le jeu de données initial (exercice 7.3) et l'UtilisateurRepository sur H2. */
class JeuDeDonneesIT {

    private DonneesDeTest.Jeu jeu;

    @BeforeAll
    static void baseDeTest() {
        DonneesDeTest.activerBaseDeTest();
    }

    @BeforeEach
    void charger() {
        jeu = DonneesDeTest.charger();
    }

    @Test
    void contient_3_livres_2_etudiants_2_utilisateurs_et_aucun_emprunt() {
        assertThat(new LivreRepository().findAll()).hasSize(3);
        assertThat(new EtudiantRepository().findAll()).hasSize(2);
        assertThat(new UtilisateurRepository().findAll()).hasSize(2);
        assertThat(new EmpruntRepository().findAll()).isEmpty();
    }

    @Test
    void alice_est_un_USER_lie_a_un_etudiant() {
        Utilisateur alice = new UtilisateurRepository().findByLogin("alice").orElseThrow();

        assertThat(alice.getRoles()).containsExactly("USER");
        assertThat(alice.getEtudiant()).isNotNull();
        assertThat(alice.getEtudiant().getId()).isEqualTo(jeu.alice().getId());
    }

    @Test
    void admin_est_un_bibliothecaire_sans_etudiant() {
        Utilisateur admin = new UtilisateurRepository().findByLogin("admin").orElseThrow();

        assertThat(admin.getRoles()).contains("ADMIN");
        assertThat(admin.getEtudiant()).isNull();
    }

    @Test
    void le_mot_de_passe_est_stocke_hache_et_verifiable() {
        Utilisateur alice = new UtilisateurRepository().findByLogin("alice").orElseThrow();

        assertThat(alice.getPassword()).isNotEqualTo(DonneesDeTest.MOT_DE_PASSE).startsWith("$2a$");
        assertThat(PasswordHasher.verify(DonneesDeTest.MOT_DE_PASSE, alice.getPassword())).isTrue();
    }

    @Test
    void login_inconnu_ne_trouve_personne() {
        assertThat(new UtilisateurRepository().findByLogin("pirate")).isEmpty();
    }
}