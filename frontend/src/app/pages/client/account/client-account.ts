import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../../../core/api.service';
import { AuthService } from '../../../core/auth.service';
import { ToastService } from '../../../core/toast.service';
import { PickupAddressResponse } from '../../../core/models';
import { errorMessage } from '../../../core/utils';
import { ModalComponent } from '../../../shared/ui';

@Component({
  selector: 'app-client-account',
  standalone: true,
  imports: [FormsModule, ModalComponent],
  template: `
    <div class="page-head"><h1>Mon compte & paramètres</h1><div class="subtitle">Profil, coordonnées bancaires (RIB) et adresses de ramassage</div></div>

    <div class="grid-2" style="align-items:start">
      <div class="stack">
        <div class="card">
          <div class="card-header"><div class="card-title">Informations du profil & RIB</div></div>
          <form (ngSubmit)="saveProfile()" class="stack">
            <div class="form-grid">
              <div class="field"><label>Nom complet</label><input type="text" [(ngModel)]="profile.fullName" name="fullName" required /></div>
              <div class="field"><label>Téléphone</label><input type="tel" [(ngModel)]="profile.phone" name="phone" required /></div>
              <div class="field"><label>Société</label><input type="text" [(ngModel)]="profile.companyName" name="companyName" /></div>
              <div class="field"><label>Identifiant fiscal</label><input type="text" [(ngModel)]="profile.taxId" name="taxId" /></div>
              <div class="field full"><label>RIB / IBAN (virements COD)</label><input type="text" [(ngModel)]="profile.rib" name="rib" class="mono" /></div>
              <div class="field full"><label>Banque</label><input type="text" [(ngModel)]="profile.bankName" name="bankName" /></div>
            </div>
            <div class="form-actions"><button type="submit" class="btn btn-primary" [disabled]="saving()">Enregistrer</button></div>
          </form>
        </div>

        <div class="card">
          <div class="card-header"><div class="card-title">Mot de passe</div></div>
          <form (ngSubmit)="changePassword()" class="stack">
            <div class="form-grid">
              <div class="field full"><label>Mot de passe actuel</label><input type="password" [(ngModel)]="pwd.currentPassword" name="currentPassword" required /></div>
              <div class="field full"><label>Nouveau mot de passe (6 caractères min.)</label><input type="password" [(ngModel)]="pwd.newPassword" name="newPassword" minlength="6" required /></div>
            </div>
            <div class="form-actions"><button type="submit" class="btn btn-outline">Modifier le mot de passe</button></div>
          </form>
        </div>
      </div>

      <div class="card">
        <div class="card-header">
          <div><div class="card-title">Adresses de ramassage</div><div class="card-sub">Lieux où les livreurs collectent vos colis</div></div>
          <button type="button" class="btn btn-primary btn-sm" (click)="showAddress = true">+ Ajouter</button>
        </div>
        @if (addresses().length) {
          <div class="stack">
            @for (a of addresses(); track a.id) {
              <div class="addr-item">
                <div class="between">
                  <strong>{{ a.label }} @if (a.defaultAddress) { <span class="badge badge-sky">Par défaut</span> }</strong>
                  <button type="button" class="icon-btn" (click)="deleteAddress(a.id)" title="Supprimer">🗑</button>
                </div>
                <div>{{ a.address }}, {{ a.cityGovernorate }} @if (a.postalCode) { ({{ a.postalCode }}) }</div>
                @if (a.contactName || a.contactPhone) { <div class="small muted">Contact : {{ a.contactName || '' }} {{ a.contactPhone || '' }}</div> }
              </div>
            }
          </div>
        } @else {
          <div class="empty-state"><div class="empty-icon">📍</div><h3>Aucune adresse enregistrée</h3></div>
        }
      </div>
    </div>

    <app-modal [open]="showAddress" title="Nouvelle adresse de ramassage" (close)="showAddress = false">
      <form (ngSubmit)="addAddress()" class="stack">
        <div class="form-grid">
          <div class="field"><label>Libellé <span class="req">*</span></label><input type="text" [(ngModel)]="addr.label" name="label" placeholder="Ex. Boutique centre-ville" required /></div>
          <div class="field"><label>Ville / Gouvernorat <span class="req">*</span></label><input type="text" [(ngModel)]="addr.cityGovernorate" name="cityGovernorate" required /></div>
          <div class="field full"><label>Adresse <span class="req">*</span></label><input type="text" [(ngModel)]="addr.address" name="address" required /></div>
          <div class="field"><label>Code postal</label><input type="text" [(ngModel)]="addr.postalCode" name="postalCode" /></div>
          <div class="field"><label>Contact</label><input type="text" [(ngModel)]="addr.contactName" name="contactName" /></div>
          <div class="field"><label>Téléphone contact</label><input type="tel" [(ngModel)]="addr.contactPhone" name="contactPhone" /></div>
        </div>
        <div class="check-row"><label><input type="checkbox" [(ngModel)]="addr.defaultAddress" name="defaultAddress" /> Adresse par défaut</label></div>
        <div class="form-actions">
          <button type="button" class="btn btn-outline" (click)="showAddress = false">Annuler</button>
          <button type="submit" class="btn btn-primary">Enregistrer l'adresse</button>
        </div>
      </form>
    </app-modal>
  `,
  styles: [`.addr-item { padding: 12px 14px; border: 1px solid var(--border); border-radius: 9px; margin-bottom: 10px; background: #f8fafc; }`]
})
export class ClientAccountComponent implements OnInit {
  private api = inject(ApiService);
  private auth = inject(AuthService);
  private toast = inject(ToastService);
  readonly addresses = signal<PickupAddressResponse[]>([]);
  readonly saving = signal(false);
  showAddress = false;

