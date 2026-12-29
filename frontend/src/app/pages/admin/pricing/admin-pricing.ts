import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../../../core/api.service';
import { ToastService } from '../../../core/toast.service';
import { CustomPricingResponse, UserSummary, ZoneResponse } from '../../../core/models';
import { errorMessage, money } from '../../../core/utils';
import { ModalComponent } from '../../../shared/ui';

@Component({
  selector: 'app-admin-pricing',
  standalone: true,
  imports: [FormsModule, ModalComponent],
  template: `
    <div class="page-head between">
      <div><h1>Zones & Tarification</h1><div class="subtitle">Frais de livraison et de retour par zone, et grilles personnalisées clients VIP</div></div>
      <button type="button" class="btn btn-primary" (click)="openZone()">+ Nouvelle zone</button>
    </div>

    <div class="card" style="margin-bottom:18px">
      <div class="card-header"><div class="card-title">Grille tarifaire standard</div><div class="card-sub">{{ zones().length }} zone(s)</div></div>
      <div class="table-wrap">
        <table>
          <thead><tr><th>Zone / Ville</th><th>Région</th><th>Frais livraison</th><th>Frais retour</th><th>Délai estimé</th><th>Active</th><th>Actions</th></tr></thead>
          <tbody>
            @for (z of zones(); track z.id) {
              <tr>
                <td><strong>{{ z.name }}</strong></td><td>{{ z.region }}</td>
                <td>{{ money(z.standardDeliveryFee) }}</td><td>{{ money(z.standardReturnFee) }}</td>
                <td>{{ z.estimatedHours }} h</td>
                <td><span class="badge" [class]="z.active ? 'badge-green' : 'badge-slate'">{{ z.active ? 'Active' : 'Inactive' }}</span></td>
                <td><button type="button" class="btn btn-outline btn-sm" (click)="openZone(z)">Modifier</button></td>
              </tr>
            }
          </tbody>
        </table>
      </div>
    </div>

    <div class="card">
      <div class="card-header">
        <div><div class="card-title">Tarifs personnalisés (clients VIP)</div><div class="card-sub">Surchargent la grille standard pour un client et une zone donnés</div></div>
        <button type="button" class="btn btn-outline btn-sm" (click)="openCustom()">+ Ajouter un tarif VIP</button>
      </div>
      @if (custom().length) {
        <div class="table-wrap">
          <table>
            <thead><tr><th>Client</th><th>Zone</th><th>Livraison personnalisée</th><th>Retour personnalisé</th><th>Standard</th><th></th></tr></thead>
            <tbody>
              @for (c of custom(); track c.id) {
                <tr>
                  <td><strong>{{ c.clientName }}</strong></td><td>{{ c.zoneName }}</td>
                  <td>{{ money(c.deliveryFee) }}</td><td>{{ money(c.returnFee) }}</td>
                  <td class="small muted">{{ money(c.standardDeliveryFee) }} / {{ money(c.standardReturnFee) }}</td>
                  <td><button type="button" class="icon-btn" (click)="deleteCustom(c.id)" title="Supprimer">🗑</button></td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      } @else { <div class="empty-state"><div class="empty-icon">🏷️</div><h3>Aucun tarif personnalisé</h3></div> }
    </div>

    <app-modal [open]="showZone" [title]="zoneId ? 'Modifier la zone' : 'Nouvelle zone'" (close)="showZone = false">
      <form (ngSubmit)="saveZone()" class="stack">
        <div class="form-grid">
          <div class="field"><label>Nom / Ville <span class="req">*</span></label><input type="text" [(ngModel)]="zoneForm.name" name="name" required /></div>
          <div class="field"><label>Région / Gouvernorat <span class="req">*</span></label><input type="text" [(ngModel)]="zoneForm.region" name="region" required /></div>
          <div class="field"><label>Frais de livraison (DT) <span class="req">*</span></label><input type="number" step="0.001" min="0" [(ngModel)]="zoneForm.standardDeliveryFee" name="delivery" required /></div>
          <div class="field"><label>Frais de retour (DT) <span class="req">*</span></label><input type="number" step="0.001" min="0" [(ngModel)]="zoneForm.standardReturnFee" name="return" required /></div>
          <div class="field"><label>Délai estimé (heures) <span class="req">*</span></label><input type="number" min="1" [(ngModel)]="zoneForm.estimatedHours" name="hours" required /></div>
        </div>
        <div class="check-row"><label><input type="checkbox" [(ngModel)]="zoneForm.active" name="active" /> Zone active</label></div>
        <div class="form-actions">
          <button type="button" class="btn btn-outline" (click)="showZone = false">Annuler</button>
          <button type="submit" class="btn btn-primary">Enregistrer</button>
        </div>
      </form>
    </app-modal>

    <app-modal [open]="showCustom" title="Tarif personnalisé client" (close)="showCustom = false">
      <form (ngSubmit)="saveCustom()" class="stack">
        <div class="field"><label>Client <span class="req">*</span></label>
          <select [(ngModel)]="customForm.clientId" name="clientId" required>
            <option [ngValue]="null">— Choisir —</option>
            @for (c of clients(); track c.id) { <option [ngValue]="c.id">{{ c.companyName || c.fullName }}</option> }
          </select>
        </div>
        <div class="field"><label>Zone <span class="req">*</span></label>
          <select [(ngModel)]="customForm.zoneId" name="zoneId" required>
            <option [ngValue]="null">— Choisir —</option>
            @for (z of zones(); track z.id) { <option [ngValue]="z.id">{{ z.name }}</option> }
          </select>
        </div>
        <div class="form-grid">
          <div class="field"><label>Frais livraison (DT)</label><input type="number" step="0.001" min="0" [(ngModel)]="customForm.deliveryFee" name="cDelivery" required /></div>
          <div class="field"><label>Frais retour (DT)</label><input type="number" step="0.001" min="0" [(ngModel)]="customForm.returnFee" name="cReturn" required /></div>
        </div>
        <div class="form-actions">
          <button type="button" class="btn btn-outline" (click)="showCustom = false">Annuler</button>
          <button type="submit" class="btn btn-primary">Enregistrer</button>
        </div>
      </form>
    </app-modal>
  `
})
export class AdminPricingComponent implements OnInit {
  private api = inject(ApiService);
  private toast = inject(ToastService);
  readonly zones = signal<ZoneResponse[]>([]);
  readonly custom = signal<CustomPricingResponse[]>([]);
  readonly clients = signal<UserSummary[]>([]);
  readonly money = money;
  showZone = false;
  showCustom = false;
  zoneId: number | null = null;

