# BiblioTech — Modernisation JPA / Hibernate

**Auteur :** Mounir Mokraoui
**Cours :** Introduction à JPA et Hibernate — TP01 (Samir Miloudi)
**Branche :** `jpa`. La branche `main` contient la version JDBC d'origine (TP Java EE), laissée intacte.

Ce TP remplace la couche d'accès aux données JDBC (DAO + SQL écrit à la main) de BiblioTech
par **JPA 3.1 / Hibernate 6**, ajoute une **couche Service** (transactions et règles métier),
la **validation Bean Validation**, des **tests unitaires**, et traite trois problèmes classiques
de JPA : `LazyInitializationException`, le problème **n+1** et le **cycle JSON**.

---

## 1. Technologies

| Élément | Version |
|---|---|
| Java | 21 |
| Jakarta EE (Servlet / JSP / JSTL) | 10 |
| Serveur | Apache Tomcat 10.1.36 |
| JPA / Hibernate ORM | 3.1 / 6.5.2.Final |
| Bean Validation / Hibernate Validator | 3.0 / 8.0.1.Final |
| JSON-B (Yasson) | 3.0.4 |
| Base de données | PostgreSQL 18 |
| Tests | JUnit 5, Mockito 5, AssertJ |
| Build | Maven (WAR) |

---

## 2. Architecture

```
Navigateur
   │  HTTP
   ▼
Servlet (web)            ← lit la requête, appelle le Service, choisit la JSP (pattern PRG)
   │
   ▼
Service (service)        ← règles métier + transactions (Tx.inTransaction)
   │
   ▼
Repository (persistence) ← JPQL, EntityManager
   │
   ▼
Entités JPA (model)      ← Livre, Etudiant, Emprunt
   │  Hibernate
   ▼
PostgreSQL
```

```
src/main/java/com/bibliotech/
├── model/        Livre, Etudiant, Emprunt (entités), StatutEmprunt, PenaliteCalculator, ValidationException
├── persistence/  JpaUtil, Tx, JpaRepository, LivreRepository, EtudiantRepository, EmpruntRepository
├── service/      LivreService, EmpruntService, LivreIndisponibleException
├── web/          LivreServlet, EmpruntServlet, HealthServlet, DiagnosticServlet
└── dao/          DatabaseConnection (conservée uniquement pour HealthServlet)
src/main/resources/META-INF/persistence.xml
src/main/webapp/WEB-INF/livres/, WEB-INF/emprunts/   (JSP)
src/test/java/    PartieATest, LivreServiceTest, CycleJsonTest
docs/             captures d'écran et logs
sql/schema.sql    création des tables et données de test
```

---

## 3. Installation et lancement

### 3.1 Base de données
1. Créer la base `bibliotech` dans PostgreSQL (pgAdmin).
2. Exécuter `sql/schema.sql`.

### 3.2 Identifiants : variables d'environnement uniquement
**Aucun mot de passe n'est écrit dans le code ni dans `persistence.xml`.**
`JpaUtil` lit trois variables d'environnement et les transmet à Hibernate au démarrage :

| Variable | Exemple |
|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/bibliotech` |
| `DB_USER` | `postgres` |
| `DB_PASSWORD` | *(votre mot de passe)* |

Dans Eclipse : **Servers → double-clic sur Tomcat → Open launch configuration → onglet Environment**.
Les mêmes variables sont à ajouter dans les configurations d'exécution JUnit si besoin.

### 3.3 Déploiement
1. Importer le projet Maven dans Eclipse (Enterprise Java and Web Developers).
2. Vérifier **Properties → Deployment Assembly** : la ligne `Maven Dependencies → WEB-INF/lib` doit être présente.
3. Ajouter le projet à Tomcat 10.1, puis **Start**.
4. Ouvrir `http://localhost:8080/bibliotech/livres`.

### 3.4 Tests
Clic droit sur `src/test/java` → **Run As → JUnit Test** (ou `mvn test`).
Résultat : **18 tests, 18 réussis**.

---

## 4. Ce qui a changé par rapport à la version JDBC

| JDBC (branche `main`) | JPA (branche `jpa`) |
|---|---|
| `DatabaseConnection` + `DriverManager` | `EntityManagerFactory` unique (`JpaUtil`) |
| SQL écrit à la main dans les DAO | JPQL dans les Repository, SQL généré par Hibernate |
| `ResultSet` → objets, à la main | mapping automatique par annotations (`@Entity`, `@Column`…) |
| `commit` / `rollback` dans chaque DAO | helper `Tx.inTransaction(...)` dans la couche Service |
| `SELECT … FOR UPDATE` à la main | `LockModeType.PESSIMISTIC_WRITE` |
| `UPDATE` explicite | *dirty checking* : Hibernate détecte les modifications au commit |
| contrôles `if` dans la Servlet | Bean Validation (`@NotBlank`, `@Min`…) + `LivreService.valider` |
| `EmpruntDetail` (DTO de jointure) | navigation `emprunt.getLivre().getTitre()` avec `JOIN FETCH` |

