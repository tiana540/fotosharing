# FotoSharing

Application web de partage de photos, albums, commentaires et gestion des droits construite avec **Spring Boot**, **Spring Security**, **Thymeleaf** et **MariaDB**.

## Prérequis

* **Git**
* **Java 17+** (et Maven Wrapper `./mvnw` / `.\mvnw.cmd`)
* **Podman** (recommandé sous Fedora / Linux) ou **Docker** + Compose (`docker compose` / `podman compose`)

---

## 1. Préparer la configuration (commun à tous les OS)

1. Cloner le dépôt et se placer dans le dossier du projet :
   ```bash
   git clone <url-du-depot>
   cd fotosharing
   ```

2. Créer le fichier `.env` à partir du modèle `.env.example` et renseigner les secrets (`DB_PASSWORD`, `DB_ROOT_PASSWORD`, `ADMIN_PASSWORD`, etc.) :

   * **Linux (Fedora / Ubuntu / Debian) & macOS :**
     ```bash
     cp .env.example .env
     ```
   * **Windows (PowerShell) :**
     ```powershell
     Copy-Item .env.example .env
     ```


---

## 2. Lancer l'application selon votre OS

### Cas A : Linux (Fedora — Podman ou Docker)

Sous Fedora, `docker compose` appelle souvent `podman-compose` en arrière-plan, et **SELinux** peut bloquer les montages de volumes si `:z` n'est pas précisé.

1. **Rendre le wrapper Maven exécutable (une seule fois) :**
   ```bash
   chmod +x mvnw
   ```

2. **Lancer la base de données MariaDB (et/ou les services du `compose.yaml`) :**
   ```bash
   docker compose up --build -d
   docker compose ps
   ```
   *(Si le port `3306` est déjà occupé par un ancien pod/conteneur : `docker compose down` puis `podman ps -a` / `podman pod ls` pour nettoyer).*

3. **Charger les variables d'environnement et lancer l'application Spring Boot en local :**
   ```bash
   set -a && source .env && set +a
   ./mvnw spring-boot:run
   ```

4. **Lancer les tests :**
   ```bash
   ./mvnw test
   ```

5. **Consulter les logs :**
   * Logs de l'application : dans le terminal où tourne `./mvnw spring-boot:run` (ou dans l'onglet **Run** / **Services** d'IntelliJ IDEA).
   * Logs de la base en conteneur :
     ```bash
     docker compose logs -f db
     ```

---

### Cas B : macOS (Docker Desktop ou Podman Desktop)

1. **Rendre le wrapper Maven exécutable (une seule fois) :**
   ```bash
   chmod +x mvnw
   ```

2. **Démarrer Docker Desktop / Podman Desktop, puis lancer la base / la stack :**
   ```bash
   docker compose up --build -d
   docker compose ps
   ```

3. **Charger `.env` et lancer l'application :**
   ```bash
   set -a && source .env && set +a
   ./mvnw spring-boot:run
   ```

4. **Lancer les tests :**
   ```bash
   ./mvnw test
   ```

---

### Cas C : Windows (PowerShell)

1. **Démarrer Docker Desktop (ou Podman Desktop), puis lancer la base / la stack :**
   ```powershell
   docker compose up --build -d
   docker compose ps
   ```

2. **Charger les variables de `.env` dans la session PowerShell courante et lancer l'application :**
   ```powershell
   Get-Content .env | ForEach-Object {
     if ($_ -match '^\s*([^#][^=]+)=(.*)$') {
       [System.Environment]::SetEnvironmentVariable($matches[1].Trim(), $matches[2].Trim(), "Process")
     }
   }
   .\mvnw.cmd spring-boot:run
   ```

3. **Lancer les tests :**
   ```powershell
   .\mvnw.cmd test
   ```

---

## 3. Tester sur plusieurs ordinateurs

* **Chaque poste en autonomie :** chaque machine clone le dépôt, copie `.env.example` en `.env`, démarre ses conteneurs avec `docker compose up --build -d` et lance l'application.
* **Accès à une base MariaDB sur le réseau local :**
  1. Sur la machine hébergeant la base, vérifier l'IP locale (`ip -br addr` sous Linux, `ipconfig` sous Windows) et s'assurer que le port `3306` est accessible sur le réseau local (pare-feu autorisé temporairement si nécessaire).
  2. Vérifier que l'utilisateur MariaDB autorise la connexion depuis l'IP du poste distant ou `%`.
  3. Sur les autres machines, régler `DB_HOST=<ip-de-la-machine-hote>` et `DB_PASSWORD=<mot-de-passe>` dans `.env` avant de démarrer l'application.

---

## 4. Accès, maintenance et arrêt

* **URL de l'application :** `http://localhost:8080`
* **Arrêter les conteneurs (en conservant les volumes de données) :**
  ```bash
  docker compose down
  ```
* **Répartir de zéro (supprime les volumes associés au Compose) :**
  ```bash
  docker compose down -v
  ```