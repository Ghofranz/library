# Smart Library

### Library Management & Distributed Software Architecture

![Java](https://img.shields.io/badge/Java-21-ED8B00?style=flat-square&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.3.2-6DB33F?style=flat-square&logo=springboot&logoColor=white)
![RabbitMQ](https://img.shields.io/badge/RabbitMQ-Messaging-FF6600?style=flat-square&logo=rabbitmq&logoColor=white)
![OpenRewrite](https://img.shields.io/badge/OpenRewrite-Refactoring-17365D?style=flat-square)
![Maven](https://img.shields.io/badge/Maven-Build-C71A36?style=flat-square&logo=apachemaven)
![Bitbucket](https://img.shields.io/badge/Bitbucket-Pipelines-0052CC?style=flat-square&logo=bitbucket)

## Présentation

Smart Library est une application de gestion de bibliothèque fondée sur une architecture microservices Java et Spring Boot. Elle centralise la gestion du catalogue, des utilisateurs, des stocks, des emprunts et des notifications.

Le projet explore également la maintenabilité des applications distribuées à travers le refactoring automatisé, les tests de non-régression, les contrats d'API et l'intégration continue. Ces travaux sont concentrés sur le microservice de gestion des emprunts dans la branche `feature/code-quality`.

## Architecture

L'application comprend sept services métier et techniques exposés via une API Gateway, ainsi qu'un registre de services Eureka. Les échanges reposent sur REST pour les appels synchrones et RabbitMQ pour les notifications asynchrones.

```mermaid
flowchart TD
    C[Clients REST] --> G[API Gateway :8888]
    G --> A[Auth Service]
    G --> U[User Service]
    G --> B[Book Service]
    G --> I[Inventory Service]
    G --> L[Loan Service]
    G --> S[Search Service]
    G --> N[Notification Service]
    L -->|REST| B
    L -->|Publication| R[RabbitMQ]
    R -->|Consommation| N
    S -->|WebClient| B
    S -->|WebClient| I
    G -. Découverte .-> E[Eureka :8761]
```

| Module | Port | Responsabilité |
|---|---:|---|
| `discovery-server` | 8761 | Découverte et enregistrement des services |
| `api-gateway` | 8888 | Routage centralisé des requêtes |
| `auth-service` | 8081 | Authentification et génération de JWT |
| `book-service` | 8082 | Gestion du catalogue |
| `loan-service` | 8083 | Gestion des emprunts et retours |
| `notification-service` | 8084 | Notifications asynchrones |
| `user-service` | 8085 | Utilisateurs, rôles et statuts |
| `inventory-service` | 8086 | Gestion des stocks et exemplaires |
| `search-service` | 8087 | Recherche réactive et agrégation de données |

## Fonctionnalités principales

- Gestion du catalogue, des utilisateurs et des stocks.
- Gestion du cycle de vie des emprunts et vérification de la disponibilité des livres.
- Publication de notifications d'emprunt et de retour via RabbitMQ.
- Recherche multicritère avec agrégation des données du catalogue et de l'inventaire.
- Flux réactifs avec Spring WebFlux et Server-Sent Events.
- Authentification JWT et gestion des rôles.

## Qualité logicielle et refactoring automatisé

### OpenRewrite

Le module [loan-service](loan-service/) intègre le plugin Maven OpenRewrite et une recette déclarative personnalisée, [library.LoggingRefactoring](loan-service/rewrite.yml).

Cette recette s'appuie sur `SystemPrintToLogging` pour remplacer les instructions d'affichage console par une journalisation SLF4J. La configuration active également l'export des tables de résultats OpenRewrite.

Le code du service utilise notamment une journalisation paramétrée pour les erreurs de communication REST et les notifications RabbitMQ.

Depuis la racine du dépôt :

```bash
cd loan-service
mvn rewrite:dryRun
mvn rewrite:run
```

Le premier objectif permet d'examiner les transformations proposées avant de modifier les sources. Le second applique la recette configurée. Les changements peuvent ensuite être examinés avec `git diff` et validés par les tests.

### Tests automatisés

| Approche | Outils | Périmètre |
|---|---|---|
| Tests unitaires | JUnit 5, Mockito | Création et retour des emprunts, refus des demandes invalides, interactions REST et RabbitMQ |
| Tests comportementaux | Cucumber, Gherkin | Emprunt d'un livre disponible, indisponible ou inexistant |
| Tests de contrat | Spring Cloud Contract, Stub Runner | Compatibilité des échanges entre le catalogue et le service d'emprunts |
| Couverture du code | JaCoCo | Rapport de couverture du module loan-service |

Les tests unitaires isolent les dépendances du service métier avec Mockito. Les tests de contrat utilisent des stubs générés à partir des contrats du service catalogue.

### Validation du refactoring

La démarche de validation consiste à établir un état de référence avec les tests, examiner les transformations OpenRewrite, appliquer les modifications, puis relancer le build et les tests.

```mermaid
flowchart LR
    A[Tests de référence] --> B[OpenRewrite dry run]
    B --> C[Revue des modifications]
    C --> D[Application de la recette]
    D --> E[Build et tests]
    E --> F[Rapports de couverture et de tests]
```

Ce schéma décrit la démarche de validation ; les étapes OpenRewrite ne sont pas exécutées automatiquement par le pipeline CI actuel.

## Intégration continue

Le fichier [bitbucket-pipelines.yml](bitbucket-pipelines.yml) définit un pipeline dédié au service d'emprunts avec Maven 3.9.9 et Java 21.

Le pipeline est configuré pour exécuter :

```bash
cd loan-service
mvn clean verify -Deureka.client.enabled=false
```

Les rapports suivants sont déclarés comme artefacts :

| Rapport | Emplacement dans le dépôt |
|---|---|
| JaCoCo | `loan-service/target/site/jacoco/` |
| Cucumber | `loan-service/target/cucumber-report.html` |

Les tests consommateurs Spring Cloud Contract utilisent des stubs locaux. Sur un environnement Maven vierge, il faut générer et installer les stubs du module `book-service` avant d'exécuter ces tests. Cette préparation n'est pas encore incluse dans le pipeline actuel.

## Stack technique

| Domaine | Technologies |
|---|---|
| Backend | Java 21, Spring Boot 3.3.2, Spring Data JPA |
| Architecture distribuée | Spring Cloud 2023.0.3, Eureka, Spring Cloud Gateway |
| Communication | REST, RestTemplate, WebClient, RabbitMQ |
| Programmation réactive | Spring WebFlux, Mono, Flux, SSE |
| Sécurité | Spring Security, JWT |
| Persistance | H2 |
| Refactoring | OpenRewrite, SLF4J |
| Tests | JUnit 5, Mockito, Cucumber, Gherkin, Spring Cloud Contract, JaCoCo |
| Build et infrastructure | Maven, Docker, Bitbucket Pipelines |

## Exécution locale

### Prérequis

Java 21, Maven 3.8+ et Docker.

```bash
git clone -b feature/code-quality https://github.com/Ghofranz/library.git
cd library
docker run -d --name library-rabbitmq -p 127.0.0.1:5672:5672 -p 127.0.0.1:15672:15672 rabbitmq:management
```

Démarrer `discovery-server` en premier, puis les autres modules dans des terminaux séparés avec `mvn spring-boot:run` depuis leurs répertoires respectifs. Démarrer le catalogue avant de tester les emprunts.

- Eureka : http://localhost:8761
- API Gateway : http://localhost:8888
- Interface RabbitMQ : http://localhost:15672

Les configurations locales et les comptes de démonstration ne sont pas destinés à un déploiement en production.

### Exécuter les tests

Depuis la racine du dépôt :

```bash
mvn -f book-service/pom.xml clean install -Deureka.client.enabled=false
mvn -f loan-service/pom.xml clean verify -Deureka.client.enabled=false
```

L'installation du module producteur prépare les stubs utilisés par les tests de contrat du consommateur. Selon la configuration locale, les tests de contexte Spring peuvent nécessiter des services d'infrastructure disponibles.

### API principales

Les requêtes passent par la Gateway sur le port 8888. Fournir un jeton Bearer pour les routes protégées.

| Méthode | Route | Fonction |
|---|---|---|
| POST | `/auth/login` | Authentification |
| GET | `/books` | Catalogue |
| GET | `/inventory/public/check/{bookId}` | Disponibilité du stock |
| POST | `/loans` | Création d'un emprunt |
| PUT | `/loans/{id}/return` | Retour d'un livre |
| GET | `/search/query?q=...` | Recherche |
| GET | `/notifications` | Notifications |

Pour les scénarios de démonstration détaillés, consulter [DEMO_GUIDE.md](DEMO_GUIDE.md).

## Auteur

**Ghofran Zouaghi** — Élève ingénieure en Génie Logiciel

[Profil GitHub](https://github.com/Ghofranz)