Fichiers supprimés : `LivreDAO`, `EmpruntDAO`, `GenericDAO`, `DAOException`, `TestConnexion`,
`EmpruntDetail`, `RaceConditionTest`.

---

## 5. Réponses aux questions

### EntityManagerFactory et EntityManager
L'`EntityManagerFactory` est **coûteuse** à créer : elle lit `persistence.xml`, analyse toutes les
entités, vérifie le schéma et ouvre le pool de connexions. On en crée donc **une seule** pour
toute l'application (`JpaUtil`). L'`EntityManager`, lui, est **léger et non thread-safe** :
on en ouvre un **par requête / par transaction**, puis on le ferme (try-with-resources).

### `hbm2ddl.auto = validate`
Hibernate **compare** les entités au schéma existant au démarrage et refuse de démarrer
s'il y a une différence. Il ne modifie jamais la base. `create` ou `update` sont pratiques en
développement mais dangereux en production : ils peuvent supprimer ou altérer des données.

### `persist` ou `merge`
`persist` rend une **nouvelle** entité gérée et produit un `INSERT`. `merge` copie l'état d'un
objet **détaché** (déjà en base) dans une entité gérée et produit un `UPDATE`.
`LivreRepository.save` choisit selon que l'`id` est `null` ou non.

### Dirty checking
Dans `LivreService.modifier`, on charge le livre **dans** la transaction et on appelle les
setters. Au commit, Hibernate compare l'objet à son état initial et génère lui-même l'`UPDATE` :
aucun appel à `save` n'est nécessaire.

### Côté propriétaire de la relation (`mappedBy`)
`Emprunt.livre` (`@ManyToOne` + `@JoinColumn(name = "livre_id")`) est le **côté propriétaire** :
c'est lui qui contient la clé étrangère. `Livre.emprunts` (`@OneToMany(mappedBy = "livre")`)
est le côté **inverse** : il sert seulement à naviguer et n'écrit rien en base.

### LAZY ou EAGER
Toutes les relations sont en `LAZY` : les données liées ne sont chargées que si on les
utilise. `EAGER` chargerait tout à chaque fois, même quand ce n'est pas utile. Quand on sait
qu'on va avoir besoin des données liées, on les charge explicitement avec `JOIN FETCH`
(c'est le cas dans `EmpruntRepository`).

### Concurrence : verrou pessimiste
Deux étudiants qui empruntent le dernier exemplaire en même temps : sans verrou, les deux
lisent « 1 disponible » et les deux réussissent. `EmpruntService.enregistrerEmprunt` charge le
livre avec `LockModeType.PESSIMISTIC_WRITE`. PostgreSQL génère `SELECT … FOR NO KEY UPDATE` :
la deuxième transaction **attend** la fin de la première, relit `0 disponible` et est refusée
(`LivreIndisponibleException`). Logs : [`docs/logs-emprunter.txt`](docs/logs-emprunter.txt).

### Bean Validation
Les contraintes sont écrites **une seule fois**, sur l'entité (`@NotBlank`, `@Min`, `@Pattern`,
`@Email`). `LivreService.valider` les vérifie, y ajoute la règle « disponibles ≤ total » et lève
une `ValidationException` avec un message par champ, affiché sous le champ dans le formulaire.

### Tests unitaires avec Mockito
`LivreServiceTest` remplace le `LivreRepository` par un **mock** : on teste la logique du service
(par exemple « un livre neuf a tous ses exemplaires disponibles ») **sans base de données**,
donc rapidement et de façon reproductible.

---

## 6. Exercice 7 — Trois pièges classiques de JPA

### 7.1 `LazyInitializationException`
`DiagnosticServlet` charge un livre, **ferme l'EntityManager**, puis lit `livre.getEmprunts()`.
La collection est LAZY et il n'y a plus de session pour la charger, donc on obtient :
`could not initialize proxy - no Session`.

| URL | Résultat | Explication |
|---|---|---|
| `/diagnostic/lazy` | ❌ exception | collection LAZY lue après fermeture |
| `/diagnostic/lazy-join-fetch` | ✅ 1 requête | `JOIN FETCH` charge livre + emprunts ensemble |
| `/diagnostic/lazy-osiv` | ✅ 2 requêtes | EntityManager gardé ouvert pendant toute la requête |

**Solution retenue : `JOIN FETCH`** (ou un DTO). *Open Session In View* fonctionne, mais c'est un
**anti-pattern** : la connexion reste occupée pendant le rendu de la JSP, et des requêtes
cachées peuvent partir depuis la vue (ce qui provoque des n+1 invisibles).

