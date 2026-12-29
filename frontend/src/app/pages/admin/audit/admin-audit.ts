import { Component, OnInit, inject, signal } from '@angular/core';
import { ApiService } from '../../../core/api.service';
import { AuditLogResponse } from '../../../core/models';
import { dateTimeFR } from '../../../core/utils';

@Component({
  selector: 'app-admin-audit',
  standalone: true,
  template: `
    <div class="page-head">
      <h1>Journal d'audit</h1>
      <div class="subtitle">Traçabilité complète : auteur, heure et détail de chaque action (100 derniers événements)</div>
    </div>
    <div class="card">
      <div class="card-header"><div class="card-title">{{ logs().length }} événement(s)</div></div>
      @if (logs().length) {
        <div class="table-wrap">
          <table>
            <thead><tr><th>Date & heure</th><th>Acteur</th><th>Rôle</th><th>Action</th><th>Entité</th><th>Référence</th><th>Détails</th></tr></thead>
            <tbody>
              @for (l of logs(); track l.id) {
                <tr>
                  <td class="small nowrap muted">{{ dateTimeFR(l.createdAt) }}</td>
                  <td>{{ l.actorEmail || 'Système' }}</td>
                  <td>{{ l.actorRole || '—' }}</td>
                  <td><span class="badge badge-sky">{{ l.action }}</span></td>
                  <td>{{ l.entityType }}</td>
                  <td class="mono small">{{ l.entityId || '—' }}</td>
                  <td class="small">{{ l.details || '—' }}</td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      } @else {
        <div class="empty-state"><div class="empty-icon">🛡️</div><h3>Aucun événement</h3></div>
      }
    </div>
  `
})
export class AdminAuditComponent implements OnInit {
  private api = inject(ApiService);
  readonly logs = signal<AuditLogResponse[]>([]);
  readonly dateTimeFR = dateTimeFR;
  ngOnInit() {
    this.api.get<AuditLogResponse[]>('/audit-logs').subscribe(l => this.logs.set(l));
  }
}
