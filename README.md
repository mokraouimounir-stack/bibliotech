# BiblioTech — Backend REST sécurisé, testé et industrialisable

**Auteur :** Mounir Mokraoui
**Cours :** Construire une API REST sécurisée avec Jakarta EE — TP01 (Samir Miloudi)
**Branche :** `tp3` (construite à partir de `jpa`). `main` = TP Java EE/JDBC, `jpa` = TP JPA/Hibernate : ces deux branches sont restées intactes.

L'application BiblioTech (TP JPA) est transformée en **API REST JSON** : JAX-RS (Jersey) sur Tomcat, DTO, validation, erreurs JSON homogènes, **authentification JAAS + token**, rôles USER/ADMIN, règles métier sécurisées, tests unitaires et d'intégration, logs JSON, documentation OpenAPI et test de charge.

---

## 1. Technologies

| Élément | Version |
|---|---|
| Java / Jakarta EE | 21 / 10 |
| Serveur | Apache Tomcat 10.1.36 |
| JAX-RS | Jersey 3.1.8 (+ HK2, JSON-B Yasson, Bean Validation) |
| Persistance | JPA 3.1 / Hibernate 6.5.2, PostgreSQL 18 (prod), H2 (tests) |
| Sécurité | JAAS (JDK) + jBCrypt 0.4 |
| Tests | JUnit 5, Mockito, AssertJ, REST-Assured 5.5 |
| Industrialisation | Surefire / Failsafe, Logback + logstash-encoder, Swagger (OpenAPI 3), k6 |

---

## 2. Architecture

```
Client HTTP (curl, .http, REST-Assured, k6)
   │  JSON + "Authorization: Bearer <token>"
   ▼
JaasAuthFilter (@Provider)      ← 401 si token absent/invalide ; installe le SecurityContext
   ▼
RolesAllowedDynamicFeature      ← 403 si le rôle manque (@RolesAllowed)
   ▼
Resources JAX-RS (api)          ← HTTP <-> DTO, aucune règle métier
   ▼
Services (service)              ← règles métier, droits (USER/ADMIN), transactions
   ▼
Repositories (persistence)      ← JPQL, pagination
   ▼
Entités JPA (model) ── Hibernate ── PostgreSQL / H2
ExceptionMapper (api.erreurs)   ← toute exception -> réponse JSON (400/401/403/404/409/500)
```

```
src/main/java/com/bibliotech/
├── api/            JerseyConfig, LivreResource, EmpruntResource, AuthResource, JaasAuthFilter,
│                   HelloResource, ParamsResource
├── api/dto/        LivreCreateDTO, LivreUpdateDTO, LivreReadDTO, EmpruntCreateDTO, EmpruntReadDTO, LoginRequest
├── api/erreurs/    ErreurJson + 8 ExceptionMapper
├── security/       UserPrincipal, RolePrincipal, DbLoginModule, TokenLoginModule, TokenStore,
│                   callbacks, JaasSecurityContext, JaasInitializer, PasswordHasher
├── service/        LivreService, EmpruntService, LivreIndisponibleException
├── persistence/    JpaUtil, Tx, LivreRepository, EmpruntRepository, EtudiantRepository, UtilisateurRepository
└── model/          Livre (Builder, @Version), Etudiant, Emprunt, Utilisateur
src/main/resources/ jaas.conf, logback.xml, META-INF/persistence.xml (PostgreSQL)
src/test/resources/ META-INF/persistence.xml (H2 : bibliotechTestPU)
sql/                schema.sql, securite.sql
loadtest/livres.js  test de charge k6
bibliotech-api.http requêtes de test (200, 201, 204, 400, 404, 409)
docs/               captures, sorties curl, logs, résultats Maven / k6, openapi.json
```

---

## 3. Installation et lancement

1. **Base** : dans pgAdmin, sur la base `bibliotech`, exécuter `sql/schema.sql` puis `sql/securite.sql`.
2. **Identifiants** : variables d'environnement `DB_URL`, `DB_USER`, `DB_PASSWORD` (Tomcat → Open launch configuration → Environment). Aucun mot de passe dans le code.
3. **Déploiement** : projet Maven dans Eclipse, vérifier *Properties → Deployment Assembly* (`Maven Dependencies → WEB-INF/lib`), Tomcat 10.1 → Start.
4. **Comptes de démonstration** (mot de passe `secret`) :

