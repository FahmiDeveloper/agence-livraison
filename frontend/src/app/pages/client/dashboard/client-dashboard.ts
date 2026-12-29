import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ApiService } from '../../../core/api.service';
import { ClientDashboardStats, ParcelResponse } from '../../../core/models';
import { PARCEL_STATUS_ORDER, PARCEL_STATUS_LABELS } from '../../../core/models';
import { dateTimeFR, money } from '../../../core/utils';
import { KpiCardComponent, StatusBadgeComponent } from '../../../shared/ui';

@Component({
  selector: 'app-client-dashboard',
  standalone: true,
  imports: [RouterLink, KpiCardComponent, StatusBadgeComponent],
  templateUrl: './client-dashboard.html',
  styleUrl: './client-dashboard.scss'
})
export class ClientDashboardComponent implements OnInit {
  private api = inject(ApiService);
  readonly stats = signal<ClientDashboardStats | null>(null);
  readonly recent = signal<ParcelResponse[]>([]);
  readonly order = PARCEL_STATUS_ORDER;
  readonly labels = PARCEL_STATUS_LABELS;
  readonly money = money;
  readonly dateTimeFR = dateTimeFR;

  ngOnInit() {
    this.api.get<ClientDashboardStats>('/dashboard/client').subscribe(s => this.stats.set(s));
    this.api.get<ParcelResponse[]>('/parcels').subscribe(p => this.recent.set(p.slice(0, 6)));
  }

  maxCount(stats: ClientDashboardStats): number {
    return Math.max(1, ...Object.values(stats.statusBreakdown || {}));
  }

  maxTrend(stats: ClientDashboardStats): number {
    return Math.max(1, ...(stats.dailyTrend || []).map(d => d.delivered + d.created));
  }
}
