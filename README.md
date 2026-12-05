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

## Partie C : calcul-service devient serveur gRPC

Ajouts : `CalculGrpcService` (`@GrpcService`), `CalculGrpcConfig` (`GrpcExceptionHandler` : `ArithmeticException` et `IllegalArgumentException` en `INVALID_ARGUMENT`), `spring.grpc.server.port` dans le fichier local, `eureka.instance.metadata-map.grpc.port=${spring.grpc.server.port}` dans le dépôt.

Consoles des instances : `Tomcat started on port 8081/8083` puis `gRPC Server started, listening on address: ...:9091/9093`, services enregistrés `calcul.Calcul`, `grpc.reflection.v1.ServerReflection`, `grpc.health.v1.Health`.

| Preuve | Capture |
|---|---|
| Serveur de config : `grpc.port` non résolu | ![](captures/07_config-server_calcul_grpc_port_metadata.png) |
| Eureka XML : `grpc.port` 9093 | ![](captures/21_eureka_xml_grpc_port_9093.png) |
| Eureka XML : `grpc.port` 9091 | ![](captures/22_eureka_xml_grpc_port_9091.png) |
| API REST intacte (`/calcul/somme` donne 5) | ![](captures/08_swagger_8081_calcul_somme_REST_intact.png) |

### C.5 : tests Postman (réflexion gRPC)

| N° | Adresse | Message | Statut | Capture |
|---|---|---|---|---|
| 1 | 9091 | somme 8,2 | 0 OK, résultat 10, port 8081 | ![](captures/09_postman_somme_8_2_port8081.png) |
| 2 | 9093 | produit 6,7 | 0 OK, résultat 42, port 8083 | ![](captures/10_postman_produit_9093_port8083.png) |
| 3 | 9091 | division 7,2 | 0 OK, résultat 3.5 | ![](captures/11_postman_division_7_2_resultat3_5.png) |
| 4 | 9091 | division 7,0 | 3 INVALID_ARGUMENT | ![](captures/23_postman_C5_division_7_0_INVALID_ARGUMENT.png) |
| 5 | 9091 | racine 9,0 | 3 INVALID_ARGUMENT, « Operateur inconnu : racine » | ![](captures/12_postman_racine_INVALID_ARGUMENT.png) |
| 6 | 9091 | somme 5000,1 | 3 INVALID_ARGUMENT, « max 2000 » | ![](captures/24_postman_C5_somme_5000_hors_limite.png) |
| 7 | 9091 | somme (a et b omis) | 0 OK, résultat 0 (valeurs par défaut proto3) | ![](captures/25_postman_C5_champs_omis_resultat0.png) |

## Partie D : historique-service appelle calcul-service en gRPC

`CalculGrpcClient` : `DiscoveryClient.getInstances("calcul-service")`, tour de rôle, port lu dans la métadonnée `grpc.port`, un `ManagedChannel` par adresse, stub bloquant. `OperationController` traduit `INVALID_ARGUMENT` en 400 et les autres erreurs en 503.

### D.4 : requêtes sur historique-service (8082)

| N° | Requête | Statut | Capture |
|---|---|---|---|
| 1 | POST somme 8,2 | 201, résultat 10 | ![](captures/13_D4_POST_somme_201.png) |
| 2 | POST produit 6,7 | 201, résultat 42 | ![](captures/14_D4_POST_produit_201.png) |
| 3 | POST division 7,2 | 201, résultat 3.5 | ![](captures/15_D4_POST_division_201.png) |
| 4 | POST division 7,0 | 400 | ![](captures/16_D4_POST_division_par_0_400.png) |
| 5 | POST racine | 400 | ![](captures/17_D4_POST_racine_400.png) |
| 6 | POST produit 5000,2 | 400, hors limite | ![](captures/18_D4_POST_5000_hors_limite_400.png) |
| 7 | GET /operations | 200, liste | ![](captures/19_D4_GET_operations_liste.png) |
| lecture | GET /operations/2 | 200 | ![](captures/20_D4_GET_operations_id2.png) |
| 8 | PUT /operations/2 somme 6,7 | 200, résultat 13 | ![](captures/26_D4_PUT_operations2_resultat13.png) |