### 7.2 Le problème n+1
Colonne **« Emprunts en cours »** dans le catalogue.

| Version | URL | Requêtes SQL (6 livres) |
|---|---|---|
| Naïve | `/livres?naif=true` | **7** : 1 `select … from livre` + 6 `select … from emprunt where livre_id=?` |
| Corrigée | `/livres` | **2** : la liste + 1 seule requête `LEFT JOIN … GROUP BY` |

Avec 1 000 livres, la version naïve ferait 1 001 requêtes ; la version corrigée en fait toujours 2.

```sql
select l1_0.id, count(e1_0.id)
from livre l1_0
left join emprunt e1_0 on l1_0.id = e1_0.livre_id and e1_0.date_retour_effective is null
group by l1_0.id
```

**Pourquoi `GROUP BY` plutôt que `JOIN FETCH` ?** On veut seulement un **nombre**. `JOIN FETCH`
chargerait tous les emprunts (historique compris) sous forme d'objets Java pour les compter
ensuite. `GROUP BY` laisse la base compter et ne renvoie que des nombres : moins de mémoire,
moins de données transférées, et la pagination reste possible. Le `LEFT JOIN` avec la condition
dans le `ON` garde les livres sans emprunt en cours (affichés avec 0).

### 7.3 Cycle de sérialisation JSON
`Livre → emprunts → Emprunt → livre → emprunts → …` : sérialiser un livre en JSON boucle à
l'infini (Yasson : `Generating incomplete JSON` / référence récursive). `CycleJsonTest` le montre :
sans correction, le test échoue sur `jsonb.toJson(livre)`.

**Correction :** `@JsonbTransient` sur `Livre.emprunts` (champ et getter). Le JSON devient :
```json
{"anneePublication":2008,"auteur":"Robert C. Martin","exemplairesDisponibles":3,"exemplairesTotal":3,"titre":"Clean Code"}
```
Équivalents avec Jackson : `@JsonIgnore`, ou `@JsonManagedReference` / `@JsonBackReference`.
**En pratique, la meilleure solution est de ne pas exposer les entités** dans une API mais des
**DTO** dédiés. Cela évite aussi les `LazyInitializationException` pendant la sérialisation.

---

## 7. Captures d'écran

| Fichier | Contenu |
|---|---|
| `docs/logs-emprunter.txt` | SQL généré pour un emprunt (verrou `for no key update`, insert, update) |
| `docs/catalogue.png` | catalogue des livres |
| `docs/formulaire.png` | formulaire d'ajout / modification |
| `docs/emprunt-9.png`, `docs/emprunt-10.png` | emprunts enregistrés |
| `docs/emprunts.png` | liste des emprunts en cours |
| `docs/catalogue-n+1-naif.png` | 7.2 — catalogue, version naïve (7 requêtes) |
| `docs/catalogue-n+1-corrige.png` | 7.2 — catalogue, version corrigée (2 requêtes) |
| `docs/cycle-json-apres.png` | 7.3 — test vert après `@JsonbTransient` |

![Catalogue corrigé](docs/catalogue-n+1-corrige.png)

---

## 8. Problèmes rencontrés et solutions

| Problème | Cause | Solution |
|---|---|---|
| `ClassNotFoundException: jakarta.persistence…` sur Tomcat | le sujet met `jakarta.persistence-api` en `provided`, mais Tomcat n'est pas un serveur Jakarta EE complet et ne fournit pas JPA | dépendance en scope `compile` |
| `${env.DB_URL}` non remplacé | Hibernate ne résout pas les variables d'environnement dans `persistence.xml` | `JpaUtil` lit `System.getenv` et passe les propriétés à `createEntityManagerFactory` |
| `ClassNotFoundException: jakarta.validation.Validation` | Eclipse a retiré `Maven Dependencies` du Deployment Assembly après un *Maven → Update Project* | ré-ajout via Properties → Deployment Assembly |
| `JsonbException: org.eclipse.yasson.JsonBindingProvider not found` au démarrage d'Hibernate | Hibernate 6 cherche une implémentation JSON-B, que Tomcat ne fournit pas | ajout de `org.eclipse:yasson` |
| « Publishing failed… could not delete » | fichiers du workspace verrouillés par la synchronisation OneDrive | arrêt de Tomcat, pause de OneDrive, *Clean*, redémarrage |
| Avertissement Mockito « self-attaching » | Mockito s'attache dynamiquement à la JVM | sans conséquence sur les tests |
| Test `EmpruntServiceTest` du sujet | il mocke les repositories, alors que `EmpruntService` utilise directement l'`EntityManager` (verrou pessimiste) | tests du service faits sur `LivreService` ; `EmpruntService` vérifié par les logs SQL |