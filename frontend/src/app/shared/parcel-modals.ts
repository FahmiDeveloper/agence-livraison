import { Component, EventEmitter, Input, Output, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../core/api.service';
import { ToastService } from '../core/toast.service';
import {
  AgencyInfo, BulkImportResult, ParcelResponse, PickupAddressResponse, UserSummary, ZoneResponse
} from '../core/models';
import { dateTimeFR, downloadBlob, errorMessage, money } from '../core/utils';
import { BarcodeLabelComponent } from './barcode-label';
import { ModalComponent, StatusBadgeComponent } from './ui';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-parcel-create-modal',
  standalone: true,
  imports: [ModalComponent, FormsModule],
  template: `
    <app-modal [open]="open" title="Nouveau colis" (close)="close.emit()">
      <form (ngSubmit)="submit()" class="stack">
        @if (clients.length) {
          <div class="field">
            <label>Client expéditeur <span class="req">*</span></label>
            <select [(ngModel)]="form.clientId" name="clientId" required>
              <option [ngValue]="null">— Choisir un client —</option>
              @for (c of clients; track c.id) { <option [ngValue]="c.id">{{ c.companyName || c.fullName }} ({{ c.email }})</option> }
            </select>
          </div>
        }
        <div class="form-grid">
          <div class="field"><label>Nom du destinataire <span class="req">*</span></label><input type="text" [(ngModel)]="form.recipientName" name="recipientName" required /></div>
          <div class="field"><label>Téléphone <span class="req">*</span></label><input type="tel" [(ngModel)]="form.recipientPhone" name="recipientPhone" required /></div>
          <div class="field"><label>Téléphone alternatif</label><input type="tel" [(ngModel)]="form.recipientAltPhone" name="recipientAltPhone" /></div>
          <div class="field"><label>Zone / Ville <span class="req">*</span></label>
            <select [(ngModel)]="form.zoneId" name="zoneId" required>
              <option [ngValue]="null">— Choisir une zone —</option>
              @for (z of zones; track z.id) { <option [ngValue]="z.id">{{ z.name }} ({{ z.region }}) — {{ money(z.standardDeliveryFee) }}</option> }
            </select>
          </div>
          <div class="field full"><label>Adresse de livraison <span class="req">*</span></label><input type="text" [(ngModel)]="form.deliveryAddress" name="deliveryAddress" required /></div>
          <div class="field"><label>Montant à encaisser COD (DT) <span class="req">*</span></label><input type="number" step="0.001" min="0" [(ngModel)]="form.codAmount" name="codAmount" required /></div>
          <div class="field"><label>Poids (kg) <span class="req">*</span></label><input type="number" step="0.01" min="0.01" [(ngModel)]="form.weightKg" name="weightKg" required /></div>
          @if (addresses.length) {
            <div class="field full"><label>Adresse de ramassage</label>
              <select [(ngModel)]="form.pickupAddressId" name="pickupAddressId">
                <option [ngValue]="null">— Par défaut —</option>
                @for (a of addresses; track a.id) { <option [ngValue]="a.id">{{ a.label }} — {{ a.address }}, {{ a.cityGovernorate }}</option> }
              </select>
            </div>
          }
          <div class="field full"><label>Description du contenu</label><input type="text" [(ngModel)]="form.description" name="description" /></div>
          <div class="field full"><label>Mentions</label>
            <div class="check-row">
              <label><input type="checkbox" [(ngModel)]="form.fragile" name="fragile" /> Fragile</label>
              <label><input type="checkbox" [(ngModel)]="form.openable" name="openable" /> Ouvrable (vérification à la livraison)</label>
            </div>
          </div>
          <div class="field full"><label>Notes spécifiques</label><textarea [(ngModel)]="form.notes" name="notes"></textarea></div>
        </div>
        @if (error()) { <div class="alert alert-error">{{ error() }}</div> }
        <div class="form-actions">
          <button type="button" class="btn btn-outline" (click)="close.emit()">Annuler</button>
          <button type="submit" class="btn btn-primary" [disabled]="saving()">{{ saving() ? 'Création…' : 'Créer le colis' }}</button>
        </div>
      </form>
    </app-modal>
  `
})
export class ParcelCreateModalComponent {
  private api = inject(ApiService);
  private toast = inject(ToastService);
  @Input() open = false;
  @Input() zones: ZoneResponse[] = [];
  @Input() addresses: PickupAddressResponse[] = [];
  @Input() clients: UserSummary[] = [];
  @Input() defaultClientId: number | null = null;
  @Output() close = new EventEmitter<void>();
  @Output() created = new EventEmitter<ParcelResponse>();
  readonly saving = signal(false);
  readonly error = signal('');
  readonly money = money;

  form = this.blank();

