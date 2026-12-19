# Évaluation 2 — Refactoring de UniShop et API REST

**Auteur :** Kolsi Mahdi — DS Architecture logicielle, application UniShop

UniShop v2 : même application (mêmes pages, même base), réorganisée en **architecture en couches** et exposant ses
fonctionnalités métier via une **API REST JSON** (Jakarta REST 3.1 / Jersey 3.1, Tomcat 11).

## Architecture
```
            Navigateur (JSP)                      Clients REST (curl, Postman, BPMN…)
                  │                                          │
   web/  Servlets (contrôleurs minces)       api/  Ressources JAX-RS + DTO + ExceptionMappers
                  └──────────────┬───────────────────────────┘
                     service/  CatalogueService, CommandeService   ← règles métier, validation
                                 │ (interfaces)
                     repository/ ProduitRepository, CommandeRepository  ← ports de persistance
                                 │
                     repository/jdbc/  JdbcProduitRepository, JdbcCommandeRepository (transactions)
                                 │
                              MySQL 8
   domain/   Produit, Commande, LigneCommande, StatutCommande, NouvelleCommande   (aucune dépendance technique)
   config/   AppContext (racine de composition), DatabaseConfig (env > -D > db.properties)
   exception/ hiérarchie UniShopException avec code stable (RESSOURCE_INTROUVABLE, STOCK_INSUFFISANT…)
```

## Endpoints (`/UniShop/api`)
| Méthode | Chemin | Description | Codes |
|---|---|---|---|
| GET | `/produits?q=` | catalogue / recherche | 200 |
| GET | `/produits/{id}` | détail | 200, 404 |
| GET | `/produits/{id}/disponibilite?quantite=n` | stock suffisant ? | 200, 400, 404 |
| POST | `/produits` | créer | 201 + Location, 400 |
| PUT | `/produits/{id}` | modifier | 200, 400, 404 |
| GET | `/commandes` · `/commandes/{id}` | consulter | 200, 404 |
| POST | `/commandes` | commande multi-lignes, transactionnelle | 201, 400, 404, 409 |
| PUT | `/commandes/{id}/statut` | EN_ATTENTE→VALIDEE\|ANNULEE→… (ANNULEE réintègre le stock) | 200, 400, 409 |
| GET | `/health` | sonde | 200 |

Erreurs : `{"status":409,"code":"STOCK_INSUFFISANT","message":"…","path":"/commandes","timestamp":"…"}`.
Documentation interactive : `http://localhost:8080/UniShop/api-docs.html`.

## Construire, configurer, déployer
```bash
mvn clean package                      # compile + 30 tests unitaires -> target/UniShop.war
mysql --default-character-set=utf8mb4 -u root -p < database/unishop_db.sql
# Configuration sans toucher au WAR (ex. $CATALINA_HOME/bin/setenv.sh ou setenv.bat) :
export UNISHOP_DB_URL='jdbc:mysql://localhost:3306/unishop_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true'
export UNISHOP_DB_USER=unishop_user UNISHOP_DB_PASSWORD='UniShop#2026'
cp target/UniShop.war $CATALINA_HOME/webapps/ && $CATALINA_HOME/bin/startup.sh
```
Le pilote MySQL est maintenant embarqué dans le WAR.

## Tests
| Niveau | Outil | Contenu | Résultat |
|---|---|---|---|
| Unitaires (services) | JUnit 5 + dépôts en mémoire | validation, calcul du total, stock, transitions, idempotence | 17/17 |
| Couche REST | JerseyTest (conteneur en mémoire) | routage, codes HTTP, JSON ISO-8601, mappers d'erreurs, CORS | 13/13 |
| Intégration | `tests/api-tests.sh` (curl, Tomcat + MySQL réels) | 26 scénarios + **20 commandes concurrentes sur un stock de 12 → 12 acceptées, 8 refusées, aucune survente** | 27/27 |
| Manuel | `tests/UniShop-API.postman_collection.json`, `api-docs.html` | | |

Preuves : `preuves/*.jpg` (captures prises sur mon PC Windows, machine MAHDI) et `preuves/logs/`.
