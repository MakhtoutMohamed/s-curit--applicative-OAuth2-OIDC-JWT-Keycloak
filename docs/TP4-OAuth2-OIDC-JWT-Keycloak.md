# Securite Applicative OAuth2, OIDC, JWT avec Keycloak

## Objectif

Ce TP met en place une securite applicative basee sur OAuth2, OpenID Connect et JWT avec Keycloak 19. Le microservice `inventory-service` devient un Resource Server Spring Security qui valide les Access Tokens emis par Keycloak.

## Architecture

- Keycloak 19: serveur d'identite et d'autorisation.
- Realm: `ecom-realm`.
- Client confidentiel: `inventory-service`.
- Client public: `angular-client`.
- Utilisateurs:
  - `user1 / 1234` avec le role `USER`.
  - `admin1 / 1234` avec les roles `USER` et `ADMIN`.
- Microservice Spring: `inventory-service` sur `http://localhost:8081`.

## Partie 1 - Prise en main Keycloak

### 1. Telecharger et demarrer Keycloak 19

Le projet fournit un `docker-compose.yml` avec l'image officielle Keycloak 19:

```bash
docker compose up -d
```

Console d'administration:

```text
http://localhost:8080
```

Compte administrateur:

```text
login: admin
password: admin
```

Le realm est importe automatiquement depuis `keycloak/realm-export.json`.

### 2. Creer un compte Admin

Dans ce TP, le compte admin Keycloak est cree par les variables:

```text
KEYCLOAK_ADMIN=admin
KEYCLOAK_ADMIN_PASSWORD=admin
```

### 3. Creer une Realm

Realm cree automatiquement:

```text
ecom-realm
```

URL OpenID Connect Discovery:

```text
http://localhost:8080/realms/ecom-realm/.well-known/openid-configuration
```

### 4. Creer un client a securiser

Client confidentiel:

```text
client_id: inventory-service
client_secret: inventory-secret
access type: confidential
direct access grants: enabled
service accounts: enabled
```

Client public pour Angular:

```text
client_id: angular-client
access type: public
redirect URI: http://localhost:4200/*
web origin: http://localhost:4200
```

### 5. Creer des utilisateurs

Utilisateurs importes:

```text
user1 / 1234
admin1 / 1234
```

### 6. Creer des roles

Roles du realm:

```text
USER
ADMIN
```

### 7. Affecter les roles aux utilisateurs

```text
user1  -> USER
admin1 -> USER, ADMIN
```

## Tests Postman ou cURL

Endpoint token:

```text
http://localhost:8080/realms/ecom-realm/protocol/openid-connect/token
```

### Authentification avec mot de passe

Requete `POST`, body `x-www-form-urlencoded`:

```text
grant_type=password
client_id=inventory-service
client_secret=inventory-secret
username=user1
password=1234
```

Equivalent cURL:

```bash
curl -X POST http://localhost:8080/realms/ecom-realm/protocol/openid-connect/token ^
  -H "Content-Type: application/x-www-form-urlencoded" ^
  -d "grant_type=password" ^
  -d "client_id=inventory-service" ^
  -d "client_secret=inventory-secret" ^
  -d "username=user1" ^
  -d "password=1234"
```

La reponse contient notamment:

```text
access_token
expires_in
refresh_expires_in
refresh_token
token_type
scope
```

### Analyser les JWT Access Token et Refresh Token

Copier les tokens dans:

```text
https://jwt.io
```

Champs importants de l'Access Token:

```text
iss: http://localhost:8080/realms/ecom-realm
aud: account
preferred_username: user1
realm_access.roles: USER
azp: inventory-service
exp: date d'expiration
iat: date d'emission
```

Le Refresh Token sert a renouveler une session. Il a une duree de vie plus longue que l'Access Token et ne doit pas etre envoye aux APIs metier.

### Authentification avec Refresh Token

Requete `POST`, body `x-www-form-urlencoded`:

```text
grant_type=refresh_token
client_id=inventory-service
client_secret=inventory-secret
refresh_token=<REFRESH_TOKEN>
```

Equivalent cURL:

