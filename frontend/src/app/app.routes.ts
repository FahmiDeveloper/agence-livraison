import { Routes } from '@angular/router';
import { authGuard } from './core/auth.guard';
import { ShellComponent } from './layout/shell';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'track' },
  {
    path: 'login',
    loadComponent: () => import('./pages/login/login').then(m => m.LoginComponent)
  },
  {
    path: 'register',
    loadComponent: () => import('./pages/register/register').then(m => m.RegisterComponent)
  },
  {
    path: 'track',
    loadComponent: () => import('./pages/public-tracking/public-tracking').then(m => m.PublicTrackingComponent)
  },
  {
    path: 'track/:code',
    loadComponent: () => import('./pages/public-tracking/public-tracking').then(m => m.PublicTrackingComponent)
  },
  {
    path: 'client',
    canActivate: [authGuard('CLIENT')],
    component: ShellComponent,
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
      { path: 'dashboard', loadComponent: () => import('./pages/client/dashboard/client-dashboard').then(m => m.ClientDashboardComponent) },
      { path: 'parcels', loadComponent: () => import('./pages/client/parcels/client-parcels').then(m => m.ClientParcelsComponent) },
      { path: 'pickups', loadComponent: () => import('./pages/client/pickups/client-pickups').then(m => m.ClientPickupsComponent) },
      { path: 'finances', loadComponent: () => import('./pages/client/finances/client-finances').then(m => m.ClientFinancesComponent) },
      { path: 'account', loadComponent: () => import('./pages/client/account/client-account').then(m => m.ClientAccountComponent) }
    ]
  },
  {
    path: 'courier',
    canActivate: [authGuard('LIVREUR')],
    component: ShellComponent,
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'today' },
      { path: 'today', loadComponent: () => import('./pages/courier/today/courier-today').then(m => m.CourierTodayComponent) }
    ]
  },
  {
    path: 'admin',
    canActivate: [authGuard('ADMIN', 'AGENT')],
    component: ShellComponent,
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
      { path: 'dashboard', loadComponent: () => import('./pages/admin/dashboard/admin-dashboard').then(m => m.AdminDashboardComponent) },
      { path: 'parcels', loadComponent: () => import('./pages/admin/parcels/admin-parcels').then(m => m.AdminParcelsComponent) },
      { path: 'pickups', loadComponent: () => import('./pages/admin/pickups/admin-pickups').then(m => m.AdminPickupsComponent) },
      { path: 'finances', loadComponent: () => import('./pages/admin/finances/admin-finances').then(m => m.AdminFinancesComponent) },
      { path: 'pricing', canActivate: [authGuard('ADMIN')], loadComponent: () => import('./pages/admin/pricing/admin-pricing').then(m => m.AdminPricingComponent) },
      { path: 'users', loadComponent: () => import('./pages/admin/users/admin-users').then(m => m.AdminUsersComponent) },
      { path: 'audit', canActivate: [authGuard('ADMIN')], loadComponent: () => import('./pages/admin/audit/admin-audit').then(m => m.AdminAuditComponent) }
    ]
  },
  { path: '**', redirectTo: 'track' }
];
