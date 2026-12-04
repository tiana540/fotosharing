# FotoSharing

Application web de partage de photos, albums, commentaires et gestion des droits construite avec **Spring Boot**, **Spring Security**, **Thymeleaf** et **MariaDB**.

## Prérequis

* **Git**
* **Java 17+** (et Maven Wrapper `./mvnw` / `.\mvnw.cmd`)
* **Podman** (recommandé sous Fedora / Linux) ou **Docker** + Compose (`docker compose` / `podman compose`)

## 1. Préparer la configuration (commun à tous les OS)

1. Cloner le dépôt et se placer dans le dossier du projet :

   ```bash
   git clone <url-du-depot>
   cd fotosharing
   ```

2. Créer le fichier `.env` à partir du modèle `.env.example` et renseigner les variables (`DB_PASSWORD`, `DB_ROOT_PASSWORD`, `ADMIN_PASSWORD`, `DB_NAME`, `DB_USER`, etc.) :

   * **Linux (Fedora / Ubuntu / Debian) & macOS :**

     ```bash
     cp .env.example .env
     ```

   * **Windows (PowerShell) :**

     ```powershell
     Copy-Item .env.example .env
     ```

3. Vérifiez que `.env` et `storage/` sont bien ignorés dans `.gitignore` afin de ne pas versionner de secrets ni de fichiers générés localement.

## 2. Lancer la stack complète en conteneurs (recommandé)

Le fichier `compose.yaml` démarre **MariaDB (`db`)** et l'application **Spring Boot (`app`)** avec persistance des données (`db_data`) et des images (`./storage`).

### Cas A : Linux (Fedora — Podman ou Docker)

Sous Fedora, `docker compose` s'appuie souvent sur `podman-compose`, et **SELinux** est géré via `:z` sur les montages de volumes.

1. **Démarrer la base et l'application :**

   ```bash
   docker compose up --build -d
   docker compose ps
   ```

   *(Si le port `3306` est déjà occupé par un ancien pod/conteneur : `docker compose down` puis `podman ps -a` / `podman pod ls` pour nettoyer).*

2. **Reconstruire uniquement l'application après modification du code (`src/`, `pom.xml`, etc.) :**

   ```bash
   docker compose up --build -d app
   ```

3. **Consulter les logs :**

   ```bash
   docker compose logs -f app
   # ou pour la base :
   docker compose logs -f db
   ```

### Cas B : macOS (Docker Desktop ou Podman Desktop)

1. **Démarrer Docker Desktop / Podman Desktop, puis lancer la stack :**

   ```bash
   docker compose up --build -d
   docker compose ps
   ```

2. **Mettre à jour l'application après modification du code :**

   ```bash
   docker compose up --build -d app
   ```

3. **Consulter les logs :**

   ```bash
   docker compose logs -f app
   ```

### Cas C : Windows (PowerShell)

1. **Démarrer Docker Desktop (ou Podman Desktop), puis lancer la stack :**

   ```powershell
   docker compose up --build -d
   docker compose ps
   ```

2. **Mettre à jour l'application après modification du code :**

   ```powershell
   docker compose up --build -d app
   ```

3. **Consulter les logs :**

   ```powershell
   docker compose logs -f app
   ```

## 3. Lancer l'application en local avec Maven (optionnel pour le dev)

Si vous préférez lancer Spring Boot directement hors conteneur tout en gardant MariaDB dans `compose.yaml` :

* **Linux / macOS :**

  ```bash
  chmod +x mvnw
  set -a && source .env && set +a
  ./mvnw spring-boot:run
  ```

* **Windows (PowerShell) :**

  ```powershell
  Get-Content .env | ForEach-Object {
    if ($_ -match '^\s*([^#][^=]+)=(.*)$') {
      [System.Environment]::SetEnvironmentVariable($matches[1].Trim(), $matches[2].Trim(), "Process")
    }
  }
  .\mvnw.cmd spring-boot:run
  ```

* **Lancer les tests unitaires et d'intégration :**

  ```bash
  ./mvnw test
  ```

  *(Sous Windows PowerShell : `.\mvnw.cmd test`).*

## 4. Partager sur le réseau local (multi-postes)

* **Accès direct à l'application hébergée sur votre machine :**
  1. Récupérez l'adresse IP locale de la machine hôte (`ip -br addr` sous Linux, `ipconfig` sous Windows).
  2. Assurez-vous que le port `8080/tcp` (et `3306/tcp` si besoin) est autorisé dans le pare-feu (`firewalld` sous Fedora).
  3. Sur l'autre ordinateur du même réseau, ouvrez `http://<ip-de-la-machine-hote>:8080` dans le navigateur.

* **Chaque poste en autonomie :** chaque machine récupère le dépôt, copie `.env.example` en `.env`, renseigne ses variables et lance `docker compose up --build -d`.

## 5. Accès et arrêt

* **URL de l'application :** `http://localhost:8080`
* **Arrêter les conteneurs (en conservant les volumes de données) :**

  ```bash
  docker compose down
  ```

* **Repartir de zéro (supprime les volumes associés au Compose) :**

  ```bash
  docker compose down -v
  ```