> Écart avec le sujet : les messages 400 sont affichés sans le préfixe « Erreur : ».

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

Pour tester dans Swagger via la passerelle, une classe `OpenApiConfig` déclare le serveur `http://localhost:8888/<service>` dans historique-service et calcul-service.

| N° | Requête | Résultat | Capture |
|---|---|---|---|
| 1 | POST /historique-service/operations soustraction 10,4 | 201, résultat 6 | ![](captures/33_E1_POST_via_passerelle_soustraction_201.png) |
| 2 | GET /calcul-service/calcul/somme?a=2&b=3 | 200, 5 | ![](captures/35_E1_GET_calcul_somme_via_passerelle.png) |
| 3 | GET /historique-service/operations | 200 | ![](captures/34_E1_GET_operations_via_passerelle.png) |
| 4 | GET /actuator/gateway/routes | une route par service, aucun port gRPC dans les prédicats (le `grpc.port` apparaît seulement dans les métadonnées) | ![](captures/36_E1_actuator_gateway_routes.png) |
| Eureka : 4 services | | | ![](captures/37_E1_eureka_4_services.png) |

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

Ensuite : `calcul.max-operande=2000` remis dans le dépôt, commit, refresh des deux instances.

### E.3 : streaming serveur (`Table`)

Ajout de `rpc Table (CalculRequest) returns (stream CalculReponse);` dans les deux `.proto` et de `table()` dans `CalculGrpcService`. Postman (`produit`, a=7, b=10) affiche 10 réponses successives puis le statut 0 OK.

![](captures/44_E3_postman_Table_streaming_10_reponses.png)
 
---

## Réponses aux questions

### Partie A
1. **Contrat.** Le fichier `calcul.proto` joue ce rôle. Une incohérence est détectée à la **compilation** (protoc génère les mêmes classes dans les deux modules), pas à l'exécution.
2. **Port gRPC.** Eureka ne connaît que le port HTTP. calcul-service publie `grpc.port` en métadonnée et historique-service la lit avec `getMetadata()`. Si on l'oublie, la valeur de repli 9090 est utilisée et l'appel échoue (UNAVAILABLE).
3. **Client REST.** Non affecté : REST (Tomcat) et gRPC (Netty) sont sur deux ports. En microservices, le protocole interne peut évoluer sans toucher les clients.
4. **Où placer les réglages.** `spring.grpc.server.port` reste en local (propre à chaque instance, comme `server.port`). `eureka.instance.metadata-map.grpc.port=${spring.grpc.server.port}` va dans le dépôt, car chaque instance le résout avec sa propre valeur.

### Partie B
- **B.1.** Renuméroter un champ casse les clients déjà déployés : un client lit le mauvais champ, ou une valeur du mauvais type. Renommer sans changer le numéro est sans danger, car seul le numéro circule. **Règle :** on ne change jamais un numéro de champ ; on peut renommer ou ajouter un champ avec un nouveau numéro.
- **B.2.** Deux copies du `.proto` peuvent diverger. Solution : un module Maven `calcul-api` contenant seulement le `.proto` et le plugin protoc, dont dépendent les deux microservices.

