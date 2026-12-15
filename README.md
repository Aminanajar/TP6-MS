# TP6 gRPC : Microservices « Calculatrice » avec gRPC et Protocol Buffers

**Matière :** Architecture MicroServices

**Filière :** MPSRCC1

**Année :** 2026-2027

**Étudiante :** Amina Najar



## Ports

| Programme | REST | gRPC |
|---|---|---|
| eureka-service | 8761 | - |
| config-service | 9999 | - |
| gateway-service | 8888 | - |
| calcul-service, instance 1 | 8081 | 9091 |
| calcul-service, instance 2 (`--server.port=8083 --spring.grpc.server.port=9093`) | 8083 | 9093 |
| historique-service | 8082 | - (client seulement) |


## 0. Prérequis : remise à zéro de la configuration

- Dépôt : `historique.max-operations=50`, `calcul.max-operande=2000`, commit `d5e4e69`.
- config-service repointé vers le dépôt du TP6 (`file:///Users/amina/IdeaProjects/TP6/calculatrice-config-repo`).
- Profils IntelliJ retirés ; seule l'instance 8083 garde `--server.port=8083`.

**config-service pointe vers le dépôt TP6 (dans le terminal : `git log` avec le commit `d5e4e69`)**

![config-service pointe vers le dépôt TP6](captures/01_config-service_uri_depot_TP6.png)

**Serveur de config : historique `max-operations=50`**

![Serveur de config historique](captures/02_config-server_historique_max50.png)

**`GET /operations/config` : profil default, 50**

![operations config](captures/03_operations_config_profil_default_50.png)

**`GET /calcul/config` : profil default, 2000**

![calcul config](captures/04_calcul_config_profil_default_2000.png)

## Partie B : contrat `calcul.proto`

`calcul.proto` est présent dans `src/main/proto` de calcul-service et d'historique-service. `mvn clean compile` exécute `protobuf:4.0.3:generate` (PROTOC SUCCEEDED, BUILD SUCCESS) et génère 6 fichiers dans `target/generated-sources/protobuf/com/exemple/calcul/grpc/`.

| Preuve | Capture |
|---|---|
| Arborescence : `calcul.proto` et 6 fichiers générés | ![](captures/05_proto_et_code_genere_6_fichiers.png) |
| `CalculGrpc.java` ouvert sur `CalculImplBase` | ![](captures/06_CalculGrpc_CalculImplBase.png) |
| Sortie de `mvn clean compile` : `protobuf:generate` puis `BUILD SUCCESS` | ![](captures/05b_mvn_compile_protobuf_generate.png) |

## Partie C : calcul-service devient serveur gRPC

Ajouts : `CalculGrpcService` (`@GrpcService`), `CalculGrpcConfig` (`GrpcExceptionHandler` : `ArithmeticException` et `IllegalArgumentException` en `INVALID_ARGUMENT`), `spring.grpc.server.port` dans le fichier local, `eureka.instance.metadata-map.grpc.port=${spring.grpc.server.port}` dans le dépôt.

Consoles des instances : `Tomcat started on port 8081/8083` puis `gRPC Server started, listening on address: ...:9091/9093`, services enregistrés `calcul.Calcul`, `grpc.reflection.v1.ServerReflection`, `grpc.health.v1.Health`.

| Preuve | Capture |
|---|---|
| Démarrage de 8081 : Tomcat (8081) et serveur gRPC (9091) | ![](captures/46_console_8081_Tomcat_gRPC.png) |
| Démarrage de 8083 : Tomcat (8083) et serveur gRPC (9093) | ![](captures/47_console_8083_Tomcat_gRPC.png) |
| Serveur de config : `grpc.port` non résolu | ![](captures/07_config-server_calcul_grpc_port_metadata.png) |
| Eureka XML : `grpc.port` 9093 | ![](captures/21_eureka_xml_grpc_port_9093.png) |
| Eureka XML : `grpc.port` 9091 | ![](captures/22_eureka_xml_grpc_port_9091.png) |
| API REST intacte (`/calcul/somme` donne 5) | ![](captures/08_swagger_8081_calcul_somme_REST_intact.png) |

