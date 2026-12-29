import { Component, computed, inject, signal } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../core/auth.service';
import { Role } from '../core/models';
import { initials } from '../core/utils';

interface NavItem {
  label: string;
  path: string;
  icon: string;
  roles?: Role[];
}

const NAV: NavItem[] = [
  { label: 'Tableau de bord', path: '/admin/dashboard', icon: '▤', roles: ['ADMIN', 'AGENT'] },
  { label: 'Colis & Réception Hub', path: '/admin/parcels', icon: '📦', roles: ['ADMIN', 'AGENT'] },
  { label: 'Demandes de ramassage', path: '/admin/pickups', icon: '🚚', roles: ['ADMIN', 'AGENT'] },
  { label: 'Caisse & Facturation', path: '/admin/finances', icon: '💰', roles: ['ADMIN', 'AGENT'] },
  { label: 'Zones & Tarification', path: '/admin/pricing', icon: '🏷️', roles: ['ADMIN'] },
  { label: 'Utilisateurs & Rôles', path: '/admin/users', icon: '👥', roles: ['ADMIN', 'AGENT'] },
  { label: "Journal d'audit", path: '/admin/audit', icon: '🛡️', roles: ['ADMIN'] },
  { label: 'Tableau de bord', path: '/client/dashboard', icon: '▤', roles: ['CLIENT'] },
  { label: 'Mes colis', path: '/client/parcels', icon: '📦', roles: ['CLIENT'] },
  { label: 'Mes ramassages', path: '/client/pickups', icon: '🚚', roles: ['CLIENT'] },
  { label: 'Finances & factures', path: '/client/finances', icon: '💰', roles: ['CLIENT'] },
  { label: 'Mon compte & RIB', path: '/client/account', icon: '👤', roles: ['CLIENT'] },
  { label: 'Ma tournée', path: '/courier/today', icon: '🛵', roles: ['LIVREUR'] }
];

@Component({
  selector: 'app-shell',
  standalone: true,
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  templateUrl: './shell.html',
  styleUrl: './shell.scss'
})
export class ShellComponent {
  readonly auth = inject(AuthService);
  readonly router = inject(Router);
  readonly mobileOpen = signal(false);
  readonly nav = computed(() => {
    const role = this.auth.user()?.role;
    return NAV.filter(i => !i.roles || (role && i.roles.includes(role)));
  });
  readonly spaceTitle = computed(() => {
    switch (this.auth.user()?.role) {
      case 'ADMIN': return 'Administration';
      case 'AGENT': return 'Dispatch / Back-office';
      case 'LIVREUR': return 'Espace Livreur';
      case 'CLIENT': return 'Portail Expéditeur';
      default: return 'ColisFlow';
    }
  });
  readonly avatar = computed(() => initials(this.auth.user()?.fullName || 'CF'));

  toggleMobile() { this.mobileOpen.update(v => !v); }
  closeMobile() { this.mobileOpen.set(false); }
  logout() { this.auth.logout(); }
}
