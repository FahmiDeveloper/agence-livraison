import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ApiService } from '../../../core/api.service';
import { AdminDashboardStats, PARCEL_STATUS_LABELS, PARCEL_STATUS_ORDER } from '../../../core/models';
import { money } from '../../../core/utils';
import { KpiCardComponent } from '../../../shared/ui';

@Component({
  selector: 'app-admin-dashboard',
  standalone: true,
  imports: [RouterLink, KpiCardComponent],
  templateUrl: './admin-dashboard.html',
  styleUrl: './admin-dashboard.scss'
})
export class AdminDashboardComponent implements OnInit {
  private api = inject(ApiService);
  readonly stats = signal<AdminDashboardStats | null>(null);
  readonly order = PARCEL_STATUS_ORDER;
  readonly labels = PARCEL_STATUS_LABELS;
  readonly money = money;

  ngOnInit() {
    this.api.get<AdminDashboardStats>('/dashboard/admin').subscribe(s => this.stats.set(s));
  }

  maxBreakdown(s: AdminDashboardStats): number {
    return Math.max(1, ...Object.values(s.statusBreakdown || {}));
  }
  maxTrend(s: AdminDashboardStats): number {
    return Math.max(1, ...s.dailyTrend.map(d => Math.max(d.created, d.delivered)));
  }
  maxCourier(s: AdminDashboardStats): number {
    return Math.max(1, ...s.courierPerformance.map(c => c.totalAssigned));
  }
}