### C.5 : tests Postman (réflexion gRPC)

La réflexion liste `calcul.Calcul` (`Calculer`, `Table`) et `grpc.health.v1.Health`.

![Liste des méthodes obtenue par réflexion](captures/45_postman_reflexion_liste_methodes.png)

| N° | Adresse | Message | Statut | Capture |
|---|---|---|---|---|
| 1 | 9091 | somme 8,2 | 0 OK, résultat 10, port 8081 | ![](captures/09_postman_somme_8_2_port8081.png) |
| 2 | 9093 | produit 6,7 | 0 OK, résultat 42, port 8083 | ![](captures/10_postman_produit_9093_port8083.png) |
| 3 | 9091 | division 7,2 | 0 OK, résultat 3.5 | ![](captures/11_postman_division_7_2_resultat3_5.png) |
| 4 | 9091 | division 7,0 | 3 INVALID_ARGUMENT, « Erreur : Division par 0 impossible » | ![](captures/23_postman_C5_division_7_0_INVALID_ARGUMENT.png) |
| 5 | 9091 | racine 9,0 | 3 INVALID_ARGUMENT, « Operateur inconnu : racine » | ![](captures/12_postman_racine_INVALID_ARGUMENT.png) |
| 6 | 9091 | somme 5000,1 | 3 INVALID_ARGUMENT, « Erreur : operande hors limite (max 2000) » | ![](captures/24_postman_C5_somme_5000_hors_limite.png) |
| 7 | 9091 | somme (a et b omis) | 0 OK, résultat 0 (valeurs par défaut proto3) | ![](captures/25_postman_C5_champs_omis_resultat0.png) |

Trace gRPC dans la console de l'instance 8081 (tests envoyés à `localhost:9091`) :

![Traces gRPC de 8081](captures/48_C5_console_8081_traces_gRPC.png)

Trace gRPC dans la console de l'instance 8083 (test envoyé à `localhost:9093`) :

![Trace gRPC de 8083](captures/49_C5_console_8083_trace_gRPC.png)

Les six programmes sont en marche (onglets Run : Eureka, Config, Calcul 8081, Calcul 8083, Historique, Gateway) :

![Six programmes en marche](captures/50_six_programmes_en_marche.png)

## Partie D : historique-service appelle calcul-service en gRPC

`CalculGrpcClient` : `DiscoveryClient.getInstances("calcul-service")`, tour de rôle, port lu dans la métadonnée `grpc.port`, un `ManagedChannel` par adresse, stub bloquant. `OperationController` traduit `INVALID_ARGUMENT` en 400, `UNAVAILABLE` et `DEADLINE_EXCEEDED` en 503, et les autres erreurs gRPC en 502.

### D.4 : requêtes sur historique-service (8082)