| login | rôles | étudiant lié |
|---|---|---|
| admin | ADMIN, USER | aucun (bibliothécaire) |
| alice | USER | Alice Martin (ET123456) |
| bob | USER | Bob Durand (ET234567) |

5. **Utilisation** :
```
curl -X POST http://localhost:8080/bibliotech/api/login -H "Content-Type: application/json" -d "{\"login\":\"alice\",\"password\":\"secret\"}"
curl http://localhost:8080/bibliotech/api/livres -H "Authorization: Bearer <token>"
```
Toutes les requêtes sont prêtes dans `bibliotech-api.http`.

6. **Tests** : `mvn test` (unitaires) ou `mvn verify` (unitaires + intégration). Aucune base externe nécessaire.

---

## 4. Endpoints

| Méthode | URL | Rôle | Réponses |
|---|---|---|---|
| POST | `/api/login` | public | 200 + token, 400, 401 |
| GET | `/api/livres?q=&page=&size=` | USER | 200 (paginé, size ≤ 100) |
| GET | `/api/livres/{id}` | USER | 200, 404 |
| POST | `/api/livres` | ADMIN | 201 + `Location`, 400, 403 |
| PUT | `/api/livres/{id}` | ADMIN | 200, 400, 403, 404, 409 |
| DELETE | `/api/livres/{id}` | ADMIN | 204, 403, 404 |
| GET | `/api/emprunts` | USER (les siens) / ADMIN (tous) | 200 |
| GET | `/api/emprunts/{id}` | propriétaire ou ADMIN | 200, 403, 404 |
| POST | `/api/emprunts` | USER (pour lui-même) / ADMIN | 201 + `Location`, 403, 404, 409 |
| POST | `/api/emprunts/{id}/retour` | propriétaire ou ADMIN | 200, 403, 404, 409 |
| GET | `/api/openapi.json` | public | documentation OpenAPI 3 |

