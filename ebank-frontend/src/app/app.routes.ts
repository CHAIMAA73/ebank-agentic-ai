import { Routes } from '@angular/router';
import { roleGuard, homeRedirectGuard } from './auth/role.guard';
import { ClientSpace } from './client/client-space/client-space';
import { NewCredit } from './client/new-credit/new-credit';
import { MyCredits } from './client/my-credits/my-credits';
import { MyNotifications } from './client/my-notifications/my-notifications';
import { TelegramLink } from './client/telegram-link/telegram-link';
import { ConseillerSpace } from './conseiller/conseiller-space/conseiller-space';
import { Requests } from './conseiller/requests/requests';
import { Dashboard } from './conseiller/dashboard/dashboard';
import { NoRole } from './no-role/no-role';

// Un espace isole par role : /client pour CLIENT, /conseiller pour CONSEILLER
export const routes: Routes = [
  { path: '', pathMatch: 'full', canActivate: [homeRedirectGuard], component: NoRole },
  {
    path: 'client',
    canActivate: [roleGuard('CLIENT')],
    component: ClientSpace,
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'nouvelle-demande' },
      { path: 'nouvelle-demande', component: NewCredit },
      { path: 'mes-demandes', component: MyCredits },
      { path: 'notifications', component: MyNotifications },
      { path: 'telegram', component: TelegramLink }
    ]
  },
  {
    path: 'conseiller',
    canActivate: [roleGuard('CONSEILLER')],
    component: ConseillerSpace,
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'demandes' },
      { path: 'demandes', component: Requests },
      { path: 'tableau-de-bord', component: Dashboard }
    ]
  },
  { path: '**', redirectTo: '' }
];
