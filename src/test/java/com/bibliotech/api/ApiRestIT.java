package com.bibliotech.api;

import com.bibliotech.api.dto.EmpruntCreateDTO;
import com.bibliotech.api.dto.LivreCreateDTO;
import com.bibliotech.api.dto.LoginRequest;
import com.bibliotech.persistence.DonneesDeTest;
import com.sun.net.httpserver.HttpServer;
import io.restassured.RestAssured;
import jakarta.json.bind.Jsonb;
import jakarta.json.bind.JsonbBuilder;
import org.glassfish.jersey.jdkhttp.JdkHttpServerFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.security.auth.login.Configuration;
import java.net.ServerSocket;
import java.net.URI;
import java.net.URL;
import java.nio.file.Paths;

import static io.restassured.RestAssured.given;
import static io.restassured.RestAssured.when;
import static io.restassured.http.ContentType.JSON;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;

/**
 * Exercice 8 : tests de l'API REST "de bout en bout", avec de VRAIES requêtes HTTP (REST-Assured).
 * Pendant les tests, l'API tourne dans le petit serveur HTTP du JDK (pas besoin de Tomcat),
 * avec la vraie configuration (JerseyConfig : filtre JAAS, @RolesAllowed, mappers d'erreurs)
 * et la base H2 en mémoire remplie par DonneesDeTest.
 */
class ApiRestIT {

    private static final Jsonb JSONB = JsonbBuilder.create();
    private static HttpServer serveur;

    private DonneesDeTest.Jeu jeu;
    private Long aliceId;
    private Long bobId;

    // ======================= démarrage / arrêt du serveur =======================

    @BeforeAll
    static void demarrerApi() throws Exception {
        DonneesDeTest.activerBaseDeTest();                   // H2 au lieu de PostgreSQL
        chargerJaas();                                       // ce que fait JaasInitializer dans Tomcat

        int port;
        try (ServerSocket libre = new ServerSocket(0)) {     // un port libre au hasard
            port = libre.getLocalPort();
        }
        // Racine "/" : c'est @ApplicationPath("/api") de JerseyConfig qui ajoute "/api"
        // (avec ".../api/" ici, l'API répondrait sur /api/api/livres -> 404)
        serveur = JdkHttpServerFactory.createHttpServer(
                URI.create("http://localhost:" + port + "/"), new JerseyConfig());

        RestAssured.baseURI = "http://localhost";
        RestAssured.port = port;
    }

    @AfterAll
    static void arreterApi() {
        if (serveur != null) {
            serveur.stop(0);
        }
        RestAssured.reset();
    }

    @BeforeEach
    void donnees() {
        jeu = DonneesDeTest.charger();                       // base remise à zéro avant chaque test
        aliceId = jeu.alice().getId();
        bobId = jeu.bob().getId();
    }

    private static void chargerJaas() throws Exception {
        URL url = ApiRestIT.class.getClassLoader().getResource("jaas.conf");
        System.setProperty("java.security.auth.login.config", Paths.get(url.toURI()).toString());
        Configuration.getConfiguration().refresh();
    }

    // ======================= utilitaires =======================

    /** POST /api/login et renvoie le token. */
    private static String login(String login, String password) {
        return given()
                .contentType(JSON)
                .body(json(new LoginRequest(login, password)))
            .when().post("/api/login")
            .then().statusCode(200)
                .extract().path("token");
    }

    /** Objet Java -> JSON avec JSON-B (le même moteur que l'API). */
    private static String json(Object objet) {
        return JSONB.toJson(objet);
    }

    // ======================= tests du sujet =======================

    @Test
    void admin_can_create_livre() {
        var token = login("admin", "secret");

        Long id = given()
                .header("Authorization", "Bearer " + token)
                .contentType(JSON)
                .body(json(new LivreCreateDTO("Effective Java", "Bloch", 2018, 5)))
            .when().post("/api/livres")
            .then().statusCode(201)
                .header("Location", containsString("/api/livres/"))
                .extract().jsonPath().getLong("id");

        given()
                .header("Authorization", "Bearer " + token)
            .when().get("/api/livres/" + id)
            .then().statusCode(200)
                .body("titre", equalTo("Effective Java"));
    }

    @Test
    void user_cannot_create_livre() {
        var token = login("alice", "secret");

        given()
                .header("Authorization", "Bearer " + token)
                .contentType(JSON)
                .body(json(new LivreCreateDTO("Hijack", "Mallory", 2024, 1)))
            .when().post("/api/livres")
            .then().statusCode(403)
                .body("status", equalTo(403));
    }

    @Test
    void user_can_emprunter_pour_lui_meme() {
        var token = login("alice", "secret");
        Long cleanCode = jeu.livres().get(0).getId();

        given()
                .header("Authorization", "Bearer " + token)
                .contentType(JSON)
                .body(json(new EmpruntCreateDTO(cleanCode, aliceId, 14)))
            .when().post("/api/emprunts")
            .then().statusCode(201)
                .header("Location", containsString("/api/emprunts/"));
    }

    @Test
    void user_cannot_emprunter_pour_autrui() {
        var token = login("alice", "secret");
        Long cleanCode = jeu.livres().get(0).getId();

        given()
                .header("Authorization", "Bearer " + token)
                .contentType(JSON)
                .body(json(new EmpruntCreateDTO(cleanCode, bobId, 14)))
            .when().post("/api/emprunts")
            .then().statusCode(403);
    }

    @Test
    void emprunter_livre_indisponible_renvoie_409() {
        // "Effective Java" n'a qu'UN exemplaire dans le jeu de données : le 1er emprunt le prend
        var token = login("alice", "secret");
        Long effectiveJava = jeu.livres().get(1).getId();
        String corps = json(new EmpruntCreateDTO(effectiveJava, aliceId, 14));

        given().header("Authorization", "Bearer " + token).contentType(JSON).body(corps)
            .when().post("/api/emprunts")
            .then().statusCode(201);

        given().header("Authorization", "Bearer " + token).contentType(JSON).body(corps)
            .when().post("/api/emprunts")
            .then().statusCode(409)
                .body("error", equalTo("Conflict"));
    }

    @Test
    void get_without_token_returns_401() {
        when().get("/api/livres").then().statusCode(401);
    }

    // ======================= tests en plus (bonus JAAS) =======================

    @Test
    void login_avec_mauvais_mot_de_passe_renvoie_401() {
        given()
                .contentType(JSON)
                .body(json(new LoginRequest("alice", "faux")))
            .when().post("/api/login")
            .then().statusCode(401)
                .body("message", equalTo("auth failed"));
    }

    @Test
    void get_avec_token_valide_renvoie_200() {
        var token = login("alice", "secret");

        given()
                .header("Authorization", "Bearer " + token)
            .when().get("/api/livres")
            .then().statusCode(200)
                .body("size()", equalTo(3));
    }

    @Test
    void get_avec_faux_token_renvoie_401() {
        given()
                .header("Authorization", "Bearer nimportequoi")
            .when().get("/api/livres")
            .then().statusCode(401)
                .header("WWW-Authenticate", equalTo("Bearer"));
    }

    @Test
    void creation_invalide_renvoie_400_avec_violations() {
        var token = login("admin", "secret");

        given()
                .header("Authorization", "Bearer " + token)
                .contentType(JSON)
                .body(json(new LivreCreateDTO("", "Moi", 1200, 2)))
            .when().post("/api/livres")
            .then().statusCode(400)
                .body("violations.size()", equalTo(2));
    }
}