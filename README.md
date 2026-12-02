# TP5 – Configuration centralisée de la « Calculatrice » avec Spring Cloud Config

**Matière :** Architecture MicroServices 

**Filière :** MPSRCC1

**Enseignantes :** Corinne Amel ZAYANI, Amal ABID

**Étudiante :** Najar Amina 

**Année universitaire :** 2026-2027
 
---

## 1. Environnement et architecture réalisée

| Programme | Port | Rôle | Profil |
|---|---|---|---|
| eureka-service | 8761 | Annuaire | – |
| config-service | 9999 | Serveur de configuration (lit le dépôt Git) | – |
| calcul-service, instance 1 | 8081 | Microservice de calcul | **dev** |
| calcul-service, instance 2 | 8083 | Microservice de calcul | **prod** |
| historique-service | 8082 | Historique des opérations | dev |
| gateway-service | 8888 | Passerelle | – |

Le serveur de configuration utilise :
`spring.cloud.config.server.git.uri=file:///Users/amina/IdeaProjects/TP5/calculatrice-config-repo`

## 2. Partie C – Serveur de configuration (API REST)

Eureka avec les quatre services (CALCUL-SERVICE a deux instances : 8081 et 8083) :

![Eureka](captures/01_eureka.png)

Requêtes envoyées au serveur de configuration (étape C.5) :

| N° | URL | Résultat observé | Capture |
|---|---|---|---|
| 1 | `/calcul-service/default` | 2 sources : `calcul-service.properties` (2000) puis `application.properties` | ![](captures/c5_01_calcul_default.png) |
| 2 | `/calcul-service/dev` | 3 sources : `-dev` (100), `calcul-service.properties` (2000), `application.properties` | ![](captures/c5_02_calcul_dev.png) |
| 3 | `/calcul-service/prod` | `calcul-service-prod.properties` en tête (1000000) | ![](captures/c5_03_calcul_prod.png) |
| 4 | `/historique-service/dev` | `-dev` (3), `historique-service.properties` (2), `application.properties` | ![](captures/c5_04_historique_dev.png) |
| 5 | `/application/default` | une seule source : `application.properties` | ![](captures/c5_05_application_default.png) |
| 6 | `/inconnu-service/default` | même réponse que 5, pas d'erreur 404 | ![](captures/c5_06_inconnu.png) |
| 7 | `/calcul-service-dev.properties` | propriétés fusionnées en texte brut (`calcul.max-operande: 100`) | ![](captures/c5_07_properties.png) |
| 8 | `/calcul-service/default/master` | identique à 1, avec `"label":"master"` | ![](captures/c5_08_label_master.png) |

Le champ `version` (commit servi) est visible dans chaque réponse.

**Question C.1.** Le client retient **100**, la valeur de `calcul-service-dev.properties`. Cela correspond à la règle 2 du tableau A.2 (dépôt : service + profil), plus prioritaire que la règle 3 (dépôt : service seul).

**Question C.2.** Avantage : un service qui n'a pas de fichier propre reçoit quand même les propriétés communes et démarre. Inconvénient : si `spring.application.name` est mal orthographié, aucune erreur n'est levée. Le service ne reçoit que les propriétés communes, et on découvre le problème plus tard (propriété manquante, valeurs par défaut inattendues).
 
---

## 3. Partie D – Les clients

### D.4 – calcul-service, instance 8081 (profil dev)

Vue Swagger UI avec la rubrique Actuator et les contrôleurs :

![Swagger calcul-service](captures/00_swagger_calcul_overview.png)

| Requête | Résultat | Capture |
|---|---|---|
| `GET /calcul/config` | 200, `port 8081`, `profil dev`, `maxOperande 100`, message dev, équipe | ![](captures/02_calcul_config_8081.png) |
| `GET /calcul/somme?a=99&b=1` | 200, réponse `100` | ![](captures/04_somme_200.png) |
| `GET /calcul/somme?a=150&b=200` | **400**, `Erreur : operande hors limite (max 100)` | ![](captures/03_somme_400.png) |
| `GET /actuator/env/calcul.max-operande` | valeur `100`, source `configserver:…/calcul-service-dev.properties`, puis `calcul-service.properties` (2000) | ![](captures/05_env_max_operande.png) |
| `GET /actuator/env/eureka.instance.prefer-ip-address` | valeur `false`, source `configserver:…/application.properties` | ![](captures/06_env_prefer_ip.png) |

