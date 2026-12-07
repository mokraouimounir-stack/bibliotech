# BiblioTech — TP 01 Jakarta EE

Application web de gestion de la bibliothèque universitaire : catalogue de livres, emprunts, retours et retards.

**Auteur :** Mounir Mokraoui
**Dépôt :** https://github.com/mokraouimounir-stack/bibliotech

---

## Stack technique

| Brique | Version |
|---|---|
| Java | 21 |
| Jakarta EE | 10 (Web Profile) |
| Tomcat | 10.1 |
| PostgreSQL | 18 (14+ requis) |
| Maven | 3.9+ |
| JSTL | 3.0 (aucune scriptlet `<% %>`) |
| JUnit | 5 |

---

## Structure du projet

```
bibliotech/
├── pom.xml
├── README.md
├── sql/
│   └── schema.sql                 # tables + 5 livres, 3 étudiants, 3 emprunts de démo
├── docs/                          # captures d'écran
└── src/
    ├── main/java/com/bibliotech/
    │   ├── model/                 # Partie A
    │   │   ├── Livre.java                 (record + validation)
    │   │   ├── Etudiant.java              (record + validation)
    │   │   ├── Emprunt.java               (record + validation)
    │   │   ├── StatutEmprunt.java         (sealed interface : EnCours, Rendu, EnRetard)
    │   │   ├── PenaliteCalculator.java    (switch à pattern matching)
    │   │   ├── ValidationException.java   (IllegalArgumentException + erreurs par champ)
    │   │   └── EmpruntDetail.java         (emprunt + titre + nom, pour l'affichage)
    │   ├── dao/                   # Partie C
    │   │   ├── DatabaseConnection.java    (connexion via variables d'environnement)
    │   │   ├── GenericDAO.java
    │   │   ├── LivreDAO.java
    │   │   ├── EmpruntDAO.java            (transactions emprunter / rendre)
    │   │   ├── DAOException.java
    │   │   ├── LivreIndisponibleException.java
    │   │   └── TestConnexion.java         (petit main de démonstration)
    │   └── web/                   # Partie B
    │       ├── HealthServlet.java         (GET /health)
    │       ├── LivreServlet.java          (/livres/*)
    │       └── EmpruntServlet.java        (/emprunts/*)
    ├── main/webapp/WEB-INF/
    │   ├── web.xml
    │   ├── livres/   list.jsp · form.jsp · detail.jsp
    │   └── emprunts/ list.jsp
    └── test/java/com/bibliotech/
        ├── model/PartieATest.java         (11 tests : validation + pénalités)
        └── dao/RaceConditionTest.java     (Bonus 1 : 2 emprunts simultanés)
```

Architecture **MVC** : le navigateur appelle une **Servlet**, qui utilise un **DAO** (JDBC → PostgreSQL), place les **Records** en attributs de requête, puis fait un `forward` vers une **JSP** (JSTL) qui produit le HTML. Aucune ligne de HTML dans les Servlets, aucune ligne de Java dans les JSP.

---

## Lancer le projet

### 1. Base de données
1. Dans pgAdmin : clic droit sur **Databases → Create → Database…** → nom `bibliotech`.
2. Clic droit sur `bibliotech` → **Query Tool** → ouvrir `sql/schema.sql` → **Execute (F5)**.

Avec Docker à la place de pgAdmin :
```bash
docker run --name pg-bibliotech -e POSTGRES_PASSWORD=secret -p 5432:5432 -d postgres:16
docker exec -i pg-bibliotech psql -U postgres -c "CREATE DATABASE bibliotech;"
docker exec -i pg-bibliotech psql -U postgres -d bibliotech < sql/schema.sql
```

### 2. Variables d'environnement
Les identifiants de la base ne sont **jamais** écrits dans le code. Ils sont lus dans 3 variables :

