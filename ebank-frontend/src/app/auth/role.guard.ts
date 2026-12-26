import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';

// Autorise l'acces a un espace seulement si l'utilisateur a le role demande
export const roleGuard = (role: string): CanActivateFn => () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  return auth.hasRole(role) ? true : router.createUrlTree(['/']);
};

// A l'arrivee sur l'application : redirige vers l'espace correspondant au role
export const homeRedirectGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  if (auth.hasRole('CONSEILLER')) return router.createUrlTree(['/conseiller']);
  if (auth.hasRole('CLIENT')) return router.createUrlTree(['/client']);
  return true;
};