  private blank() {
    return {
      recipientName: '', recipientPhone: '', recipientAltPhone: '', deliveryAddress: '',
      zoneId: null as number | null, pickupAddressId: null as number | null,
      codAmount: 0, weightKg: 1, description: '', fragile: false, openable: false,
      notes: '', clientId: this.defaultClientId
    };
  }

  submit() {
    this.error.set('');
    if (!this.form.zoneId) { this.error.set('Veuillez sélectionner une zone.'); return; }
    if (this.clients.length && !this.form.clientId) { this.error.set('Veuillez sélectionner un client expéditeur.'); return; }
    this.saving.set(true);
    this.api.post<ParcelResponse>('/parcels', { ...this.form }).subscribe({
      next: p => {
        this.saving.set(false);
        this.toast.success(`Colis ${p.trackingCode} créé avec succès`);
        this.form = this.blank();
        this.created.emit(p);
      },
      error: err => { this.saving.set(false); this.error.set(errorMessage(err)); }
    });
  }
}

@Component({
  selector: 'app-parcel-import-modal',
  standalone: true,
  imports: [ModalComponent, FormsModule],
  template: `
    <app-modal [open]="open" title="Import en masse (Excel / CSV)" (close)="close.emit()">
      <div class="stack">
        <div class="alert alert-info">
          Téléchargez le modèle standardisé, remplissez-le puis déposez le fichier ci-dessous.
          Chaque ligne crée un colis avec son code de suivi unique et son bordereau.
        </div>
        <div class="row">
          <button type="button" class="btn btn-outline btn-sm" (click)="template('excel')">⬇ Modèle Excel (.xlsx)</button>
          <button type="button" class="btn btn-outline btn-sm" (click)="template('csv')">⬇ Modèle CSV (.csv)</button>
        </div>
        @if (clients.length) {
          <div class="field">
            <label>Client expéditeur (obligatoire pour un import agence)</label>
            <select [(ngModel)]="clientId" name="clientId">
              <option [ngValue]="null">— Choisir un client —</option>
              @for (c of clients; track c.id) { <option [ngValue]="c.id">{{ c.companyName || c.fullName }}</option> }
            </select>
          </div>
        }
        <div class="field">
          <label>Fichier à importer <span class="req">*</span></label>
          <input type="file" accept=".csv,.xlsx,.xls" (change)="onFile($event)" />
        </div>
        @if (error()) { <div class="alert alert-error">{{ error() }}</div> }
        @if (result(); as r) {
          <div class="alert" [class]="r.errorCount ? 'alert-warn' : 'alert-success'">
            <strong>Lot {{ r.batchCode }}</strong> — {{ r.importedCount }} colis importé(s) sur {{ r.totalRows }} ligne(s).
            @if (r.errorCount) { {{ r.errorCount }} erreur(s). }
          </div>
          @if (r.errors.length) {
            <ul class="small" style="margin:0;padding-left:18px;color:#991b1b">
              @for (e of r.errors; track $index) { <li>{{ e }}</li> }
            </ul>
          }
        }
        <div class="form-actions">
          <button type="button" class="btn btn-outline" (click)="close.emit()">Fermer</button>
          <button type="button" class="btn btn-primary" [disabled]="!file || loading() || (clients.length && !clientId)"
                  (click)="upload()">{{ loading() ? 'Import…' : 'Importer le fichier' }}</button>
        </div>
      </div>
    </app-modal>
  `
})
export class ParcelImportModalComponent {
  private api = inject(ApiService);
  private toast = inject(ToastService);
  @Input() open = false;
  @Input() clients: UserSummary[] = [];
  @Output() close = new EventEmitter<void>();
  @Output() imported = new EventEmitter<BulkImportResult>();
  readonly loading = signal(false);
  readonly error = signal('');
  readonly result = signal<BulkImportResult | null>(null);
  clientId: number | null = null;
  file: File | null = null;

  onFile(ev: Event) {
    const input = ev.target as HTMLInputElement;
    this.file = input.files?.[0] ?? null;
    this.error.set('');
  }

  template(kind: 'excel' | 'csv') {
    this.api.download(`/parcels/import/template/${kind}`).subscribe({
      next: blob => downloadBlob(blob, kind === 'excel' ? 'modele_colis_colisflow.xlsx' : 'modele_colis_colisflow.csv'),
      error: err => this.toast.error(errorMessage(err))
    });
  }

  upload() {
    if (!this.file) return;
    this.loading.set(true);
    this.error.set('');
    const extra: Record<string, string | number> = {};
    if (this.clientId) extra['clientId'] = this.clientId;
    this.api.upload<BulkImportResult>('/parcels/import', this.file, extra).subscribe({
      next: r => {
        this.loading.set(false);
        this.result.set(r);
        this.toast.success(`${r.importedCount} colis importés`);
        this.imported.emit(r);
      },
      error: err => { this.loading.set(false); this.error.set(errorMessage(err)); }
    });
  }
}