| Variable | Exemple |
|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/bibliotech` |
| `DB_USER` | `postgres` |
| `DB_PASSWORD` | *(votre mot de passe)* |

Dans Eclipse : double-clic sur le serveur Tomcat (onglet *Servers*) → **Open launch configuration** → onglet **Environment**. Même chose pour les tests JUnit qui utilisent la base (*Run Configurations → JUnit → Environment*).

### 3. Compiler et déployer
- **Eclipse** : clic droit sur le projet → **Run As → Run on Server** → Tomcat v10.1.
- **En ligne de commande** :
  ```bash
  mvn clean package          # produit target/bibliotech.war
  ```
  puis copier `target/bibliotech.war` dans le dossier `webapps/` de Tomcat 10.1, en ayant défini les 3 variables d'environnement.

### 4. Adresses
| URL | Rôle |
|---|---|
| http://localhost:8080/bibliotech/health | `OK · PostgreSQL …` si la base répond, `KO` (500) sinon |
| http://localhost:8080/bibliotech/livres | catalogue (+ recherche `?q=`) |
| http://localhost:8080/bibliotech/emprunts | emprunts en cours et retards |

### 5. Tests
- `PartieATest` : validation des Records et calcul des pénalités (sans base de données).
- `RaceConditionTest` : bonus 1 (nécessite la base et les variables d'environnement).

---

## Captures d'écran

**Page d'accueil avec le catalogue**
![Catalogue](docs/catalogue.png)

**Formulaire d'ajout de livre (avec erreurs de validation)**
![Formulaire](docs/formulaire.png)

**Liste des emprunts en cours**
![Emprunts](docs/emprunts.png)

---

## Choix techniques

- **Records immuables + validation dans le constructeur compact.** Un `Livre` invalide ne peut pas exister. `Livre` lève une `ValidationException` (sous-classe d'`IllegalArgumentException`) qui contient **un message par champ**, ce qui permet à la Servlet d'afficher toutes les erreurs sous les bons champs.
- **`Rendu` stocke aussi `joursDeRetard`** (le sujet l'autorise : « si vous avez stocké le retard ») pour pouvoir calculer la pénalité d'un livre rendu en retard.
- **Le statut `EN_RETARD` n'est pas stocké en base** : il dépend de la date du jour. En base, on ne garde que `EN_COURS` ou `RENDU`, et `EmpruntDAO` recalcule `EnCours` / `EnRetard` / `Rendu` à partir des dates à chaque lecture.
- **`${livre.titre()}` dans les JSP** : les Records n'ont pas de getter `getTitre()`, et l'Expression Language de Tomcat 10.1 (EL 5.0) ne lit les propriétés qu'à travers des getters. On appelle donc directement la méthode d'accès du Record.
- **Message de confirmation après redirect** : la Servlet dépose le message en session avant le `302`, la JSP l'affiche une fois puis le supprime (`<c:remove>`).
- **`EmpruntDetail`** : un petit Record qui regroupe l'emprunt, le titre du livre et le nom de l'étudiant (requête avec `JOIN`), pour que la JSP n'ait aucun calcul à faire.

---

## Réponses aux questions

### Q0.1 — Pourquoi `jakarta.jakartaee-web-api` en `provided` ?
Ces classes (`HttpServlet`, `@WebServlet`, etc.) sont **déjà fournies par Tomcat** (`lib/servlet-api.jar`…). On en a besoin pour **compiler**, mais pas dans le WAR : le serveur les **fournit** à l'exécution.

Si on la passait en `compile`, le jar serait copié dans `WEB-INF/lib` :
- les mêmes classes existeraient **deux fois** (dans Tomcat et dans le WAR). Tomcat refuse de charger ce jar, et sur d'autres serveurs cela provoque des conflits de chargement de classes (`ClassCastException`, `LinkageError`) ;
- le WAR serait plus lourd pour rien ;
- `jakartaee-web-api` contient aussi des API que Tomcat n'implémente pas (JPA, CDI, EJB…) : le code compilerait, mais planterait à l'exécution.

### Q0.2 — Pourquoi ne pas mettre les identifiants de la base en dur dans le code ?
- Un dépôt Git garde **tout l'historique** : un mot de passe poussé une fois reste lisible, même après l'avoir supprimé dans un commit suivant. Sur un dépôt public, des robots scannent GitHub en permanence à la recherche de secrets.
- Le même code doit tourner sur plusieurs environnements (mon PC, le serveur de test, la production) avec des identifiants différents, sans être recompilé.

Deux autres moyens de les externaliser :
1. une **DataSource JNDI** déclarée dans le `context.xml` de Tomcat : l'application la récupère par son nom, les identifiants restent dans la configuration du serveur ;
2. un **fichier de configuration externe** (`.properties`), hors du dépôt et listé dans le `.gitignore` ; ou un **gestionnaire de secrets** (HashiCorp Vault, AWS Secrets Manager…).

### QA.1 — Pourquoi un Record est-il immuable ? Quelle conséquence sur la thread-safety ?
Les composants d'un Record sont des champs **`private final`**, initialisés une seule fois par le constructeur, et le Record **n'a pas de setter**. Une fois créé, un `Livre` ne peut plus changer.

Dans une application web, **une seule instance de Servlet** traite toutes les requêtes, chacune dans son propre **thread**. Un objet immuable peut être partagé entre plusieurs threads **sans risque** : aucun thread ne peut le modifier pendant qu'un autre le lit, donc pas de données incohérentes et pas besoin de `synchronized`.

Nuance : l'immuabilité est **superficielle**. Un Record contenant une `List` modifiable reste modifiable de l'intérieur. Il faudrait alors faire une copie défensive (`List.copyOf(...)`).

### QA.2 — Différence entre une sealed interface et une interface classique ?
Une **interface classique** peut être implémentée par n'importe quelle classe, n'importe où, même plus tard dans une autre librairie. Une **sealed interface** donne la **liste fermée** de ses implémentations avec `permits` : ici, uniquement `EnCours`, `Rendu` et `EnRetard`.

Bénéfice : le compilateur **connaît tous les cas possibles**. Dans un `switch` sur `StatutEmprunt`, il vérifie que chaque cas est traité, sans `default`. Pour le développeur, le modèle est explicite, et un oubli devient une erreur de compilation au lieu d'un bug en production.

### QA.3 — Pourquoi le switch est-il exhaustif sans `default` ? Et si on ajoutait `Perdu` ?
Comme `StatutEmprunt` est **sealed**, le compilateur sait qu'il n'existe que 3 sous-types. Le `switch` de `PenaliteCalculator` les couvre tous (avec une garde `when` pour distinguer « rendu à temps » et « rendu en retard »), il est donc **exhaustif** et le `default` est inutile.

Si on ajoutait `record Perdu(LocalDate dateConstat) implements StatutEmprunt {}` (et `Perdu` dans le `permits`), **le projet ne compilerait plus** : *« the switch expression does not cover all possible input values »*. C'est voulu : le compilateur nous oblige à décider quelle pénalité appliquer à un livre perdu, dans tous les `switch` concernés. Avec un `default`, le nouveau cas serait passé **silencieusement** (pénalité à 0 €, par exemple).

### QB.1 — Pourquoi le HTML standard ne supporte-t-il que GET et POST dans les formulaires ?
Les formulaires HTML ont été conçus pour deux usages : **lire** une ressource (GET, comme une recherche) et **envoyer** des données au serveur (POST). L'attribut `method` de `<form>` n'accepte que ces deux valeurs. PUT et DELETE ont été envisagés pour HTML5, puis abandonnés.

Pour faire un PUT ou un DELETE, il faut passer par JavaScript (`fetch`, `XMLHttpRequest`) ou simuler la méthode (champ caché `_method`). C'est pour cela que BiblioTech utilise `POST /livres/{id}` pour modifier et `POST /livres/{id}/delete` pour supprimer. La suppression passe par un formulaire POST, pas par un lien : **un GET ne doit jamais modifier les données**.

### QB.2 — Différence entre `${livre.titre}` et `<c:out value="${livre.titre}" />` ?
- `${…}` écrit directement dans le HTML insère la valeur **telle quelle**, sans échappement.
- `<c:out>` **échappe** les caractères spéciaux HTML : `<` devient `&lt;`, `>` devient `&gt;`, `&` devient `&amp;`, `"` devient `&#034;`, `'` devient `&#039;`.

