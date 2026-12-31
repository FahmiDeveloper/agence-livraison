import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import { ToastService } from '../../core/toast.service';
import { errorMessage } from '../../core/utils';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [FormsModule, RouterLink],
  template: `
    <div class="auth-layout">
      <div class="auth-hero">
        <div class="hero-grid"></div>
        <div class="hero-glow"></div>
        <div class="hero-content">
          <a routerLink="/track" class="hero-brand">
            <div class="hero-mark">CF</div>
            <div>
              <h1>ColisFlow</h1>
              <p>Agence de Livraison Express</p>
            </div>
          </a>

          <h2>La logistique maîtrisée,<br>du <span class="hl">ramassage</span> à l'<span class="hl">encaissement</span>.</h2>

          <ul class="hero-list">
            <li><span class="li-icon">📦</span><span>Suivi temps réel par scan code-barres &amp; QR Code</span></li>
            <li><span class="li-icon">🛵</span><span>Application mobile terrain dédiée aux livreurs (PWA)</span></li>
            <li><span class="li-icon">💰</span><span>Caisse, rapprochement &amp; facturation COD automatisés</span></li>
            <li><span class="li-icon">🛡️</span><span>Authentification JWT, rôles RBAC &amp; journal d'audit</span></li>
          </ul>

          <div class="hero-stats">
            <div><strong>24h</strong><span>Express</span></div>
            <div><strong>98,4%</strong><span>Réussite</span></div>
            <div><strong>100%</strong><span>Traçable</span></div>
          </div>

          <a routerLink="/track" class="hero-link">🔍 Suivre un colis sans compte →</a>
        </div>
      </div>

      <div class="auth-side">
        <div class="auth-card">
          <div class="card-head">
            <span class="kicker">ESPACE SÉCURISÉ</span>
            <h2>Bon retour 👋</h2>
            <p class="muted">Connectez-vous pour accéder à votre espace ColisFlow.</p>
          </div>

          <form (ngSubmit)="submit()" class="stack" style="margin-top:22px">
            <div class="field">
              <label for="email">Adresse e-mail</label>
              <input id="email" type="email" [(ngModel)]="email" name="email" placeholder="nom@colisflow.tn" required autocomplete="username" />
            </div>
            <div class="field">
              <label for="password">Mot de passe</label>
              <input id="password" type="password" [(ngModel)]="password" name="password" placeholder="••••••••" required autocomplete="current-password" />
            </div>
            @if (error()) { <div class="alert alert-error">{{ error() }}</div> }
            <button type="submit" class="btn btn-primary btn-block btn-lg" [disabled]="loading()">
              {{ loading() ? 'Connexion en cours…' : 'Se connecter →' }}
            </button>
          </form>

          <div class="demo-box">
            <div class="demo-title">
              <span>Accès rapide démo</span>
              <span class="demo-pwd">Demo1234!</span>
            </div>
            <div class="demo-grid">
              @for (d of demos; track d.email) {
                <button type="button" class="demo-btn" (click)="fill(d.email)">
                  <span class="demo-dot" [style.background]="d.color"></span>
                  <span>
                    <strong>{{ d.label }}</strong>
                    <small>{{ d.sub }}</small>
                  </span>
                </button>
              }
            </div>
          </div>

          <p class="register-link">Nouvel expéditeur ? <a routerLink="/register">Créer un compte gratuitement</a></p>
        </div>
      </div>
    </div>
  `,
  styles: [`
    .auth-layout { min-height: 100vh; display: grid; grid-template-columns: 1.08fr 1fr; background: var(--bg); }
    .auth-hero {
      position: relative;
      overflow: hidden;
      background: linear-gradient(155deg, #102b28 0%, #16423e 52%, #0f5f5a 100%);
      color: #fff;
      padding: 56px 64px;
      display: flex;
      align-items: center;
    }
    .hero-grid {
      position: absolute; inset: 0;
      background-image: linear-gradient(rgba(255,255,255,0.035) 1px, transparent 1px),
                        linear-gradient(90deg, rgba(255,255,255,0.035) 1px, transparent 1px);
      background-size: 44px 44px;
      pointer-events: none;
    }
    .hero-glow {
      position: absolute; top: -100px; right: -80px; width: 420px; height: 420px; border-radius: 50%;
      background: radial-gradient(circle, rgba(20, 160, 137, 0.34), transparent 65%);
      filter: blur(45px);
      pointer-events: none;
    }
    .hero-content { position: relative; z-index: 2; display: flex; flex-direction: column; gap: 28px; max-width: 520px; }
    .hero-brand { display: flex; align-items: center; gap: 13px; text-decoration: none; color: #fff; }
    .hero-mark {
      width: 48px; height: 48px; border-radius: 13px;
      background: linear-gradient(135deg, #14a089 0%, #0f766e 55%, #149383 100%);
      display: grid; place-items: center; font-family: var(--font-display); font-weight: 800; font-size: 18px;
      box-shadow: 0 10px 26px rgba(15, 118, 110, 0.45);
    }
    .hero-brand h1 { font-size: 24px; color: #fff; }
    .hero-brand p { font-size: 12px; color: #94a3b8; }
    .auth-hero h2 { font-size: 36px; line-height: 1.15; font-weight: 800; color: #fff; }
    .hl { background: linear-gradient(90deg, #7dd9cd, #818cf8); -webkit-background-clip: text; background-clip: text; color: transparent; }
    .hero-list { list-style: none; padding: 0; margin: 0; display: flex; flex-direction: column; gap: 13px; font-size: 14px; color: #cbd5e1; }
    .hero-list li { display: flex; align-items: center; gap: 12px; }
    .li-icon {
      width: 34px; height: 34px; border-radius: 10px;
      background: rgba(255, 255, 255, 0.08); border: 1px solid rgba(255, 255, 255, 0.12);
      display: grid; place-items: center; font-size: 15px; flex-shrink: 0;
    }
    .hero-stats {
      display: flex; gap: 28px; padding: 16px 22px; border-radius: 14px;
      background: rgba(255, 255, 255, 0.06); border: 1px solid rgba(255, 255, 255, 0.1);
      align-self: flex-start;
    }
    .hero-stats div { display: flex; flex-direction: column; }
    .hero-stats strong { font-family: var(--font-display); font-size: 20px; color: #fff; }
    .hero-stats span { font-size: 11px; color: #94a3b8; }
    .hero-link { color: #9fe8de; font-weight: 600; text-decoration: none; align-self: flex-start; font-size: 14px; }
    .hero-link:hover { color: #cfeeea; }

    .auth-side { display: flex; align-items: center; justify-content: center; padding: 36px 24px; }
    .auth-card {
      width: 100%; max-width: 450px;
      background: #fff;
      border: 1px solid rgba(226, 232, 240, 0.9);
      border-radius: 20px;
      padding: 36px 34px;
      box-shadow: 0 20px 50px rgba(11, 18, 36, 0.08);
      animation: fadeUp 0.35s ease-out both;
    }
    .kicker {
      display: inline-block; font-size: 10.5px; font-weight: 800; letter-spacing: 0.9px;
      color: var(--primary); background: var(--primary-soft); border: 1px solid #bfe5e0;
      padding: 4px 10px; border-radius: 99px; margin-bottom: 10px;
    }
    .card-head h2 { font-size: 27px; margin-bottom: 4px; }
    .btn-lg { padding: 12px 18px; font-size: 14px; }

    .demo-box { margin-top: 24px; padding: 15px; border-radius: 13px; background: #f8fafd; border: 1px solid var(--border); }
    .demo-title { display: flex; justify-content: space-between; align-items: center; font-size: 12px; font-weight: 700; color: var(--ink-secondary); margin-bottom: 10px; }
    .demo-pwd { font-family: ui-monospace, Consolas, monospace; font-size: 11px; background: #e2e8f0; padding: 2px 7px; border-radius: 5px; color: var(--ink); }
    .demo-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 8px; }
    .demo-btn {
      display: flex; align-items: center; gap: 9px; text-align: left;
      border: 1px solid var(--border); background: #fff; border-radius: 10px;
      padding: 8px 10px; cursor: pointer; transition: all 0.15s; font-family: var(--font-body);
    }
    .demo-btn:hover { border-color: #8fd6ca; background: #ecf8f6; transform: translateY(-1px); }
    .demo-btn strong { display: block; font-size: 12px; color: var(--ink); line-height: 1.2; }
    .demo-btn small { display: block; font-size: 10.5px; color: var(--muted); }
    .demo-dot { width: 9px; height: 9px; border-radius: 50%; flex-shrink: 0; }

    .register-link { margin-top: 20px; font-size: 13px; color: var(--muted); text-align: center; }
    .register-link a { font-weight: 600; text-decoration: none; }

    @media (max-width: 920px) {
      .auth-layout { grid-template-columns: 1fr; }
      .auth-hero { padding: 34px 24px; }
      .auth-hero h2 { font-size: 26px; }
      .hero-list, .hero-stats { display: none; }
      .auth-card { padding: 28px 22px; }
    }
  `]
})
export class LoginComponent {
  private auth = inject(AuthService);
  private router = inject(Router);
  private toast = inject(ToastService);

  email = '';
  password = '';
  readonly loading = signal(false);
  readonly error = signal('');

  readonly demos = [
    { label: 'Administrateur', sub: 'Back-office & finance', email: 'admin@colisflow.tn', color: '#149383' },
    { label: 'Agent Dispatch', sub: 'Hub & tournées', email: 'agent@colisflow.tn', color: '#14a089' },
    { label: 'Livreur', sub: 'App mobile PWA', email: 'livreur@colisflow.tn', color: '#e07a3a' },
    { label: 'Client expéditeur', sub: 'Portail boutique', email: 'client@colisflow.tn', color: '#10b981' }
  ];

  fill(email: string) {
    this.email = email;
    this.password = 'Demo1234!';
    this.error.set('');
  }

  submit() {
    this.loading.set(true);
    this.error.set('');
    this.auth.login(this.email, this.password).subscribe({
      next: res => {
        this.loading.set(false);
        this.toast.success(`Bienvenue, ${res.user.fullName} !`);
        this.router.navigate([this.auth.homeRoute()]);
      },
      error: err => {
        this.loading.set(false);
        this.error.set(errorMessage(err));
      }
    });
  }
}