Format d'erreur unique : `{"status":409,"error":"Conflict","message":"...","violations":[...],"timestamp":"..."}`. La stack trace n'est **jamais** envoyée au client (journalisée côté serveur avec un identifiant d'erreur).

---

## 5. Flux d'authentification (JAAS + token)

```
1. POST /api/login {login, password}
      AuthResource -> LoginContext("BiblioTechLogin", SimpleCallbackHandler)
      -> DbLoginModule : charge l'Utilisateur, vérifie actif + BCrypt
      -> commit() : Subject <- UserPrincipal(login, userId, etudiantId) + RolePrincipal(s)
      -> TokenStore.issue(subject) : 32 octets SecureRandom, valable 1 h
   <- 200 {"token":"...","expiresIn":3600,"user":"alice","roles":["USER"]}

2. Chaque requête : Authorization: Bearer <token>
      JaasAuthFilter -> LoginContext("BiblioTechToken", TokenCallbackHandler)
      -> TokenLoginModule : TokenStore.valider(token) -> userId, recharge l'utilisateur en base
         (compte toujours actif ? rôles à jour ?) -> Subject peuplé
      -> JaasSecurityContext (adaptateur Subject JAAS -> SecurityContext JAX-RS)
      -> @RolesAllowed (403) -> Resource -> Service (vérifie le propriétaire)
```

- Sans token → **401 "missing token"** ; token inconnu/expiré → **401 "invalid token"** (+ `WWW-Authenticate: Bearer`).
- Seules routes publiques : `POST /api/login` et `GET /api/openapi.json|yaml`, par **égalité stricte** du chemin.
- Preuve du chargement JAAS au démarrage : `docs/jaas-boot.txt`. Tests curl : `docs/curl-exercice6.txt`.

---

## 6. Choix de conception

### Jersey plutôt que RESTEasy
Jersey est l'implémentation de référence de JAX-RS et fonctionne sur Tomcat avec 3 dépendances (`jersey-container-servlet`, `jersey-hk2`, `jersey-media-json-binding`). Il apporte `RolesAllowedDynamicFeature`, l'intégration Bean Validation et un conteneur HTTP du JDK réutilisé pour les tests REST. RESTEasy est surtout intéressant sur WildFly, où il est déjà intégré ; sur Tomcat, Jersey est le choix le plus direct.

### `Utilisateur` séparé d'`Etudiant`
`Etudiant` est une entité **métier** (numéro, nom, emprunts) ; `Utilisateur` porte l'**authentification** (login, hash BCrypt, rôles, actif). Les séparer permet :
- d'avoir des comptes sans étudiant (le bibliothécaire ADMIN : `etudiant_id = NULL`) ;
- de ne jamais exposer le hash avec les données métier ;
- de faire évoluer la sécurité (SSO, désactivation, rôles) sans toucher au métier.
Lien `@OneToOne` optionnel et `UNIQUE` : un étudiant a au plus un compte.

### Pattern Builder pour `Livre`
`Livre.builder().titre("Clean Code").auteur("Martin").anneePublication(2008).exemplairesTotal(3).build()` remplace `new Livre("Clean Code", "Martin", 2008, 3)` où deux `int` se suivent et peuvent être inversés sans erreur de compilation. Le Builder nomme chaque valeur, donne une valeur par défaut (`exemplairesTotal = 1`) et centralise la règle « un livre neuf a tous ses exemplaires disponibles » dans `build()`.
Alternatives écartées : **constructeur télescopique** (illisible), **setters** (objet modifiable et à moitié construit), **méthode de fabrique statique** (pratique pour 1 ou 2 paramètres, pas pour 4), **Lombok `@Builder`** (même résultat mais dépendance et génération de code cachée).

### DTO + ExceptionMapper + couche Service
Les entités ne sortent jamais de l'API (DTO `record`). Toutes les erreurs passent par un `ExceptionMapper` (format JSON unique). Les règles de droits sont dans les services (voir 6.1).

---

## 7. Réponses aux questions

**1.1 — Comment Tomcat trouve `JerseyConfig` ?**
Au démarrage, Tomcat appelle les `ServletContainerInitializer` présents dans les JAR. Celui de `jersey-container-servlet` repère les sous-classes d'`Application` (`ResourceConfig`) annotées `@ApplicationPath("/api")` et enregistre la servlet Jersey sur `/api/*`. Sans `@ApplicationPath`, aucune servlet n'est créée : toutes les URL de l'API répondent 404, sauf à déclarer la servlet à la main dans `web.xml`.

**1.2 — Pourquoi `jersey-hk2` ?**
Jersey a besoin d'un moteur d'injection de dépendances pour créer les ressources et injecter `@Context` / `@Inject` ; il n'en embarque pas : HK2 est ce moteur (`JerseyConfig` y déclare `LivreService` et `EmpruntService`). Dans Quarkus c'est CDI (ArC), dans Spring Boot le conteneur Spring : rien à ajouter.

**2.1 — Pourquoi des DTO ?**
1. **Sécurité** : on contrôle exactement ce qui sort (pas de champ sensible exposé par accident) et ce qui entre (pas de *mass assignment* sur `id`, `version`, `exemplairesDisponibles`).
2. **Lazy loading** : sérialiser une entité déclenche ses relations LAZY hors transaction (`LazyInitializationException`), des cycles (TP JPA 7.3) ou des n+1. Les DTO sont construits à partir d'entités chargées avec `JOIN FETCH`.
3. **Découplage** : le schéma de la base peut évoluer sans casser le contrat JSON des clients.

**2.2 — PUT vs PATCH et idempotence**
PUT remplace la ressource entière : l'envoyer deux fois donne le même état final, il est **idempotent**. PATCH applique une modification partielle qui ne l'est pas forcément (« +1 exemplaire » envoyé deux fois donne +2). Un client ou un proxy peut donc rejouer un PUT sans risque après un timeout, pas un PATCH ni un POST.

**2.3 — Pourquoi 201 + `Location` ?**
201 dit « une ressource a été créée » et `Location` donne son URL : le client peut la relire sans deviner l'adresse. Répondre 200 partout casse le contrat HTTP : les clients, caches et outils ne distinguent plus une création d'une lecture.

**3.1 — Bean Validation peut-elle vérifier que `livreId` existe ?**
Non : elle valide la **forme** (non nul, bornes, taille) sans accès à la base. L'existence se vérifie dans le **Service**, dans la même transaction que l'emprunt (le livre ne peut pas disparaître entre la vérification et l'utilisation), avec un 404 si absent. La Resource ne doit pas porter de règle métier ; le Repository ne fait qu'accéder aux données.

**4.1 — 401 ou 403 ?**
**401 Unauthorized** = « je ne sais pas qui tu es » (token absent, invalide, expiré) : le client doit se (ré)authentifier. **403 Forbidden** = « je sais qui tu es, mais tu n'as pas le droit » (alice qui crée un livre) : se reconnecter ne changera rien, le client affiche « accès refusé ».

**5.1 — Un `TokenStore` en mémoire est-il stateless ?**
Pas totalement : il n'y a pas de session HTTP, mais le serveur garde la table des tokens.
- **Scalabilité** : avec plusieurs instances derrière un load-balancer, un token émis par A est inconnu de B (401). Il faut des sessions collantes ou un stockage partagé (Redis, base).
- **Révocation** : point fort ; retirer le token de la table le rend invalide immédiatement. Un JWT signé, réellement stateless, ne se révoque pas avant expiration sans liste noire… qui réintroduit un état.
- **Simplicité** : une `ConcurrentHashMap`, mais les tokens sont perdus au redémarrage.
Choix adapté à une instance unique ; en production : JWT signé à courte durée ou store partagé.

**5.2 — Subject, Principal, SecurityContext**
- **Principal** = une identité (un nom ou un rôle) : `UserPrincipal` et `RolePrincipal` sont **mon code**, implémentant `java.security.Principal` (JDK).
- **Subject** = la personne authentifiée, qui regroupe ses Principals : objet **standard JAAS**, rempli par mes LoginModules.
- **SecurityContext** = la vue **standard JAX-RS** de l'utilisateur courant (`getUserPrincipal()`, `isUserInRole()`), utilisée par `@RolesAllowed`. `JaasSecurityContext` (**mon code**) adapte le Subject JAAS en SecurityContext.

**6.1 — Pourquoi la règle « USER = pour lui-même » est-elle dans le Service ?**
C'est une règle métier : elle doit s'appliquer quel que soit le point d'entrée (REST, batch, autre ressource, tests). Dans la Resource, elle serait dupliquée et contournable par tout code appelant le service directement. Dans le service, elle est testable unitairement sans HTTP.

**6.2 — Le *lost update* sans `@Version`**
Livre à 1 disponible, deux retours simultanés : T1 lit 1, T2 lit 1 ; T1 écrit 2 et valide ; T2 écrit 2 et valide → **2 au lieu de 3**, une mise à jour est perdue. Avec `@Version`, l'UPDATE devient `... WHERE id = ? AND version = 5` et incrémente la version : celui de T2 ne touche aucune ligne → `OptimisticLockException` → **409 Conflict**, le client réessaie. (L'emprunt garde un verrou pessimiste : sur le dernier exemplaire, il vaut mieux faire attendre que faire échouer.)

**6.3 — `@RolesAllowed` suffit-il ?**
Il protège l'entrée REST, mais une nouvelle ressource, un batch ou une annotation oubliée exposerait le service. **Défense en profondeur** : `@RolesAllowed("ADMIN")` refuse tôt (403), et `LivreService` revérifie `estAdmin` avant toute écriture. Une seule erreur ne suffit plus à ouvrir une faille.

**8.1 — Pourquoi REST-Assured plutôt qu'appeler `LivreResource.create(...)` ?**
L'appel direct ne teste que le corps de la méthode et contourne tout ce que JAX-RS fait autour. REST-Assured envoie une vraie requête HTTP et vérifie en plus :
1. **la sécurité** : filtre JAAS (401) et `@RolesAllowed` (403) ; en appel direct, alice pourrait créer un livre ;
2. **la sérialisation et la validation** : JSON ↔ DTO par JSON-B, `@Valid` → 400 avec `violations`, et les `ExceptionMapper` ;
3. **le contrat HTTP** : route, verbe, code (201 et non 200), en-têtes (`Location`, `WWW-Authenticate`), `Content-Type`.
Ces tests restent valables si l'implémentation interne est refactorée.

**9.1 — Pourquoi séparer Surefire (`*Test`) et Failsafe (`*IT`) ?**
Les tests unitaires sont rapides et sans environnement (21 tests, ~4 s) : on les lance à chaque modification (`mvn test`). Les tests d'intégration ont besoin d'une base, d'un serveur, de ports, et sont plus lents (19 tests, ~29 s) : on les lance avec `mvn verify` (CI). Failsafe s'exécute **après le `package`**, ne s'arrête pas au premier échec (phase `post-integration-test` pour arrêter proprement l'environnement) et ne fait échouer le build qu'à `verify`.
**Risques à tout lancer dans `mvn test`** : boucle de développement lente (on finit par `-DskipTests`), build cassé par des tests instables (réseau, port occupé, base indisponible) sans vrai bug, IT exécutés avant que l'artefact existe, ressources laissées ouvertes après un échec.
Résultat : `docs/maven-verify.txt` (Surefire 21/21, Failsafe 19/19, `BUILD SUCCESS`).