### Partie C
- **C.1.** Les deux classes sont des portes d'entrée vers `Calculatrice`. Elles diffèrent par le format (texte REST ou Protobuf), la gestion d'erreurs (statut HTTP ou statut gRPC) et le test (Swagger ou Postman). La logique n'est pas dupliquée dans une classe. Limite et choix de l'opérateur, écrits deux fois, seraient mieux placés dans une classe de service commune (par exemple `CalculService`) appelée par les deux.
- **C.2.** Le message est dans le **statut** gRPC (description), pas dans un corps. Le client le lit par `e.getStatus().getDescription()`.
- **C.3.** Postman interroge le service de **réflexion** du serveur, qui décrit ses services et messages. En production, il vaut mieux la désactiver (elle expose le contrat et facilite l'exploration).

### Partie D
- **D.1.** L'alternance est identique à celle du TP4 (une instance sur deux). Un canal est créé par adresse distincte, donc deux canaux (9091 et 9093), réutilisés pour tous les appels.
- **D.2.** Avec la clé `grpc.prt`, le repli 9090 est utilisé : aucun serveur n'y écoute, d'où un 503 (code gRPC UNAVAILABLE).
- **D.3.** Changent : le champ client (Feign remplacé par `CalculGrpcClient`), les imports, la méthode `calculer` et la gestion d'erreurs. Disparaît : le `Double.parseDouble`, car la réponse est typée (`double`).
- **D.4.** Améliorations : réessayer sur une autre instance si le code est UNAVAILABLE ; activer le contrôle de santé côté client. Le LoadBalancer du TP4 avait un cache des instances et des réessais configurables.

### Partie E
- **E.1.** Pas possible avec Spring Cloud Gateway tel que configuré (il route du HTTP/1.1). Il faudrait un proxy HTTP/2 compatible gRPC (Envoy) ou gRPC-Web.
- **E.2.** `@Value` dans un bean `@RefreshScope` est lu à la création du bean (recréé au refresh). `Environment.getProperty` est lu à chaque appel et convient à un bean sans proxy. Inconvénient : coût de lecture pour une propriété appelée des milliers de fois par seconde.
- **E.3.** REST direct (client : navigateur/Swagger, contrat : annotations, adresse : URL), REST via OpenFeign (client : historique-service, contrat : interface, adresse : nom Eureka), gRPC (client : historique-service, contrat : `.proto`, adresse : annuaire + `grpc.port`). On supprimerait OpenFeign, remplacé par gRPC en interne.
- **E.4.** En REST il faudrait N requêtes ou SSE/WebSocket. Le streaming client servirait par exemple à envoyer une liste de nombres à additionner.

## Questions de synthèse (réponses courtes)
1. Voir les tableaux de ce README : contrat (B), format (C.5), transport (D.4), stub (D), instance (D.1), ports (C.4), erreurs (C.5, D.4), configuration (E.2).
2. POST 8888 puis passerelle (Eureka : HISTORIQUE-SERVICE), historique-service, `CalculGrpcClient` (Eureka : calcul-service, métadonnée `grpc.port`), gRPC Protobuf vers l'instance, réponse `CalculReponse`, puis 201 JSON jusqu'au client.
3. Nom de méthode, types de champs et noms de paramètres : le compilateur détecte ces écarts.
4. Le tour de rôle fait : choix alterné entre les instances. Il ne fait pas : cache, santé par instance, réessais, statistiques.
5. Eureka n'enregistre qu'un port ; `grpc.port` publie le port gRPC. Deux instances sur le même port gRPC : `Address already in use` pour la seconde.
6. `spring.grpc.server.port` : local. La métadonnée Eureka et `calcul.max-operande` : dépôt Git. La limite agit sans redémarrage grâce à la lecture dans l'`Environment` après `/actuator/refresh`.
7. Pour une opération `puissance` : `Calculatrice`, `CalculGrpcService` (case), `CalculController`, éventuellement `.proto` ; les fichiers générés sont seulement ceux du `.proto`.
8. REST/JSON : API publique et clients navigateur. gRPC : appels internes fréquents et streaming. Frontière : REST vers l'extérieur, gRPC à l'intérieur.
9. Côté serveur : `CalculGrpc.CalculImplBase` ; côté client : `CalculBlockingStub`. Les deux sont générées depuis `calcul.proto`.
10. `mvn clean package -DskipTests` à la racine, puis `java -jar` pour eureka, config, calcul (8081), calcul (`--server.port=8083 --spring.grpc.server.port=9093`), historique, gateway.
11. Pas de TLS (écoute possible : SSL bundles Spring Boot), pas d'authentification (Spring Security), réflexion activée (`spring.grpc.server.reflection.enabled=false`).
12. Seul le segment historique-service vers calcul-service change (OpenFeign/HTTP vers gRPC/Protobuf) ; la partie client vers passerelle vers historique-service reste en REST.
 