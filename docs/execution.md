# Execution

[← Back to README](../README.md)

This page explains how to run the published version of Kombo, without cloning the repository or building anything. To run the application from the code, see [Running and editing the code](development-guide.md#running-and-editing-the-code) in the development guide.

## Requirements

Only Docker is needed:

- **Windows and macOS:** [Docker Desktop](https://docs.docker.com/desktop/), which includes Docker Compose.
- **Linux:** [Docker Engine](https://docs.docker.com/engine/install/) and the [Docker Compose plugin](https://docs.docker.com/compose/install/linux/).

## Running the application

The application is published in DockerHub as a Docker Compose file ([`deliaml10/kombo-compose`](https://hub.docker.com/r/deliaml10/kombo-compose/tags)) that runs the application ([`deliaml10/kombo`](https://hub.docker.com/r/deliaml10/kombo/tags)), a MySQL 8.4 database and, from version 0.2, a test email server (Mailpit). Run it from any folder:

```
docker compose -f oci://docker.io/deliaml10/kombo-compose:latest up -d
```

- `latest` is the last published version. To run a specific version, use its tag instead (the tags are listed in DockerHub and in the [changelog](../CHANGELOG.md)), for example `kombo-compose:0.1`.
- The first time, Docker downloads the images, so it takes a few minutes. The application is ready when `docker compose -f oci://docker.io/deliaml10/kombo-compose:latest ps` shows all the containers running.

Open **https://localhost**. The certificate is self-signed (it is generated when the container starts for the first time), so the browser shows a warning: choose *Advanced* → *Continue to localhost*.

The command works with the default configuration, which is only meant to try the application on your own computer. To change the passwords and keys, create a `.env` file and add `--env-file .env` to the command (`docker compose --env-file .env -f oci://...`). The variables are described in [Configuration](development-guide.md#configuration-environment-variables) (`KOMBO_DB_PASSWORD`, `KOMBO_ADMIN_PASSWORD_HASH`, `KOMBO_JWT_SECRET` and `KOMBO_SSL_KEY_STORE_PASSWORD`).

## Sample data and users

The first time the application starts with an empty database, it loads sample data:

- The menu: 9 products (burgers, sides, drinks and desserts) with their pictures and ingredients, and 3 kombos (*Kombo clásico*, *Kombo de pollo* and *Kombo familiar*).
- 15 ingredients with their stock.
- 4 orders in every status (in preparation, ready, delivered and cancelled).
- One user of each role:

| Role | Email | Password |
| :--- | :--- | :--- |
| Customer | `customer@kombo.com` | `customer` |
| Employee | `employee@kombo.com` | `employee` |
| Administrator | `admin@kombo.com` | `admin` |

Anonymous users can see the menu and place orders without logging in, and new customers can sign up. From version 0.2 every new user receives a welcome email: by default it is not delivered, it is shown at http://localhost:8025 (to send real emails, see the `KOMBO_MAIL_*` variables in [Configuration](development-guide.md#configuration-environment-variables)).

## Running without the sample data

To start with an empty database (and to restart the application without changing the database), set `KOMBO_SAMPLEDATA_ENABLED` to `false`, in the `.env` file (with `--env-file .env`) or in the command:

```
# Linux and macOS
KOMBO_SAMPLEDATA_ENABLED=false docker compose -f oci://docker.io/deliaml10/kombo-compose:latest up -d

# Windows PowerShell
$env:KOMBO_SAMPLEDATA_ENABLED="false"; docker compose -f oci://docker.io/deliaml10/kombo-compose:latest up -d
```

Without sample data, only the administrator exists; the administrator creates the products and the employees.

## Stopping the application

```
docker compose -f oci://docker.io/deliaml10/kombo-compose:latest down      # the data is kept
docker compose -f oci://docker.io/deliaml10/kombo-compose:latest down -v   # also deletes the data
```

## Deployment on an external server

The same Compose file runs the application on a server or a virtual machine of a cloud provider:

1. Create a Linux machine with a public IP address, connect to it with SSH and install Docker Engine and the Docker Compose plugin.
2. Open the port 443 (HTTPS) in the firewall of the machine or of the cloud provider.
3. Create a folder with a `.env` file with your own values: a strong `KOMBO_DB_PASSWORD`, `KOMBO_SSL_KEY_STORE_PASSWORD` and `KOMBO_JWT_SECRET` (for example `openssl rand -base64 48`), and the BCrypt hash of the administrator password in `KOMBO_ADMIN_PASSWORD_HASH` (how to generate it is in [Configuration](development-guide.md#configuration-environment-variables)). Never use the default values on a server.
4. From that folder, run the command of a specific version, so that the server does not change by itself:

   ```
   docker compose --env-file .env -f oci://docker.io/deliaml10/kombo-compose:<version> up -d
   ```

5. Open `https://<IP or domain of the server>`. The data of the database is kept in a Docker volume, so it is not lost when the application is updated: to update it, run the same command with the new version.

The application uses a self-signed certificate, so the browser shows a warning. To use a valid certificate (for example from Let's Encrypt), mount its PKCS12 keystore with the alias `kombo` in `/app/certs/kombo-keystore.p12` of the `app` container.