### Instance 8083 (profil prod)

![calcul-service 8083 prod](captures/07_calcul_config_8083.png)

Les deux instances portent le même nom mais reçoivent une configuration différente : `maxOperande` = 1000000 en prod.

### D.5 – historique-service (8082, dev)

![Swagger historique-service](captures/08_swagger_historique.png)

Création d'une opération (`POST /operations`, corps ci-dessous) :

![Corps de la requête](captures/09a_post_operation_corps.png)
![Réponse 201](captures/09_post_operation_201.png)


## 4. Partie E – Modification à chaud

**Question E.2.**

| Cas | Relu après un refresh ? |
|---|---|
| `@Value` dans un bean `@RefreshScope` | Oui (bean recréé) |
| `@Value` dans un bean ordinaire | Non (valeur du démarrage conservée) |
| Attribut d'un bean `@ConfigurationProperties` | Oui (re-lié par les setters) |

Règle de conception : pour une configuration modifiable à chaud, utiliser `@ConfigurationProperties` (avec setters) ou mettre `@RefreshScope` sur les beans qui lisent des `@Value`.


## 5. Partie F – Profils dev et prod

- Instance 8081 : `--spring.profiles.active=dev` (champ *Active profiles* d'IntelliJ) → `maxOperande 100` (voir capture 02).
- Instance 8083 : `--server.port=8083 --spring.profiles.active=prod` → `maxOperande 1000000` (voir capture 07).
 

**Question F.1.** `calculatrice.equipe` et les réglages `eureka.instance.*` viennent de `application.properties` du dépôt, qui est servi à tous les services (3e source de la réponse). Il ne fallait pas les recopier dans le fichier `-prod`.

**Question F.2.** Créer `application-prod.properties` dans le dépôt, avec la ligne `eureka.instance.lease-renewal-interval-in-seconds=30`, puis la valider (`git commit`). Elle s'applique aux seuls services lancés en prod.
 
---

## 6. Questions de synthèse (réponses courtes)

1. Voir le tableau A.3 : provenance des propriétés (parties C et D.4), profils (partie F), refresh (partie E), historique Git (`git log`), ordre de lancement (Eureka, puis config-service, puis les autres).
2. Démarrage de `historique-service` en dev : lecture du `application.properties` local → `GET http://localhost:9999/historique-service/dev` → le serveur lit `historique-service-dev.properties`, `historique-service.properties`, `application.properties` → environnement : `historique.max-operations = 3` (le fichier -dev l'emporte) → inscription dans Eureka → Tomcat sur 8082.
3. Restent en local : `spring.application.name` (nom envoyé au serveur), `spring.config.import` (adresse du serveur, à connaître avant de l'appeler), `server.port` (plusieurs instances d'un même service).
4. `optional:` : avantage, le service démarre si le serveur est absent ; inconvénient, il démarre avec une configuration incomplète. En production, on préfère le démarrage strict (sans `optional:`).
5. Spring Cloud Bus : ajoute un **broker de messages** (RabbitMQ ou Kafka). Le point `/actuator/busrefresh` remplace `/actuator/refresh` et diffuse le refresh à toutes les instances.
6. `@Value` : simple, une propriété à la fois, nécessite `@RefreshScope`. `@ConfigurationProperties` : regroupe un préfixe, conversion de types, re-lié automatiquement au refresh.
7. Chiffrement : valeurs `{cipher}…` dans le dépôt ; la clé est détenue par le serveur de configuration, qui déchiffre la valeur lors de la réponse au client.
8. Pour la passerelle : dépendance `spring-cloud-starter-config`, `spring.config.import` dans son application, fichier `gateway-service.properties` dans le dépôt. Gain : configuration centralisée. L'annuaire ne peut pas être client dans cette architecture (config-service s'y inscrit).
9. Retour arrière : `git revert <commit>` dans le dépôt, puis un `POST /actuator/refresh` sur chaque instance (aucun redémarrage).
10. Mode `native` : on perd l'historique, les auteurs et le retour arrière de Git. Suffisant pour un test local.
11. Construction : `mvn clean package -DskipTests` à la racine. Lancement dans l'ordre :
    `java -jar eureka-service/target/*.jar`, `config-service`, `calcul-service --spring.profiles.active=dev`, `calcul-service --server.port=8083 --spring.profiles.active=prod`, `historique-service --spring.profiles.active=dev`, `gateway-service`.
---
.
 