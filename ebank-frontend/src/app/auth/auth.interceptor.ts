import { HttpInterceptorFn } from '@angular/common/http';
import { from, switchMap } from 'rxjs';
import { keycloak } from './keycloak';
import { API_URL } from '../config';

// Ajoute le token Keycloak a chaque appel vers la gateway (et le renouvelle si besoin)
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  if (!req.url.startsWith(API_URL)) {
    return next(req);
  }
  return from(keycloak.updateToken(30)).pipe(
    switchMap(() => next(req.clone({
      setHeaders: { Authorization: `Bearer ${keycloak.token}` }
    })))
  );
};