### Bonus

**B.1 — `if (ctx.getUriInfo().getPath().startsWith("login")) return;`**
**Incorrect.** `startsWith` exempte tout chemin commençant par « login », quel que soit le verbe : un futur `/api/login-history`, `/api/loginAdmin/users` ou `/api/logins/export` serait accessible **sans token**. Une route ajoutée plus tard hérite silencieusement de l'exemption.
**Correctif appliqué** : égalité stricte sur le chemin normalisé **et** la méthode :
```java
String chemin = ctx.getUriInfo().getPath().replaceAll("^/+", "").replaceAll("/+$", "");
return HttpMethod.POST.equals(ctx.getMethod()) && "login".equals(chemin);
```
(liste blanche explicite ; même principe pour `openapi.json`).

**B.2 — `log.info("Auth header for {}: {}", path, auth);`**
Cette ligne écrit le **token Bearer en clair** dans des logs partagés par plusieurs équipes : quiconque lit ELK/Loki peut le copier et **usurper l'utilisateur** pendant sa durée de vie (1 h), y compris un ADMIN. Les logs sont aussi conservés longtemps, sauvegardés et exportés : le secret se diffuse hors de tout contrôle. Pour un en-tête `Basic`, ce serait le **mot de passe** lui-même.
**RGPD** : le token est une donnée permettant d'agir au nom d'une personne identifiée ; le logger associé au chemin et à l'horodatage constitue un traitement de données personnelles non nécessaire (minimisation, art. 5), insuffisamment sécurisé (art. 32), accessible à des personnes non habilitées ; une fuite serait une violation de données à notifier (art. 33).
**Correctif** : ne jamais logger de secrets ; logger le login et le résultat (`LOGIN_OK` / `LOGIN_KO`), comme le fait `AuthResource` (`docs/logs-json.txt`).