  profile = {
    fullName: '', phone: '', companyName: '', taxId: '', rib: '', bankName: '', vehicleInfo: ''
  };
  pwd = { currentPassword: '', newPassword: '' };
  addr = {
    label: '', address: '', cityGovernorate: 'Tunis', postalCode: '',
    contactName: '', contactPhone: '', defaultAddress: false
  };

  ngOnInit() {
    const u = this.auth.user();
    if (u) {
      this.profile = {
        fullName: u.fullName, phone: u.phone, companyName: u.companyName || '',
        taxId: u.taxId || '', rib: u.rib || '', bankName: u.bankName || '', vehicleInfo: u.vehicleInfo || ''
      };
    }
    this.loadAddresses();
  }

  loadAddresses() {
    this.api.get<PickupAddressResponse[]>('/pickup-addresses').subscribe(a => this.addresses.set(a));
  }

  saveProfile() {
    this.saving.set(true);
    this.auth.updateProfile(this.profile).subscribe({
      next: () => { this.saving.set(false); this.toast.success('Profil mis à jour'); },
      error: err => { this.saving.set(false); this.toast.error(errorMessage(err)); }
    });
  }

  changePassword() {
    this.auth.changePassword(this.pwd.currentPassword, this.pwd.newPassword).subscribe({
      next: () => { this.toast.success('Mot de passe modifié'); this.pwd = { currentPassword: '', newPassword: '' }; },
      error: err => this.toast.error(errorMessage(err))
    });
  }

  addAddress() {
    this.api.post('/pickup-addresses', this.addr).subscribe({
      next: () => {
        this.toast.success('Adresse ajoutée');
        this.showAddress = false;
        this.addr = { label: '', address: '', cityGovernorate: 'Tunis', postalCode: '', contactName: '', contactPhone: '', defaultAddress: false };
        this.loadAddresses();
      },
      error: err => this.toast.error(errorMessage(err))
    });
  }

  deleteAddress(id: number) {
    this.api.delete(`/pickup-addresses/${id}`).subscribe({
      next: () => { this.toast.info('Adresse supprimée'); this.loadAddresses(); },
      error: err => this.toast.error(errorMessage(err))
    });
  }
}
