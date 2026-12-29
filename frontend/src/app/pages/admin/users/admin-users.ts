import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../../../core/api.service';
import { ToastService } from '../../../core/toast.service';
import { ROLE_LABELS, Role, USER_STATUS_LABELS, UserStatus, UserSummary } from '../../../core/models';
import { dateFR, errorMessage } from '../../../core/utils';
import { ModalComponent } from '../../../shared/ui';

@Component({
  selector: 'app-admin-users',
  standalone: true,
  imports: [FormsModule, ModalComponent],
  template: `
    <div class="page-head between">
      <div><h1>Utilisateurs & Rôles</h1><div class="subtitle">Gestion des administrateurs, agents, livreurs et validation des clients expéditeurs</div></div>
      <button type="button" class="btn btn-primary" (click)="openCreate()">+ Créer un compte</button>
    </div>

    <div class="card" style="margin-bottom:16px">
      <div class="filters">
        <div class="field"><label>Filtrer par rôle</label>
          <select [(ngModel)]="filterRole" (change)="load()">
            <option value="">Tous les rôles</option>
            <option value="ADMIN">Administrateurs</option>
            <option value="AGENT">Agents dispatch</option>
            <option value="LIVREUR">Livreurs</option>
            <option value="CLIENT">Clients expéditeurs</option>
          </select>
        </div>
        <button type="button" class="btn btn-outline" (click)="load()">Actualiser</button>
      </div>
    </div>

    @if (pendingClients() > 0) {
      <div class="alert alert-warn" style="margin-bottom:16px">{{ pendingClients() }} client(s) expéditeur en attente de validation d'inscription.</div>
    }

    <div class="card">
      <div class="card-header"><div class="card-title">{{ users().length }} utilisateur(s)</div></div>
      <div class="table-wrap">
        <table>
          <thead><tr><th>Utilisateur</th><th>Rôle</th><th>Statut</th><th>Téléphone</th><th>Société / Zone</th><th>RIB</th><th>Créé le</th><th>Actions</th></tr></thead>
          <tbody>
            @for (u of users(); track u.id) {
              <tr>
                <td><strong>{{ u.fullName }}</strong><div class="small muted">{{ u.email }}</div></td>
                <td><span class="badge" [class]="roleBadge(u.role)">{{ roleLabels[u.role] }}</span></td>
                <td><span class="badge" [class]="u.status === 'ACTIVE' ? 'badge-green' : u.status === 'PENDING' ? 'badge-amber' : 'badge-red'">{{ statusLabels[u.status] }}</span></td>
                <td>{{ u.phone }}</td>
                <td>{{ u.companyName || u.assignedZone || '—' }} @if (u.vip) { <span class="badge badge-indigo">VIP</span> }</td>
                <td class="small mono">{{ u.rib || '—' }}</td>
                <td class="small muted">{{ dateFR(u.createdAt) }}</td>
                <td>
                  <div class="actions-cell">
                    @if (u.status === 'PENDING') {
                      <button type="button" class="btn btn-success btn-sm" (click)="setStatus(u, 'ACTIVE')">Valider</button>
                      <button type="button" class="btn btn-danger btn-sm" (click)="setStatus(u, 'REJECTED')">Refuser</button>
                    }
                    @if (u.status === 'ACTIVE') {
                      <button type="button" class="btn btn-outline btn-sm" (click)="setStatus(u, 'SUSPENDED')">Suspendre</button>
                    } @else if (u.status === 'SUSPENDED') {
                      <button type="button" class="btn btn-outline btn-sm" (click)="setStatus(u, 'ACTIVE')">Réactiver</button>
                    }
                    <button type="button" class="btn btn-ghost btn-sm" (click)="openEdit(u)">Modifier</button>
                  </div>
                </td>
              </tr>
            }
          </tbody>
        </table>
      </div>
    </div>

    <app-modal [open]="showForm" [title]="editingId ? 'Modifier l’utilisateur' : 'Créer un compte'" (close)="showForm = false">
      <form (ngSubmit)="save()" class="stack">
        <div class="form-grid">
          <div class="field"><label>Nom complet <span class="req">*</span></label><input type="text" [(ngModel)]="form.fullName" name="fullName" required /></div>
          <div class="field"><label>Téléphone <span class="req">*</span></label><input type="tel" [(ngModel)]="form.phone" name="phone" required /></div>
          @if (!editingId) {
            <div class="field"><label>E-mail <span class="req">*</span></label><input type="email" [(ngModel)]="form.email" name="email" required /></div>
            <div class="field"><label>Mot de passe <span class="req">*</span></label><input type="password" [(ngModel)]="form.password" name="password" minlength="6" required /></div>
          }
          <div class="field"><label>Rôle <span class="req">*</span></label>
            <select [(ngModel)]="form.role" name="role" required>
              <option value="ADMIN">Administrateur</option>
              <option value="AGENT">Agent logistique (Dispatch)</option>
              <option value="LIVREUR">Livreur</option>
              <option value="CLIENT">Client expéditeur</option>
            </select>
          </div>
          <div class="field"><label>Statut</label>
            <select [(ngModel)]="form.status" name="status">
              <option value="ACTIVE">Actif</option>
              <option value="PENDING">En attente</option>
              <option value="SUSPENDED">Suspendu</option>
            </select>
          </div>
          <div class="field"><label>Société</label><input type="text" [(ngModel)]="form.companyName" name="companyName" /></div>
          <div class="field"><label>Zone assignée (livreur)</label><input type="text" [(ngModel)]="form.assignedZone" name="assignedZone" /></div>
          <div class="field"><label>Véhicule</label><input type="text" [(ngModel)]="form.vehicleInfo" name="vehicleInfo" /></div>
          <div class="field"><label>RIB</label><input type="text" [(ngModel)]="form.rib" name="rib" /></div>
          <div class="field"><label>Banque</label><input type="text" [(ngModel)]="form.bankName" name="bankName" /></div>
        </div>
        <div class="check-row"><label><input type="checkbox" [(ngModel)]="form.vip" name="vip" /> Client VIP (tarifs personnalisés)</label></div>
        <div class="form-actions">
          <button type="button" class="btn btn-outline" (click)="showForm = false">Annuler</button>
          <button type="submit" class="btn btn-primary">{{ editingId ? 'Enregistrer' : 'Créer le compte' }}</button>
        </div>
      </form>
    </app-modal>
  `
})
export class AdminUsersComponent implements OnInit {
  private api = inject(ApiService);
  private toast = inject(ToastService);
  readonly users = signal<UserSummary[]>([]);
  readonly roleLabels = ROLE_LABELS;
  readonly statusLabels = USER_STATUS_LABELS;
  readonly dateFR = dateFR;
  filterRole: Role | '' = '';
  showForm = false;
  editingId: number | null = null;