  zoneForm = { name: '', region: '', standardDeliveryFee: 7, standardReturnFee: 3, estimatedHours: 24, active: true };
  customForm = { clientId: null as number | null, zoneId: null as number | null, deliveryFee: 5, returnFee: 2 };

  ngOnInit() { this.load(); }
  load() {
    this.api.get<ZoneResponse[]>('/pricing/zones').subscribe(l => this.zones.set(l));
    this.api.get<CustomPricingResponse[]>('/pricing/custom').subscribe(l => this.custom.set(l));
    this.api.get<UserSummary[]>('/users/clients').subscribe(l => this.clients.set(l));
  }

  openZone(z?: ZoneResponse) {
    this.zoneId = z?.id ?? null;
    this.zoneForm = z
      ? { name: z.name, region: z.region, standardDeliveryFee: z.standardDeliveryFee, standardReturnFee: z.standardReturnFee, estimatedHours: z.estimatedHours, active: z.active }
      : { name: '', region: '', standardDeliveryFee: 7, standardReturnFee: 3, estimatedHours: 24, active: true };
    this.showZone = true;
  }

  saveZone() {
    const obs = this.zoneId
      ? this.api.put(`/pricing/zones/${this.zoneId}`, this.zoneForm)
      : this.api.post('/pricing/zones', this.zoneForm);
    obs.subscribe({
      next: () => { this.toast.success('Zone enregistrée'); this.showZone = false; this.load(); },
      error: err => this.toast.error(errorMessage(err))
    });
  }

  openCustom() {
    this.customForm = { clientId: this.clients()[0]?.id ?? null, zoneId: this.zones()[0]?.id ?? null, deliveryFee: 5, returnFee: 2 };
    this.showCustom = true;
  }

  saveCustom() {
    this.api.post('/pricing/custom', this.customForm).subscribe({
      next: () => { this.toast.success('Tarif personnalisé enregistré'); this.showCustom = false; this.load(); },
      error: err => this.toast.error(errorMessage(err))
    });
  }

  deleteCustom(id: number) {
    this.api.delete(`/pricing/custom/${id}`).subscribe({
      next: () => { this.toast.info('Tarif supprimé'); this.load(); },
      error: err => this.toast.error(errorMessage(err))
    });
  }
}