---

## 8. Tests et industrialisation

| Exercice | Livrable | Preuve |
|---|---|---|
| 7 — Repository (H2) | `LivreRepositoryIT` (pagination 25 → 10/10/5), `JeuDeDonneesIT`, `DonneesDeTest` | `docs/maven-verify.txt` |
| 8 — API REST | `ApiRestIT` : 10 tests (201, 400, 401, 403, 409) sur un serveur HTTP du JDK | `docs/maven-verify.txt` |
| 9.1 — Surefire / Failsafe | `pom.xml` | 21 unitaires + 19 intégration, `BUILD SUCCESS` |
| 9.2 — Logs JSON | `logback.xml`, champs `login`, `evenement`, `idErreur` | `docs/logs-json.txt` |
| 9.3 — Charge k6 | `loadtest/livres.js` | `docs/k6-resultats.txt` |
| 9.4 — OpenAPI 3 | `GET /api/openapi.json` | `docs/openapi.json` |

**Test de charge** — `GET /api/livres` authentifié, 100 req/s pendant 30 s (k6, local) :

| p50 | p95 | p99 | erreurs |
|---|---|---|---|
| 3,53 ms | 7,95 ms | 16,75 ms | 0 % (3001/3001) |

Le `max` de 11 s correspond à la première requête (login du `setup()`) qui a déclenché le démarrage d'Hibernate juste après le redémarrage de Tomcat ; c'est pourquoi on raisonne en percentiles et non en moyenne.

