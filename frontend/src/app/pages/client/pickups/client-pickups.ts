import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../../../core/api.service';
import { ToastService } from '../../../core/toast.service';
import { PICKUP_STATUS_LABELS, PickupAddressResponse, PickupResponse } from '../../../core/models';
import { dateTimeFR, errorMessage, todayISO } from '../../../core/utils';
import { ModalComponent } from '../../../shared/ui';

@Component({
  selector: 'app-client-pickups',
  standalone: true,
  imports: [FormsModule, ModalComponent],
  template: `
    <div class="page-head between">
      <div><h1>Mes demandes de ramassage</h1><div class="subtitle">Demandez le passage d'un livreur chez l'expéditeur</div></div>
      <button type="button" class="btn btn-primary" (click)="showCreate = true">+ Nouvelle demande</button>
    </div>

    <div class="card">
      <div class="card-header"><div class="card-title">{{ list().length }} demande(s)</div></div>
      @if (list().length) {
        <div class="table-wrap">
          <table>
            <thead><tr><th>Code</th><th>Adresse</th><th>Date souhaitée</th><th>Colis</th><th>Livreur</th><th>Statut</th><th>Action</th></tr></thead>
            <tbody>
              @for (p of list(); track p.id) {
                <tr>
                  <td class="mono">{{ p.code }}</td>
                  <td><strong>{{ p.addressLabel || 'Ramassage' }}</strong><div class="small muted">{{ p.addressText }}, {{ p.cityGovernorate }}</div></td>
                  <td>{{ p.requestedDate }}</td>
                  <td>{{ p.parcelCount }}</td>
                  <td>{{ p.assignedCourierName || '—' }}</td>
                  <td><span class="badge" [class]="badge(p.status)">{{ labels[p.status] }}</span></td>
                  <td>
                    @if (p.status === 'PENDING') {
                      <button type="button" class="btn btn-outline btn-sm" (click)="cancel(p.id)">Annuler</button>
                    } @else { <span class="muted small">{{ dateTimeFR(p.collectedAt) }}</span> }
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      } @else {
        <div class="empty-state"><div class="empty-icon">🚚</div><h3>Aucune demande de ramassage</h3><p>Déclenchez une collecte en un clic dès que vos colis sont prêts.</p></div>
      }
    </div>

    <app-modal [open]="showCreate" title="Demander un ramassage" (close)="showCreate = false">
      <form (ngSubmit)="submit()" class="stack">
        <div class="field"><label>Adresse de ramassage</label>
          <select [(ngModel)]="form.pickupAddressId" name="pickupAddressId">
            <option [ngValue]="null">— Adresse par défaut —</option>
            @for (a of addresses(); track a.id) { <option [ngValue]="a.id">{{ a.label }} — {{ a.address }}, {{ a.cityGovernorate }}</option> }
          </select>
        </div>
        <div class="form-grid">
          <div class="field"><label>Date souhaitée <span class="req">*</span></label><input type="date" [(ngModel)]="form.requestedDate" name="requestedDate" required /></div>
          <div class="field"><label>Nombre de colis prêts</label><input type="number" min="1" [(ngModel)]="form.parcelCount" name="parcelCount" /></div>
        </div>
        <div class="field"><label>Notes pour le livreur</label><textarea [(ngModel)]="form.notes" name="notes"></textarea></div>
        <div class="form-actions">
          <button type="button" class="btn btn-outline" (click)="showCreate = false">Annuler</button>
          <button type="submit" class="btn btn-primary">Envoyer la demande</button>
        </div>
      </form>
    </app-modal>
  `
})
export class ClientPickupsComponent implements OnInit {
  private api = inject(ApiService);
  private toast = inject(ToastService);
  readonly list = signal<PickupResponse[]>([]);
  readonly addresses = signal<PickupAddressResponse[]>([]);
  readonly labels = PICKUP_STATUS_LABELS;
  readonly dateTimeFR = dateTimeFR;
  showCreate = false;
  form = { pickupAddressId: null as number | null, requestedDate: todayISO(), parcelCount: 1, notes: '' };

  ngOnInit() { this.load(); }

  load() {
    this.api.get<PickupResponse[]>('/pickups').subscribe(l => this.list.set(l));
    this.api.get<PickupAddressResponse[]>('/pickup-addresses').subscribe(a => this.addresses.set(a));
  }

  badge(status: string): string {
    return ({ PENDING: 'badge-amber', ASSIGNED: 'badge-blue', COLLECTED: 'badge-green', CANCELLED: 'badge-slate' } as Record<string, string>)[status] || 'badge-slate';
  }

  submit() {
    this.api.post('/pickups', this.form).subscribe({
      next: () => { this.toast.success("Demande transmise à l'agence"); this.showCreate = false; this.load(); },
      error: err => this.toast.error(errorMessage(err))
    });
  }

  cancel(id: number) {
    this.api.patch(`/pickups/${id}/cancel`).subscribe({
      next: () => { this.toast.info('Demande annulée'); this.load(); },
      error: err => this.toast.error(errorMessage(err))
    });
  }
}
