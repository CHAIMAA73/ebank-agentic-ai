import { bootstrapApplication } from '@angular/platform-browser';
import { appConfig } from './app/app.config';
import { App } from './app/app';
import { keycloak } from './app/auth/keycloak';

// Connexion obligatoire avec Keycloak avant de demarrer l'application
keycloak.init({ onLoad: 'login-required', pkceMethod: 'S256', checkLoginIframe: false })
  .then(() => bootstrapApplication(App, appConfig))
  .catch(err => console.error('Echec de la connexion a Keycloak', err));
