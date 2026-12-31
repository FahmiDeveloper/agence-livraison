import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { ToastService } from '../../core/toast.service';
import { errorMessage } from '../../core/utils';

@Component({
  selector: 'app-register',
  standalone: true,
  imports: [FormsModule, RouterLink],
  template: `
    <div class="reg-page">
      <div class="reg-glow"></div>
      <div class="reg-top">
        <a routerLink="/" class="brand">
          <div class="brand-mark">CF</div>
          <div><strong>ColisFlow</strong><span>Agence de Livraison Express</span></div>
        </a>
        <a routerLink="/login" class="btn reg-btn-ghost btn-sm">Déjà inscrit ? Se connecter</a>
      </div>

      <div class="reg-card card">
        <div class="reg-head">
          <span class="kicker">COMPTE EXPÉDITEUR</span>
          <h1>Rejoignez ColisFlow</h1>
          <p class="muted">Créez votre compte e-commerçant en moins de 2 minutes. Notre équipe validera votre profil pour activer vos expéditions.</p>
        </div>

        @if (done()) {
          <div class="done-box">
            <div class="done-icon">🎉</div>
            <h3>Inscription enregistrée avec succès !</h3>
            <p class="muted">Votre compte est actuellement en attente de validation par l'agence. Vous pourrez vous connecter et expédier vos colis dès son activation.</p>
            <a routerLink="/login" class="btn btn-primary">Retour à la connexion →</a>
          </div>
        } @else {
          <form (ngSubmit)="submit()" class="stack" style="margin-top:22px">
            <div class="section-label">Informations personnelles</div>
            <div class="form-grid">
              <div class="field"><label>Nom complet <span class="req">*</span></label><input type="text" [(ngModel)]="form.fullName" name="fullName" placeholder="Ex. Amine Ben Ali" required /></div>
              <div class="field"><label>Téléphone <span class="req">*</span></label><input type="tel" [(ngModel)]="form.phone" name="phone" placeholder="+216 55 000 000" required /></div>
              <div class="field"><label>Adresse e-mail <span class="req">*</span></label><input type="email" [(ngModel)]="form.email" name="email" placeholder="boutique@exemple.tn" required /></div>
              <div class="field"><label>Mot de passe <span class="req">*</span></label><input type="password" [(ngModel)]="form.password" name="password" placeholder="Min. 6 caractères" minlength="6" required /></div>
            </div>

            <div class="section-label" style="margin-top:8px">Entreprise &amp; coordonnées bancaires (virements COD)</div>
            <div class="form-grid">
              <div class="field"><label>Société / Boutique</label><input type="text" [(ngModel)]="form.companyName" name="companyName" placeholder="Nom commercial" /></div>
              <div class="field"><label>Identifiant fiscal</label><input type="text" [(ngModel)]="form.taxId" name="taxId" placeholder="Ex. 1234567/A/M/000" /></div>
              <div class="field"><label>RIB (pour vos virements)</label><input type="text" [(ngModel)]="form.rib" name="rib" placeholder="20 chiffres ou IBAN" /></div>
              <div class="field"><label>Banque</label><input type="text" [(ngModel)]="form.bankName" name="bankName" placeholder="Ex. BIAT, Attijari, STB…" /></div>
            </div>

            <div class="section-label" style="margin-top:8px">Adresse de ramassage principale (Pick-up)</div>
            <div class="form-grid">
              <div class="field full"><label>Adresse complète</label><input type="text" [(ngModel)]="form.pickupAddress" name="pickupAddress" placeholder="Rue, immeuble, zone…" /></div>
              <div class="field full"><label>Ville / Gouvernorat</label><input type="text" [(ngModel)]="form.cityGovernorate" name="cityGovernorate" placeholder="Ex. Tunis, Sfax, Sousse…" /></div>
            </div>

            @if (error()) { <div class="alert alert-error">{{ error() }}</div> }
            <div class="form-actions">
              <a routerLink="/login" class="btn btn-outline">Annuler</a>
              <button type="submit" class="btn btn-primary" [disabled]="loading()">
                {{ loading() ? 'Création en cours…' : 'Créer mon compte expéditeur →' }}
              </button>
            </div>
          </form>
        }
      </div>
    </div>
  `,
  styles: [`
    .reg-page {
      position: relative;
      overflow: hidden;
      min-height: 100vh;
      background: linear-gradient(155deg, #102b28 0%, #16423e 52%, #0f5f5a 100%);
      padding: 28px 20px 56px;
    }
    .reg-glow {
      position: absolute; top: -120px; left: 50%; transform: translateX(-50%);
      width: 720px; height: 420px; border-radius: 50%;
      background: radial-gradient(circle, rgba(15, 118, 110, 0.35), transparent 70%);
      filter: blur(60px); pointer-events: none;
    }
    .reg-top { position: relative; z-index: 2; max-width: 820px; margin: 0 auto 22px; display: flex; align-items: center; justify-content: space-between; gap: 12px; }
    .brand { display: flex; align-items: center; gap: 11px; color: #fff; text-decoration: none; }
    .brand strong { font-family: var(--font-display); font-size: 18px; display: block; line-height: 1.1; }
    .brand span { font-size: 11px; color: #94a3b8; }
    .brand-mark {
      width: 38px; height: 38px; border-radius: 11px;
      background: linear-gradient(135deg, #14a089, #0f766e, #149383);
      display: grid; place-items: center; font-family: var(--font-display); font-weight: 800; font-size: 15px;
      box-shadow: 0 6px 18px rgba(15, 118, 110, 0.42);
    }
    .reg-btn-ghost { color: #e2e8f0; background: rgba(255,255,255,0.08); border: 1px solid rgba(255,255,255,0.2); }
    .reg-btn-ghost:hover { background: rgba(255,255,255,0.16); color: #fff; }
    .reg-card { position: relative; z-index: 2; max-width: 820px; margin: 0 auto; padding: 34px 38px; border-radius: 20px; box-shadow: 0 28px 70px rgba(0, 0, 0, 0.34); }
    .kicker {
      display: inline-block; font-size: 10.5px; font-weight: 800; letter-spacing: 0.9px;
      color: var(--primary); background: var(--primary-soft); border: 1px solid #bfe5e0;
      padding: 4px 10px; border-radius: 99px; margin-bottom: 10px;
    }
    .reg-head h1 { font-size: 28px; margin-bottom: 5px; }
    .section-label { font-size: 11.5px; font-weight: 700; text-transform: uppercase; letter-spacing: 0.55px; color: var(--primary-dark); padding-bottom: 5px; border-bottom: 1px solid #e2e8f0; }
    .done-box { text-align: center; padding: 32px 20px 16px; display: flex; flex-direction: column; align-items: center; gap: 12px; }
    .done-icon { font-size: 46px; }
    @media (max-width: 640px) { .reg-card { padding: 24px 18px; } }
  `]
})
export class RegisterComponent {
  private api = inject(ApiService);
  private toast = inject(ToastService);

  form = {
    fullName: '', phone: '', email: '', password: '', companyName: '',
    taxId: '', rib: '', bankName: '', pickupAddress: '', cityGovernorate: ''
  };
  readonly loading = signal(false);
  readonly done = signal(false);
  readonly error = signal('');

  submit() {
    this.loading.set(true);
    this.error.set('');
    this.api.post<{ message: string }>('/auth/register', this.form).subscribe({
      next: res => {
        this.loading.set(false);
        this.done.set(true);
        this.toast.success(res.message);
      },
      error: err => {
        this.loading.set(false);
        this.error.set(errorMessage(err));
      }
    });
  }
}