Les requêtes sont envoyées depuis Swagger UI de 8082 avec le serveur « Direct » `http://localhost:8082` (la classe `OpenApiConfig` déclare aussi le serveur « Via la passerelle » pour l'étape E.1).

| N° | Requête | Statut | Capture |
|---|---|---|---|
| 1 | POST somme 8,2 | 201, résultat 10 | ![](captures/13_D4_POST_somme_201.png) |
| 2 | POST produit 6,7 | 201, résultat 42 | ![](captures/14_D4_POST_produit_201.png) |
| 3 | POST division 7,2 | 201, résultat 3.5 | ![](captures/15_D4_POST_division_201.png) |
| 4 | POST division 7,0 | 400, `Erreur : Division par 0 impossible` | ![](captures/16_D4_POST_division_par_0_400.png) |
| 5 | POST racine | 400 | ![](captures/17_D4_POST_racine_400.png) |
| 6 | POST produit 5000,2 | 400, `Erreur : operande hors limite (max 2000)` | ![](captures/18_D4_POST_5000_hors_limite_400.png) |
| 7 | GET /operations | 200, liste | ![](captures/19_D4_GET_operations_liste.png) |
| lecture | GET /operations/2 | 200 | ![](captures/20_D4_GET_operations_id2.png) |
| 8 | PUT /operations/2 somme 6,7 | 200, résultat 13 | ![](captures/26_D4_PUT_operations2_resultat13.png) |

Alternance des traces gRPC pour 6 requêtes `somme 8,2` envoyées à historique-service (consoles vidées avant l'essai) :

| Console | Capture |
|---|---|
| historique-service : 6 lignes `gRPC -> localhost:9093` / `9091` en alternance | ![](captures/51_D1_console_historique_6_appels.png) |
| calcul-service 8081 : 3 traces `gRPC somme 8,2` | ![](captures/52_D4_console_8081_3_traces_gRPC.png) |
| calcul-service 8083 : 3 traces `gRPC somme 8,2` | ![](captures/53_D4_console_8083_3_traces_gRPC.png) |

### D.5 : arrêt de l'instance 8083

| Moment | Statut | Capture |
|---|---|---|
| Avant l'arrêt | 201 | ![](captures/27_D5_avant_arret_201.png) |
| Juste après l'arrêt | 503 | ![](captures/28_D5_apres_arret_8083_503.png) |
| Après expiration dans l'annuaire | 201 (8081 seul) | ![](captures/29_D5_apres_expiration_201.png) |
| Encore | 201 | ![](captures/30_D5_201_via_8081_seul.png) |
| Console d'historique-service : alternance 9091/9093, puis 9091 seul | ![](captures/31_D5_console_historique_alternance_puis_9091.png) |
| Console de 8083 relancée : `gRPC somme 8,2` | ![](captures/32_D5_console_8083_apres_relance.png) |

## Partie E

### E.1 : à travers la passerelle (8888)

Pour tester dans Swagger via la passerelle, une classe `OpenApiConfig` déclare le serveur `http://localhost:8888/<service>` dans historique-service et calcul-service. Dans historique-service, elle déclare aussi un second serveur « Direct » `http://localhost:8082`, utilisé à la partie D : sans lui, Swagger de 8082 envoyait ses requêtes à la passerelle et le navigateur les bloquait (CORS).

| N° | Requête | Résultat | Capture |
|---|---|---|---|
| 1 | POST /historique-service/operations soustraction 10,4 | 201, résultat 6 | ![](captures/33_E1_POST_via_passerelle_soustraction_201.png) |
| 2 | GET /calcul-service/calcul/somme?a=2&b=3 | 200, 5 | ![](captures/35_E1_GET_calcul_somme_via_passerelle.png) |
| 3 | GET /historique-service/operations | 200 | ![](captures/34_E1_GET_operations_via_passerelle.png) |
| 4 | GET /actuator/gateway/routes | une route par service, aucun port gRPC dans les prédicats (le `grpc.port` apparaît seulement dans les métadonnées) | ![](captures/36_E1_actuator_gateway_routes.png) |
| Eureka : 4 services | | | ![](captures/37_E1_eureka_4_services.png) |

Qui a travaillé : pour les requêtes 1 et 2 ci-dessus, la passerelle a envoyé les deux appels à l'instance 8083. Sa console affiche `[calcul-service:8083] gRPC soustraction 10,4` (trajet passerelle, historique-service, gRPC) et `[calcul-service:8083] somme 2+3` **sans** « gRPC » (trajet passerelle, calcul-service en REST, l'API du TP3 est intacte). La console de 8081 est restée vide (consoles vidées avant l'essai).

![Traces de 8083](captures/56_E1_console_8083_trace_gRPC_et_REST.png)

### E.2 : limite abaissée à 500 dans le dépôt

Modifications dans `calcul-service.properties` : `calcul.max-operande=500`, `calcul.message=Limite abaissee a 500 (TP6, E.2)`, puis commit et `POST /actuator/refresh` sur 8081 seulement.

| N° | Test | Résultat | Capture |
|---|---|---|---|
| 1 | Postman 9091, somme 600,1 | 3 INVALID_ARGUMENT, « max 500 » (8081 rafraîchie) | ![](captures/38_E2_postman_9091_max500_INVALID_ARGUMENT.png) |
| 2 | Postman 9093, somme 600,1 | 0 OK, résultat 601 (8083 non rafraîchie) | ![](captures/39_E2_postman_9093_601_OK_instance_non_rafraichie.png) |
| 3 | POST via historique, 600+1 : alternance | 201 (8083) | ![](captures/40_E2_POST_600_1_201_instance8083.png) |
| | | 400 « max 500 » (8081) | ![](captures/41_E2_POST_600_1_400_instance8081.png) |
| | | 201 (8083) | ![](captures/42_E2_POST_600_1_201_alternance.png) |
| 4 | Après refresh de 8083 | 400 à chaque fois | ![](captures/43_E2_POST_400_apres_refresh.png) |

Ensuite : `calcul.max-operande=2000` remis dans le dépôt, commit (`3c32871`), refresh des deux instances.

> Remarque : les captures 38 et 41 ont été prises avant que le message d'erreur gRPC soit corrigé ; elles affichent « operande hors limite » sans le préfixe « Erreur : » que les captures 23, 24 et 18 montrent ensuite. Le comportement testé (limite appliquée instance par instance après un refresh) est le même.

### E.3 : streaming serveur (`Table`)

Ajout de `rpc Table (CalculRequest) returns (stream CalculReponse);` dans les deux `.proto` et de `table()` dans `CalculGrpcService`. Postman (`produit`, a=7, b=10) affiche 10 réponses successives puis le statut 0 OK.

![](captures/44_E3_postman_Table_streaming_10_reponses.png)
 
---

## Réponses aux questions

### Partie A
1. **Contrat.** Le fichier `calcul.proto` joue ce rôle : le code qui ne le respecte pas (méthode ou champ inexistant, mauvais type) échoue à la **compilation**. Cela suppose que les copies des deux modules restent identiques, sinon l'écart n'apparaît qu'à l'exécution.
2. **Port gRPC.** calcul-service le publie dans Eureka (métadonnée `grpc.port`) et historique-service le lit avec `getMetadata()`. Sans cette information, le repli 9090 serait utilisé et l'appel échouerait (`UNAVAILABLE`, donc 503).
3. **Client REST.** Il n'est pas affecté, car REST (Tomcat) et gRPC (Netty) écoutent sur deux ports distincts. C'est un avantage des microservices : le protocole interne peut évoluer sans modifier les clients.
4. **Réglages.** `spring.grpc.server.port` reste en local car il diffère d'une instance à l'autre, comme `server.port`. La ligne `eureka.instance.metadata-map.grpc.port=${spring.grpc.server.port}` va dans le dépôt, car chaque instance la résout avec son propre port (capture 07).

### Partie B
- **B.1.** Si le serveur échange les numéros de `b` et `resultat` sans recompiler le client, le client envoie encore `b` dans le champ 3, alors que le serveur l'attend dans le champ 4 : le serveur lit `b = 0`. Au retour, les types ne correspondent plus aux numéros attendus, le client ignore ces champs et lit `resultat = 0.0`. Une somme est donc fausse **sans aucune erreur** (une division échoue, car `b = 0`). Renommer `resultat` en `valeur` sans changer le numéro ne casse pas l'échange binaire, car seul le numéro circule ; seul le code recompilé change (`getValeur()`), ainsi que le nom du champ en JSON. **Règle :** ne jamais modifier ni réutiliser un numéro de champ ; on peut renommer, ou ajouter un champ avec un nouveau numéro.
- **B.2.** Les deux copies du `.proto` peuvent diverger sans que la compilation le signale. Solution : un module Maven `calcul-api`, déclaré dans le POM racine, contenant seulement le `.proto` et le plugin protoc, et ajouté en dépendance de calcul-service et d'historique-service.

### Partie C
- **C.1.** Les deux classes sont deux portes d'entrée vers la même `Calculatrice`. `CalculController` parle REST (texte, statuts HTTP, test dans Swagger UI) ; `CalculGrpcService` parle gRPC (Protobuf, statuts gRPC, test dans Postman). La logique de calcul reste dans `Calculatrice` pour être écrite une seule fois et servir aux deux protocoles. La vérification de la limite et le choix de l'opérateur, écrits deux fois, iraient dans `Calculatrice` ou dans un service métier commun (par exemple `calculer(operateur, a, b)`).
- **C.2.** Le message est passé dans la **description du statut** gRPC (`INVALID_ARGUMENT`), il n'y a pas de corps de réponse. Le client le lit avec `e.getStatus().getDescription()` sur la `StatusRuntimeException`.
- **C.3.** Postman a interrogé le service de **réflexion** du serveur (apporté par `grpc-services`), qui lui a décrit les services, les méthodes et les messages. En production, mieux vaut le désactiver (`spring.grpc.server.reflection.enabled=false`) ou le protéger, car il expose tout le contrat.

### Partie D
- **D.1.** Pour 6 requêtes identiques, les traces alternent : 3 sur l'instance 8081 (port 9091) et 3 sur l'instance 8083 (port 9093), comme au TP4 où le LoadBalancer répartissait à tour de rôle. La console d'historique-service affiche **6 lignes** `gRPC -> …`, une par appel, et **2 canaux** ont été créés, un par adresse distincte (`localhost:9091` et `localhost:9093`), puis réutilisés pour tous les appels suivants.
- **D.2.** Avec la faute `grpc.prt`, la métadonnée n'est pas trouvée et la valeur de repli 9090 est utilisée : la console d'historique-service affiche `gRPC -> localhost:9090 : somme`. Aucun serveur n'écoute sur 9090 (calcul-service écoute sur 9091 et 9093), la connexion est refusée et le stub lève une `StatusRuntimeException` de code `UNAVAILABLE`. `OperationController` la traduit en **503** avec `{"erreur":"calcul-service indisponible"}` : le message ne reprend pas le code gRPC, qu'on ne voit que dans la console ou dans l'exception. La bonne clé a ensuite été remise.

  | Réponse de Swagger (503) | Console d'historique-service (repli 9090) |
  |---|---|
  | ![](captures/54_D2_faute_grpc_prt_503.png) | ![](captures/55_D2_console_historique_repli_9090.png) |
- **D.3.** Changent : le champ client (`CalculClient` Feign remplacé par `CalculGrpcClient`), les imports (`feign.FeignException` remplacé par `io.grpc.Status`, `StatusRuntimeException` et `CalculReponse`), la méthode privée `calculer` et sa gestion d'erreurs (`StatusRuntimeException` au lieu de `FeignException`). Le reste du contrôleur ne change pas. La conversion `Double.parseDouble` a disparu : la réponse gRPC est un `CalculReponse` typé, dont `getResultat()` retourne directement un `double`, alors que la réponse REST était du texte.
- **D.4.** Améliorations : réessayer sur une autre instance si le code est UNAVAILABLE ; activer le contrôle de santé côté client. Au TP4, Spring Cloud LoadBalancer s'appuyait sur le même `DiscoveryClient` et sur le même cache d'instances (`spring.cloud.loadbalancer.cache.ttl`, 5 s dans le dépôt) : il avait donc la même fenêtre d'erreurs. Il pouvait aussi réessayer sur une autre instance, mais seulement si on l'activait (Spring Retry), ce que nous n'avions pas fait.

### Partie E
- **E.1.** Pas avec la configuration de ce TP : la passerelle ne route que des requêtes HTTP vers le port HTTP des instances (celui que connaît Eureka), alors que le serveur gRPC écoute sur un autre port (9091/9093) et exige HTTP/2. Il faudrait ajouter un proxy qui parle HTTP/2 et gRPC (par exemple **Envoy**) configuré vers les ports gRPC, ou **gRPC-Web** (proxy qui traduit les appels du navigateur, qui ne sait pas faire du gRPC natif, en vrai gRPC), puis exposer ce proxy en plus de la passerelle REST.
- **E.2.** `@Value` dans un bean `@RefreshScope` est lu à la création du bean (recréé au refresh). `Environment.getProperty` est lu à chaque appel et convient à un bean sans proxy. Inconvénient : coût de lecture pour une propriété appelée des milliers de fois par seconde.
- **E.3.** REST direct (client : navigateur/Swagger, contrat : annotations, adresse : URL), REST via OpenFeign (client : historique-service, contrat : interface, adresse : nom Eureka), gRPC (client : historique-service, contrat : `.proto`, adresse : annuaire + `grpc.port`). On supprimerait OpenFeign, remplacé par gRPC en interne.
- **E.4.** En REST (TP3) il faudrait **10 requêtes HTTP** distinctes (`GET /calcul/produit?a=7&b=1`, puis `b=2`…), ou une technique de flux comme **SSE** (Server-Sent Events) ou **WebSocket**, qui ne font pas partie de l'API du TP3. Un flux client aurait un sens pour envoyer une liste d'opérandes un par un et recevoir une seule réponse, par exemple une somme ou une moyenne de n nombres.

## Questions de synthèse

**1. Tableau A.3 : où chaque différence a été observée**

| Aspect | TP5 (REST + OpenFeign) | Ce TP (gRPC) | Étape et captures |
|---|---|---|---|
| Contrat | annotations Spring MVC qui doivent coïncider | fichier `calcul.proto`, compilé dans les deux modules | B.1, B.3 (captures 05, 05b, 06) |
| Format des données | texte, `Double.parseDouble` | Protobuf typé (`double resultat`) | C.5 (captures 09 à 11), D.3 |
| Transport | HTTP/1.1 | HTTP/2, un canal par instance | D.1 : 2 canaux, un par adresse (capture 51) |
| Code client | interface `@FeignClient` | `CalculGrpcClient` et stub généré `CalculBlockingStub` | B.3, D.2 (capture 06) |
| Choix de l'instance | LoadBalancer caché | `DiscoveryClient` et tour de rôle écrit à la main | D.4 : 3 appels sur 8081, 3 sur 8083 (captures 51 à 53) |
| Ports de calcul-service | un port HTTP par instance | un port gRPC de plus, publié dans Eureka | C.4 (captures 46, 47), C.3 (21, 22) |
| Erreurs d'appel | `FeignException` | `StatusRuntimeException` (`INVALID_ARGUMENT`, `UNAVAILABLE`) | D.4 requêtes 4 à 6 (400), D.5 (503), D.2 (capture 54) |
| Erreurs côté service | `ResponseEntity.badRequest()` | exception traduite en statut gRPC par `CalculGrpcConfig` | C.5 requêtes 4 à 6 (captures 12, 23, 24) |
| Test direct | Swagger UI | Postman en mode gRPC, par réflexion | C.5 (capture 45) |
| Dépendances Maven | Eureka, OpenFeign, springdoc… | starters Spring gRPC et plugin protobuf | B.2, D.1 (compilation réussie) |
| Configuration | dépôt Git et config-service | port gRPC local, métadonnée et limite dans le dépôt | C.3 (capture 07), E.2 (captures 38 à 43) |
| API REST, passerelle, Swagger UI | | inchangés | C.4 (capture 08), E.1 (captures 33 à 37, 56) |

**2. Trajet complet de `POST :8888/historique-service/operations` avec `{"operateur":"somme","a":1,"b":2}`**

```text
Client (Swagger UI)
  |  1. HTTP/1.1  POST /historique-service/operations   corps JSON {"operateur":"somme","a":1,"b":2}
  v
gateway-service (8888)
  |  2. interroge Eureka : instances de HISTORIQUE-SERVICE   (route dynamique)
  |  3. transmet la requête en HTTP/1.1 + JSON
  v
historique-service (8082)  -- OperationController.creer
  |  4. CalculGrpcClient interroge Eureka : getInstances("calcul-service")
  |     -> liste des instances, métadonnée grpc.port (9091 ou 9093)
  |  5. choisit une instance à tour de rôle, canal HTTP/2 vers hôte:portGrpc
  |  6. gRPC (HTTP/2, binaire Protobuf) : CalculRequest {operateur="somme", a=1, b=2}
  v
calcul-service (8081 ou 8083, serveur gRPC 9091 ou 9093)  -- CalculGrpcService.calculer
  |  7. délègue à Calculatrice.somme(1, 2) = 3
  |  8. réponse gRPC : CalculReponse {operateur="somme", a=1, b=2, resultat=3.0, port=808x}
  v
historique-service
  |  9. range resultat dans l'opération, l'enregistre (OperationService)
  |  10. répond HTTP 201 + JSON {"id":..,"operateur":"somme","a":1,"b":2,"resultat":3.0} + en-tête Location
  v
gateway-service  --  11. renvoie la réponse HTTP au client
  v
Client : 201
```

**3. Trois erreurs possibles au TP4 devenues des erreurs de compilation**
- Une faute dans le chemin ou le nom de l'opération (`/calcul/{operateur}` mal recopié) : elle donnait un 404 à l'exécution. Ici, appeler une méthode qui n'existe pas dans le stub (`calculr(...)`) ne compile pas.
- Un paramètre du mauvais type : passer une chaîne à la place d'un entier. Avec `CalculRequest.newBuilder().setA("2")`, le compilateur refuse.
- Un champ de réponse inexistant ou mal typé (par exemple lire `getResult()` au lieu de `getResultat()`, ou traiter le résultat comme un texte) : c'est une erreur de compilation sur le `CalculReponse` généré.

**4. Tour de rôle de `CalculGrpcClient` comparé à Spring Cloud LoadBalancer**
- Il fait : il répartit les appels à tour de rôle (observé en D.4, 3 appels sur chaque instance).
- Il ne fait pas : pas de cache propre (il lit la copie locale de `DiscoveryClient`, renouvelée toutes les 5 s) ; pas de contrôle de santé par instance (une instance arrêtée est encore choisie pendant la fenêtre d'expiration, d'où les 503 de D.5) ; pas de réessai sur une autre instance ; pas de statistiques ni de poids.

**5. Rôle de la métadonnée `grpc.port`**
Eureka n'enregistre qu'un port par instance, le port HTTP. La métadonnée `grpc.port` publie le port gRPC, que `CalculGrpcClient` lit pour construire `hôte:port`. Si deux instances de calcul-service sur la même machine partageaient le même port gRPC, la seconde ne pourrait pas démarrer son serveur Netty (`Address already in use`), et l'annuaire ne distinguerait pas deux adresses gRPC différentes.

**6. Classement des propriétés**

| Propriété | Où | Pourquoi |
|---|---|---|
| `spring.grpc.server.port` | fichier local `application.properties` (et argument de ligne de commande pour 8083) | propre à chaque instance, comme `server.port` |
| `eureka.instance.metadata-map.grpc.port` | dépôt Git | identique pour toutes les instances : `${spring.grpc.server.port}` est résolu par chaque instance avec sa valeur |
| `calcul.max-operande` | dépôt Git | réglage commun |

La limite agit sur les appels gRPC sans redémarrage grâce à `CalculGrpcService`, qui lit la propriété dans l'`Environment` à chaque appel : après `POST /actuator/refresh`, l'environnement est mis à jour (E.2).

**7. Ajouter l'opération `puissance` : fichiers touchés, dans l'ordre**
1. `Calculatrice.java` (calcul-service) : nouvelle méthode `puissance`.
2. `CalculGrpcService.java` : nouveau `case "puissance"` dans le `switch`.
3. `CalculController.java` : nouveau point d'entrée REST (`/calcul/puissance`).
4. `OperationController.java` (historique-service) : ajouter `puissance` à la liste `OPERATEURS`, sinon la requête est rejetée en 400 « Operateur inconnu » avant tout appel gRPC.

Le fichier `calcul.proto` ne change pas, car l'opérateur est une chaîne ; **aucun fichier généré ne change**. Si on ajoutait une nouvelle méthode `rpc`, il faudrait modifier le `.proto` dans les deux modules, et `CalculGrpc.java` serait régénéré.

**8. REST/JSON ou gRPC**
- On garde REST/JSON : pour une API exposée à des clients externes ou à un navigateur (qui ne parle pas gRPC natif) ; pour des appels rares ou simples, faciles à tester avec Swagger UI ou `curl`.
- gRPC s'impose : pour des appels internes très fréquents, où le format binaire et HTTP/2 réduisent la bande passante et la latence ; pour du streaming (flux serveur, client ou bidirectionnel) et un contrat strict entre services de langages différents.
- Frontière dans la calculatrice : REST à l'extérieur (client, passerelle, Swagger UI), gRPC à l'intérieur (historique-service vers calcul-service).

**9. Classes générées**
Côté serveur, `CalculGrpc.CalculImplBase` (étendue par `CalculGrpcService`) ; côté client, `CalculGrpc.CalculBlockingStub` (utilisé par `CalculGrpcClient`). Les deux viennent de `calcul.proto`, compilé par `protoc` et `protoc-gen-grpc-java` via le plugin `protobuf-maven-plugin`.

**10. Construire et lancer sans IntelliJ**
```bash
cd calculatrice-spring-cloud
mvn clean package -DskipTests          # construit les 5 modules, protoc tourne dans calcul-service et historique-service

# un terminal par programme, dans cet ordre
java -jar eureka-service/target/eureka-service-0.0.1-SNAPSHOT.jar
java -jar config-service/target/config-service-0.0.1-SNAPSHOT.jar
java -jar calcul-service/target/calcul-service-0.0.1-SNAPSHOT.jar                                    # REST 8081, gRPC 9091
java -jar calcul-service/target/calcul-service-0.0.1-SNAPSHOT.jar --server.port=8083 --spring.grpc.server.port=9093
java -jar historique-service/target/historique-service-0.0.1-SNAPSHOT.jar
java -jar gateway-service/target/gateway-service-0.0.1-SNAPSHOT.jar
```

**11. Sécurité du serveur gRPC**
- Pas de TLS : les messages circulent en clair et peuvent être lus ou modifiés en réseau. Correction : TLS par les SSL bundles de Spring Boot, que Spring gRPC sait utiliser (propriétés `spring.grpc.server.ssl.*`).
- Pas d'authentification : toute machine qui atteint le port peut appeler le service. Correction : Spring Security avec Spring gRPC (jeton ou autre mécanisme).
- Réflexion activée : n'importe qui peut lister les services et les messages, c'est-à-dire tout le contrat. Correction : `spring.grpc.server.reflection.enabled=false` en production.

**12. TP4 et TP6 : segments qui changent**
Au TP4, le trajet était REST de bout en bout : client, passerelle, historique-service (HTTP/JSON), puis historique-service vers calcul-service par OpenFeign (HTTP GET, résultat en texte, instance choisie par LoadBalancer). Dans ce TP, seul le segment **historique-service vers calcul-service** change (gRPC, Protobuf, HTTP/2, instance choisie par `CalculGrpcClient`). Les segments client, passerelle, historique-service restent en REST et sont **inchangés pour le client**.

---

## Dépôt de configuration : `git log --oneline`

```text
3c32871 Limite de calcul-service remise a 2000
9183dcb Limite de calcul-service abaissee a 500
5d6a2d8 Port gRPC de calcul-service publie dans Eureka
d5e4e69 Retour a la configuration par defaut (debut TP6)
28fa58c Limites dev (100) et prod (1000000)
94c6225 Nettoyage : le depot ne garde que les fichiers .properties
09f6157 Limite dev relevee a 150
85bd412 Eureka : hostname localhost
b858745 Limite d'historique-service abaissee a 2, nom d'equipe modifie
4ec7f65 Limite de calcul-service relevee a 2000
3624ceb Configuration initiale de la calculatrice
```
