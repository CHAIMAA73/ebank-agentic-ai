import Keycloak from 'keycloak-js';

// Connexion au realm ebank-realm de Keycloak
export const keycloak = new Keycloak({
  url: 'http://localhost:8180',
  realm: 'ebank-realm',
  clientId: 'ebank-frontend'
});
