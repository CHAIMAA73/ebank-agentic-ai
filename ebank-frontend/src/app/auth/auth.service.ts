import { Injectable } from '@angular/core';
import { keycloak } from './keycloak';

// Informations sur l'utilisateur connecte, lues dans son token Keycloak
@Injectable({ providedIn: 'root' })
export class AuthService {

  get username(): string {
    return keycloak.tokenParsed?.['preferred_username'] ?? '';
  }

  get fullName(): string {
    const t = keycloak.tokenParsed;
    return t ? `${t['given_name'] ?? ''} ${t['family_name'] ?? ''}`.trim() : '';
  }

  hasRole(role: string): boolean {
    return keycloak.hasRealmRole(role);
  }

  get roleLabel(): string {
    if (this.hasRole('CONSEILLER')) return 'Conseiller';
    if (this.hasRole('CLIENT')) return 'Client';
    return 'Aucun role';
  }

  logout(): void {
    keycloak.logout({ redirectUri: window.location.origin });
  }
}
