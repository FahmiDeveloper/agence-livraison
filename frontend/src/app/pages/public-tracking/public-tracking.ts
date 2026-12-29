import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { AgencyInfo, ParcelStatus, PublicTrackingResponse } from '../../core/models';
import { AuthService } from '../../core/auth.service';
import { dateTimeFR, errorMessage, money } from '../../core/utils';
import { StatusBadgeComponent } from '../../shared/ui';

@Component({
  selector: 'app-public-tracking',
  standalone: true,
  imports: [FormsModule, RouterLink, StatusBadgeComponent],
  templateUrl: './public-tracking.html',
  styleUrl: './public-tracking.scss'
})
export class PublicTrackingComponent implements OnInit {
  private api = inject(ApiService);
  private route = inject(ActivatedRoute);
  private router = inject(Router);
  readonly auth = inject(AuthService);

  code = '';
  readonly loading = signal(false);
  readonly error = signal('');
  readonly result = signal<PublicTrackingResponse | null>(null);
  readonly agency = signal<AgencyInfo | null>(null);
  readonly money = money;
  readonly dateTimeFR = dateTimeFR;

  readonly demoCodes = ['CF-2026-000101', 'CF-2026-000102', 'CF-2026-000103'];
  readonly steps = [
    { key: 'EN_ATTENTE', label: 'Créé', icon: '📝' },
    { key: 'RAMASSE', label: 'Ramassé', icon: '🤝' },
    { key: 'AU_DEPOT', label: 'Au dépôt', icon: '🏢' },
    { key: 'EN_COURS_LIVRAISON', label: 'En tournée', icon: '🚚' },
    { key: 'LIVRE', label: 'Livré', icon: '✅' }
  ];

  ngOnInit() {
    this.api.get<AgencyInfo>('/public/info').subscribe({
      next: a => this.agency.set(a),
      error: () => {}
    });
    this.route.paramMap.subscribe(p => {
      const code = p.get('code');
      if (code) {
        this.code = code;
        this.track();
      }
    });
  }

  tryDemo(c: string) {
    this.code = c;
    this.track();
  }

  stepIndex(status: ParcelStatus): number {
    switch (status) {
      case 'EN_ATTENTE': return 0;
      case 'RAMASSE': return 1;
      case 'AU_DEPOT': return 2;
      case 'EN_COURS_LIVRAISON':
      case 'REPORTE':
      case 'INJOIGNABLE':
      case 'RETOUR_EN_COURS': return 3;
      case 'LIVRE':
      case 'PAYE': return 4;
      case 'RETOURNE_EXPEDITEUR': return 2;
      default: return 0;
    }
  }

  isReturnStatus(status: ParcelStatus): boolean {
    return status === 'RETOUR_EN_COURS' || status === 'RETOURNE_EXPEDITEUR';
  }

  track() {
    const c = this.code.trim().toUpperCase();
    if (!c) return;
    this.loading.set(true);
    this.error.set('');
    this.result.set(null);
    this.api.get<PublicTrackingResponse>(`/public/tracking/${encodeURIComponent(c)}`).subscribe({
      next: r => {
        this.loading.set(false);
        this.result.set(r);
        this.router.navigate(['/track', c], { replaceUrl: true });
      },
      error: err => {
        this.loading.set(false);
        this.error.set(errorMessage(err));
      }
    });
  }
}
