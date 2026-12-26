import { Routes } from '@angular/router';
import { roleGuard, homeRedirectGuard } from './auth/role.guard';
import { ClientSpace } from './client/client-space/client-space';
import { ConseillerSpace } from './conseiller/conseiller-space/conseiller-space';
import { NoRole } from './no-role/no-role';

// Un espace isole par role : /client pour CLIENT, /conseiller pour CONSEILLER
export const routes: Routes = [
  { path: '', pathMatch: 'full', canActivate: [homeRedirectGuard], component: NoRole },
  { path: 'client', canActivate: [roleGuard('CLIENT')], component: ClientSpace },
  { path: 'conseiller', canActivate: [roleGuard('CONSEILLER')], component: ConseillerSpace },
  { path: '**', redirectTo: '' }
];