```bash
curl -X POST http://localhost:8080/realms/ecom-realm/protocol/openid-connect/token ^
  -H "Content-Type: application/x-www-form-urlencoded" ^
  -d "grant_type=refresh_token" ^
  -d "client_id=inventory-service" ^
  -d "client_secret=inventory-secret" ^
  -d "refresh_token=<REFRESH_TOKEN>"
```

### Authentification avec Client ID et Client Secret

Cette authentification utilise le grant `client_credentials` pour une communication machine-to-machine:

```text
grant_type=client_credentials
client_id=inventory-service
client_secret=inventory-secret
```

Equivalent cURL:

```bash
curl -X POST http://localhost:8080/realms/ecom-realm/protocol/openid-connect/token ^
  -H "Content-Type: application/x-www-form-urlencoded" ^
  -d "grant_type=client_credentials" ^
  -d "client_id=inventory-service" ^
  -d "client_secret=inventory-secret"
```

### Changer les parametres des tokens

Dans Keycloak:

```text
Realm settings -> Tokens
```

Parametres a modifier:

```text
Access Token Lifespan
SSO Session Idle
SSO Session Max
Refresh Token Max Reuse
```

Dans `keycloak/realm-export.json`, l'Access Token est configure a 300 secondes:

```json
"accessTokenLifespan": 300
```

## Partie 2 - Securiser le microservice Spring

### Configuration Spring

Le microservice valide les JWT avec l'issuer Keycloak:

```properties
spring.security.oauth2.resourceserver.jwt.issuer-uri=http://localhost:8080/realms/ecom-realm
```

Spring Security est configure dans:

```text
inventory-service/src/main/java/com/vogdo/inventoryservice/config/SecurityConfig.java
```

Regles de securite:

```text
/api/products/**              -> USER ou ADMIN
/api/products/admin/**        -> ADMIN
/h2-console/**                -> public pour le TP
```

### Demarrer le microservice

Depuis le dossier `inventory-service`:

```bash
mvn spring-boot:run
```

Ou avec le wrapper:

```bash
.\mvnw.cmd spring-boot:run
```

### Tester l'API securisee

Sans token:

```bash
curl http://localhost:8081/api/products
```

Resultat attendu:

```text
401 Unauthorized
```

Avec un token utilisateur:

```bash
curl http://localhost:8081/api/products ^
  -H "Authorization: Bearer <ACCESS_TOKEN>"
```

Resultat attendu:

```json
[
  {
    "id": 1,
    "name": "Computer",
    "price": 8500.0,
    "quantity": 8
  }
]
```

Endpoint profil JWT:

```bash
curl http://localhost:8081/api/products/profile ^
  -H "Authorization: Bearer <ACCESS_TOKEN>"
```

Endpoint admin:

```bash
curl http://localhost:8081/api/products/admin/report ^
  -H "Authorization: Bearer <ADMIN_ACCESS_TOKEN>"
```

Avec `user1`, le resultat attendu est:

```text
403 Forbidden
```

Avec `admin1`, le resultat attendu est:

```text
Rapport admin inventory-service
```

## Integration Angular

Le client Keycloak prevu pour Angular est:

```text
angular-client
```

Installation typique:

```bash
npm install keycloak-js
```

Exemple de configuration:

```typescript
import Keycloak from 'keycloak-js';

export const keycloak = new Keycloak({
  url: 'http://localhost:8080',
  realm: 'ecom-realm',
  clientId: 'angular-client'
});
```

Initialisation:

```typescript
keycloak.init({
  onLoad: 'login-required',
  pkceMethod: 'S256'
});
```

Appel du microservice:

```typescript
fetch('http://localhost:8081/api/products', {
  headers: {
    Authorization: `Bearer ${keycloak.token}`
  }
});
```

## Conclusion

Ce TP montre comment Keycloak joue le role d'Identity Provider OIDC, comment obtenir et analyser des JWT, puis comment securiser un microservice Spring avec un Resource Server OAuth2. Les roles Keycloak `USER` et `ADMIN` sont extraits du token JWT et transformes en autorites Spring `ROLE_USER` et `ROLE_ADMIN`.