@Component({
  selector: 'app-parcel-detail-modal',
  standalone: true,
  imports: [ModalComponent, StatusBadgeComponent, RouterLink],
  template: `
    <app-modal [open]="!!parcel" [title]="'Colis ' + (parcel?.trackingCode || '')" (close)="close.emit()">
      @if (parcel; as p) {
        <div class="between" style="margin-bottom:16px">
          <app-status-badge [status]="p.status" />
          <div class="row">
            <button type="button" class="btn btn-outline btn-sm" (click)="labels.emit(p)">🖨️ Bordereau</button>
            <a class="btn btn-ghost btn-sm" [routerLink]="['/track', p.trackingCode]" target="_blank">🔗 Lien public</a>
          </div>
        </div>
        <div class="grid-2" style="gap:10px;margin-bottom:18px">
          <div class="detail-box">
            <h4>Expéditeur & livraison</h4>
            <div><span class="muted">Expéditeur :</span> {{ p.clientCompany || p.clientName }}</div>
            <div><span class="muted">Destinataire :</span> {{ p.recipientName }} ({{ p.recipientPhone }})</div>
            <div><span class="muted">Adresse :</span> {{ p.deliveryAddress }}, {{ p.cityGovernorate }}</div>
            <div><span class="muted">Zone :</span> {{ p.zoneName }} • <span class="muted">Poids :</span> {{ p.weightKg }} kg</div>
            @if (p.courierName) { <div><span class="muted">Livreur :</span> {{ p.courierName }} ({{ p.courierPhone || '' }})</div> }
            @if (p.description) { <div><span class="muted">Contenu :</span> {{ p.description }}</div> }
            @if (p.notes) { <div><span class="muted">Notes :</span> {{ p.notes }}</div> }
          </div>
          <div class="detail-box">
            <h4>Finances & suivi</h4>
            <div><span class="muted">COD :</span> <strong>{{ money(p.codAmount) }}</strong></div>
            <div><span class="muted">Frais de livraison :</span> {{ money(p.deliveryFee) }}</div>
            <div><span class="muted">Frais de retour :</span> {{ money(p.returnFee) }}</div>
            <div><span class="muted">Net expéditeur :</span> <strong>{{ money(p.netAmount) }}</strong></div>
            <div><span class="muted">Tentatives :</span> {{ p.attemptCount }}</div>
            @if (p.failureReason) { <div class="text-red"><span class="muted">Motif :</span> {{ p.failureReason }}</div> }
            @if (p.rescheduledDate) { <div class="text-amber"><span class="muted">Reporté au :</span> {{ p.rescheduledDate }}</div> }
          </div>
        </div>
        <h3>Historique horodaté</h3>
        <ul class="timeline" style="margin-top:12px">
          @for (h of p.history; track h.id) {
            <li>
              <div class="tl-head">
                <strong>{{ h.newStatusLabel }}</strong>
                <span class="tl-meta">{{ dateTimeFR(h.createdAt) }}</span>
              </div>
              <div class="tl-meta">{{ h.actorName }} ({{ h.actorRole }}) @if (h.location) { • {{ h.location }} }</div>
              @if (h.note) { <div class="tl-note">{{ h.note }}</div> }
              @if (h.reason) { <div class="tl-note text-red">Motif : {{ h.reason }}</div> }
              @if (h.rescheduledDate) { <div class="tl-note text-amber">Nouvelle date : {{ h.rescheduledDate }}</div> }
            </li>
          }
        </ul>
      }
    </app-modal>
  `,
  styles: [`
    .detail-box { background:#f8fafc; border:1px solid var(--border); border-radius:9px; padding:13px 15px; font-size:13px; display:flex; flex-direction:column; gap:5px; }
    .detail-box h4 { font-size:12px; text-transform:uppercase; letter-spacing:.5px; color:#475569; margin-bottom:4px; }
  `]
})
export class ParcelDetailModalComponent {
  @Input() parcel: ParcelResponse | null = null;
  @Output() close = new EventEmitter<void>();
  @Output() labels = new EventEmitter<ParcelResponse>();
  readonly money = money;
  readonly dateTimeFR = dateTimeFR;
}

@Component({
  selector: 'app-parcel-label-modal',
  standalone: true,
  imports: [ModalComponent, BarcodeLabelComponent],
  template: `
    <app-modal [open]="parcels.length > 0" [title]="'Bordereaux (' + parcels.length + ')'" [wide]="true" (close)="close.emit()">
      <app-barcode-label [parcels]="parcels" [agency]="agency" />
    </app-modal>
  `
})
export class ParcelLabelModalComponent {
  @Input() parcels: ParcelResponse[] = [];
  @Input() agency: AgencyInfo = {
    name: 'ColisFlow Express', address: 'Avenue Habib Bourguiba, Centre Urbain Nord, Tunis',
    phone: '+216 71 000 000', email: 'contact@colisflow.tn', currency: 'DT'
  };
  @Output() close = new EventEmitter<void>();
}