---

## 9. Problèmes rencontrés et solutions

| Problème | Cause | Solution |
|---|---|---|
| Branche de travail basée sur `main` (TP1) au lieu de `jpa` | GitHub Desktop propose `main` par défaut à la création d'une branche | Nouvelle branche `tp3` créée explicitement depuis `jpa` |
| `ClassNotFoundException` (`org.slf4j.Logger`…) au démarrage de Tomcat | après chaque *Maven → Update Project*, Eclipse retire `Maven Dependencies` du Deployment Assembly | ré-ajout via *Properties → Deployment Assembly* ; vérification après chaque modification du `pom.xml` |
| « Publishing failed » | JAR verrouillés par Tomcat en marche et la synchronisation OneDrive | arrêter Tomcat avant *Update Project*, pause OneDrive, *Clean* |
| Erreur 500 si `q` est absent dans `/api/params/query` (code du sujet) | `Map.of` refuse les valeurs `null` | `@DefaultValue("")` |
| `@Valid` ignoré | Jersey n'active Bean Validation qu'avec `jersey-bean-validation` | dépendance ajoutée |
| Erreurs en pages HTML Tomcat avec stack trace (500 sur double retour) | aucune gestion centralisée des exceptions | 8 `ExceptionMapper`, format JSON unique, stack trace seulement dans les logs |
| `@Inject LivreService` non résolu | HK2 ne connaît pas les classes non déclarées | `AbstractBinder` dans `JerseyConfig` |
| JSON mal formé → 500 | Jersey emballe la `JsonbException` | `ErreurInterneMapper` parcourt la chaîne des causes → 400 |
| `@RolesAllowed` sans effet | annotation ignorée sans `RolesAllowedDynamicFeature` | enregistrée dans `JerseyConfig` |
| Tokens invalides après redémarrage | `TokenStore` en mémoire | comportement attendu (question 5.1) : se reconnecter |
| Violation de clé étrangère en vidant la base de test | `em.remove()` est différé au commit alors qu'un `DELETE` JPQL part immédiatement | `em.flush()` entre la suppression des utilisateurs et celle des étudiants |
| `JpaUtil` lié à PostgreSQL et aux variables d'environnement | factory créée en dur sur `bibliotechPU` | propriété système `bibliotech.persistence.unit` → `bibliotechTestPU` (H2) dans les tests |
| Tests REST en 404 | le conteneur HTTP du JDK applique déjà `@ApplicationPath("/api")` → `/api/api/...` | serveur de test démarré à la racine `/` |
| Alerte du pare-feu Windows pendant `mvn verify` | le serveur HTTP des tests d'intégration ouvre un port | accès réseau refusé : inutile, les tests n'utilisent que `localhost` |
| Logs de nos classes hors du format JSON | `java.util.logging` ne passe pas par Logback | migration vers SLF4J (`LoggerFactory`) + champs structurés `kv(...)` |

---

## 10. Livrables

- Code : branche `tp3` de ce dépôt
- SQL : `sql/schema.sql`, `sql/securite.sql` (tables `utilisateur`, `utilisateur_role`, 1 admin + 2 étudiants, colonne `version`)
- JAAS : `src/main/resources/jaas.conf`, `DbLoginModule`, `TokenLoginModule`, `UserPrincipal`, `RolePrincipal`, `POST /api/login`, `JaasAuthFilter`
- Tests : `src/test/java` (unitaires `*Test`, intégration `*IT`)
- Requêtes : `bibliotech-api.http`
- Preuves : dossier `docs/`