Exemple avec un livre dont le titre est `<b>Gras</b>` :
- avec `${…}` : le navigateur reçoit `<b>Gras</b>` et affiche **Gras** en gras, car le HTML est interprété ;
- avec `<c:out>` : le navigateur reçoit `&lt;b&gt;Gras&lt;/b&gt;` et affiche littéralement `<b>Gras</b>`.

Avec `<script>…</script>` à la place de `<b>`, la première version **exécute du JavaScript** : c'est la faille XSS (voir bonus 2).

### QB.3 — Que se passe-t-il sans PRG, avec un forward après l'INSERT ?
Après l'ajout, la page de liste s'affiche, mais la barre d'adresse correspond toujours à la requête **POST** qui vient d'insérer le livre. Si l'utilisateur appuie sur **F5**, le navigateur lui propose de **renvoyer le formulaire** ; s'il accepte, le POST repart et le livre est **inséré une deuxième fois**. Le catalogue se remplit de doublons, et même un retour arrière peut redéclencher l'envoi.

Avec le PRG, la Servlet répond par une redirection **302** vers `GET /livres` : F5 ne fait que recharger la liste.

### QC.1 — Pourquoi créer `GenericDAO<T, ID>` dès le premier DAO ?
1. **Cohérence et pas de répétition** : tous les DAO (`LivreDAO`, `EmpruntDAO`, plus tard `EtudiantDAO`) offrent le même contrat (`findAll`, `findById`, `save`, `update`, `delete`). Le code est prévisible et uniforme.
2. **Découplage et testabilité** : le reste de l'application peut dépendre de l'interface plutôt que de la classe JDBC. On peut alors remplacer l'implémentation (un faux DAO en mémoire pour les tests, ou une version JPA plus tard) sans toucher aux Servlets.