  form = this.blank();
  private blank() {
    return {
      email: '', password: '', fullName: '', phone: '', role: 'CLIENT' as Role, status: 'ACTIVE' as UserStatus,
      companyName: '', taxId: '', rib: '', bankName: '', assignedZone: '', vehicleInfo: '', vip: false
    };
  }

  ngOnInit() { this.load(); }
  load() {
    this.api.get<UserSummary[]>('/users', { role: this.filterRole || undefined }).subscribe(l => this.users.set(l));
  }
  pendingClients(): number {
    return this.users().filter(u => u.role === 'CLIENT' && u.status === 'PENDING').length;
  }
  roleBadge(role: Role): string {
    return ({ ADMIN: 'badge-indigo', AGENT: 'badge-blue', LIVREUR: 'badge-sky', CLIENT: 'badge-slate' } as Record<Role, string>)[role];
  }
  setStatus(u: UserSummary, status: UserStatus) {
    this.api.patch(`/users/${u.id}/status`, { status }).subscribe({
      next: () => { this.toast.success('Statut mis à jour'); this.load(); },
      error: err => this.toast.error(errorMessage(err))
    });
  }
  openCreate() { this.editingId = null; this.form = this.blank(); this.showForm = true; }
  openEdit(u: UserSummary) {
    this.editingId = u.id;
    this.form = {
      email: u.email, password: '', fullName: u.fullName, phone: u.phone, role: u.role, status: u.status,
      companyName: u.companyName || '', taxId: u.taxId || '', rib: u.rib || '', bankName: u.bankName || '',
      assignedZone: u.assignedZone || '', vehicleInfo: u.vehicleInfo || '', vip: u.vip
    };
    this.showForm = true;
  }
  save() {
    const obs = this.editingId
      ? this.api.put(`/users/${this.editingId}`, this.form)
      : this.api.post('/users', this.form);
    obs.subscribe({
      next: () => { this.toast.success('Compte enregistré'); this.showForm = false; this.load(); },
      error: err => this.toast.error(errorMessage(err))
    });
  }
}
