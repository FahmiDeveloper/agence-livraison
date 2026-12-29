import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../../../core/api.service';
import { ToastService } from '../../../core/toast.service';
import { PICKUP_STATUS_LABELS, PickupResponse, UserSummary } from '../../../core/models';
import { dateFR, errorMessage } from '../../../core/utils';
import { ModalComponent } from '../../../shared/ui';

@Component({
  selector: 'app-admin-pickups',
  standalone: true,
  imports: [FormsModule, ModalComponent],
  template: `
    <div class="page-head">
      <h1>Demandes de ramassage</h1>
      <div class="subtitle">Affectez un livreur aux collectes demandées par les expéditeurs</div>
    </div>
    <div class="card">
      <div class="card-header"><div class="card-title">{{ list().length }} demande(s)</div></div>
      @if (list().length) {
        <div class="table-wrap">
          <table>
            <thead><tr><th>Code</th><th>Client</th><th>Adresse</th><th>Date</th><th>Colis</th><th>Livreur</th><th>Statut</th><th>Actions</th></tr></thead>
            <tbody>
              @for (p of list(); track p.id) {
                <tr>
                  <td class="mono">{{ p.code }}</td>
                  <td><strong>{{ p.clientCompany || p.clientName }}</strong><div class="small muted">{{ p.clientPhone }}</div></td>
                  <td>{{ p.addressText }}, {{ p.cityGovernorate }}</td>
                  <td>{{ p.requestedDate }}</td>
                  <td>{{ p.parcelCount }}</td>
                  <td>{{ p.assignedCourierName || '—' }}</td>
                  <td><span class="badge" [class]="badge(p.status)">{{ labels[p.status] }}</span></td>
                  <td>
                    <div class="actions-cell">
                      @if (p.status === 'PENDING' || p.status === 'ASSIGNED') {
                        <button type="button" class="btn btn-primary btn-sm" (click)="openAssign(p)">Affecter</button>
                        <button type="button" class="btn btn-outline btn-sm" (click)="collect(p.id)">Collecté</button>
                        <button type="button" class="btn btn-ghost btn-sm" (click)="cancel(p.id)">Annuler</button>
                      } @else { <span class="small muted">{{ dateFR(p.collectedAt) }}</span> }
                    </div>
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      } @else {
        <div class="empty-state"><div class="empty-icon">🚚</div><h3>Aucune demande</h3></div>
      }
    </div>

    <app-modal [open]="!!target" [title]="'Affecter la collecte ' + (target?.code || '')" (close)="target = null">
      <div class="stack">
        <div class="field"><label>Livreur</label>
          <select [(ngModel)]="courierId">
            @for (c of couriers(); track c.id) { <option [ngValue]="c.id">{{ c.fullName }} — {{ c.assignedZone || 'Toutes zones' }}</option> }
          </select>
        </div>
        <div class="form-actions">
          <button type="button" class="btn btn-outline" (click)="target = null">Annuler</button>
          <button type="button" class="btn btn-primary" (click)="assign()">Confirmer</button>
        </div>
      </div>
    </app-modal>
  `
})
export class AdminPickupsComponent implements OnInit {
  private api = inject(ApiService);
  private toast = inject(ToastService);
  readonly list = signal<PickupResponse[]>([]);
  readonly couriers = signal<UserSummary[]>([]);
  readonly labels = PICKUP_STATUS_LABELS;
  readonly dateFR = dateFR;
  target: PickupResponse | null = null;
  courierId: number | null = null;

  ngOnInit() { this.load(); }
  load() {
    this.api.get<PickupResponse[]>('/pickups').subscribe(l => this.list.set(l));
    this.api.get<UserSummary[]>('/users/couriers').subscribe(c => this.couriers.set(c));
  }
  badge(status: string): string {
    return ({ PENDING: 'badge-amber', ASSIGNED: 'badge-blue', COLLECTED: 'badge-green', CANCELLED: 'badge-slate' } as Record<string, string>)[status] || 'badge-slate';
  }
  openAssign(p: PickupResponse) { this.target = p; this.courierId = p.assignedCourierId ?? this.couriers()[0]?.id ?? null; }
  assign() {
    if (!this.target || !this.courierId) return;
    this.api.patch(`/pickups/${this.target.id}/assign`, { courierId: this.courierId }).subscribe({
      next: () => { this.toast.success('Collecte affectée'); this.target = null; this.load(); },
      error: err => this.toast.error(errorMessage(err))
    });
  }
  collect(id: number) {
    this.api.patch(`/pickups/${id}/collected`).subscribe({
      next: () => { this.toast.success('Collecte confirmée'); this.load(); },
      error: err => this.toast.error(errorMessage(err))
    });
  }
  cancel(id: number) {
    this.api.patch(`/pickups/${id}/cancel`).subscribe({
      next: () => { this.toast.info('Collecte annulée'); this.load(); },
      error: err => this.toast.error(errorMessage(err))
    });
  }
}