### QC.2 — Pourquoi `PreparedStatement` plutôt que `Statement` ?
1. **Sécurité contre l'injection SQL** : les valeurs passent par des paramètres `?` et ne sont jamais collées dans le texte de la requête. Un titre comme `' OR '1'='1` est traité comme du texte, pas comme du SQL.
2. **Performance** : la requête est **précompilée** une fois par la base, puis réexécutée avec d'autres valeurs.

(En plus, les types sont gérés proprement : `setLong`, `setObject(LocalDate)`, `setNull`.)

### QC.3 — Que se passe-t-il sans `setAutoCommit(false)` ?
En mode auto-commit, **chaque requête est validée immédiatement**. Si une exception survient entre l'`UPDATE` du livre et l'`INSERT` de l'emprunt :
- le livre a **perdu un exemplaire disponible** (l'`UPDATE` est déjà validé) ;
- **aucun emprunt** n'a été enregistré ;
- le `rollback()` ne peut plus rien annuler, puisque tout est déjà validé.

La base est **incohérente** : un exemplaire a « disparu », et `exemplaires_disponibles` ne correspond plus au nombre d'emprunts réels. Avec `setAutoCommit(false)`, l'`UPDATE` et l'`INSERT` forment une seule transaction : soit les deux sont validés (`commit`), soit aucun (`rollback`).

---

## Bonus 1 — Race condition sur le dernier exemplaire

### Étape 1 — Reproduction
`RaceConditionTest` lance **deux threads** (Alice et Bob) qui appellent `enregistrerEmprunt` sur *Effective Java* (1 seul exemplaire) au même instant (`ExecutorService` + `CountDownLatch`). Pour rendre la démonstration reproductible, le test ralentit l'emprunt de 500 ms entre la vérification du stock et l'`UPDATE` (méthode `apresVerificationStock()`, qui ne fait rien en temps normal).

Résultat **avant correction** : `Emprunts réussis : 2 | stock final : -1`, test rouge.

![Bonus 1 avant](docs/bonus1-avant.png)

### Étape 2 — Diagnostic
1. Alice exécute `SELECT exemplaires_disponibles` et lit **1**.
2. Bob exécute le même `SELECT` au même moment et lit **1** aussi : Alice n'a encore rien modifié.
3. Chacun conclut « il en reste un », puis fait son `UPDATE … - 1` et son `INSERT`.
4. Résultat : 2 emprunts et un stock à **−1**.

PostgreSQL utilise par défaut le niveau **READ COMMITTED** : chaque requête voit les données validées au moment où elle s'exécute, mais un simple `SELECT` **ne pose aucun verrou**. Rien n'empêche deux transactions de lire la même valeur puis d'agir sur une information devenue fausse. C'est un problème de type *« vérifier puis agir »* (*check-then-act*). READ COMMITTED évite de lire des données non validées, mais il ne protège pas cette séquence lecture → décision → écriture.

### Étape 3 — Correction retenue : `SELECT … FOR UPDATE`
```sql
SELECT exemplaires_disponibles FROM livre WHERE id = ? FOR UPDATE
```
`FOR UPDATE` **verrouille la ligne du livre** jusqu'au `commit` ou au `rollback`. La transaction de Bob **attend** qu'Alice ait terminé, puis lit le vrai stock (0) et reçoit une `LivreIndisponibleException`.

Résultat **après correction** : `Emprunts réussis : 1 | stock final : 0`, test vert.

![Bonus 1 après](docs/bonus1-apres.png)

**Pourquoi pas la contrainte `CHECK (exemplaires_disponibles >= 0)` ?**
- `FOR UPDATE` **empêche** le problème : le deuxième emprunt est refusé proprement, avec une exception métier claire et un message compréhensible pour l'utilisateur.
- La contrainte `CHECK` ne fait que **détecter** le problème au moment de l'`UPDATE` : la transaction de Bob échoue avec une erreur SQL générique (violation de contrainte), qu'il faudrait reconnaître et traduire.
- Le niveau `SERIALIZABLE` fonctionnerait aussi, mais une transaction en conflit est annulée avec une erreur de sérialisation, et il faut prévoir de **la rejouer**. C'est plus lourd à gérer.

Les deux approches sont complémentaires : `FOR UPDATE` dans le code, et une contrainte `CHECK` dans la base comme **filet de sécurité** contre toute autre écriture fautive.

---

## Bonus 2 — Le piège XSS dans la recherche

### Étape 1 — Exploit
La page catalogue affichait la recherche **sans échappement** :
```jsp
<p>Résultats pour : ${param.q}</p>
```
En recherchant `<script>alert('XSS pwned')</script>`, le code est injecté tel quel dans la page, et le navigateur l'**exécute** :

![XSS](docs/bonus2-xss.png)

### Étape 2 — Correction
```jsp
<p>Résultats pour : <c:out value="${param.q}" /></p>
```
`<c:out>` échappe `<` et `>`. Le navigateur affiche le texte `<script>alert('XSS pwned')</script>` au lieu de l'exécuter :

![XSS corrigé](docs/bonus2-corrige.png)

### Étape 3 — Où d'autre ce risque existe-t-il ?
Toutes les données suivantes viennent d'un utilisateur et sont réinjectées dans une page. Elles passent **toutes** par `<c:out>` dans BiblioTech :

| Page | Donnée réaffichée |
|---|---|
| `livres/list.jsp` | recherche `param.q` (texte « Résultats pour » et valeur du champ de recherche) |
| `livres/list.jsp` | titre, auteur de chaque livre |
| `livres/list.jsp` | message de confirmation « Livre « *titre* » ajouté » (il contient le titre saisi) |
| `livres/detail.jsp` | titre (dans `<title>` et `<h1>`), auteur |
| `livres/form.jsp` | valeurs saisies réaffichées dans les champs (`value="…"`) |
| `livres/form.jsp` | messages d'erreur de validation |
| `emprunts/list.jsp` | titre du livre, nom et prénom de l'étudiant |

Le cas le plus dangereux serait le **titre ou l'auteur d'un livre** : ils sont **enregistrés en base**. Sans `<c:out>`, un livre nommé `<script>…</script>` exécuterait son code **chez tous les visiteurs du catalogue**. C'est un **XSS stocké**, plus grave que le **XSS réfléchi** de la recherche, qui ne touche que la personne qui ouvre le lien piégé.