import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../../../core/api.service';
import { AuthService } from '../../../core/auth.service';
import { ToastService } from '../../../core/toast.service';
import {
  CourierCashSummary, ParcelResponse, PARCEL_STATUS_LABELS,
  PARCEL_STATUS_ORDER, ParcelStatus, PickupResponse
} from '../../../core/models';
import {
  addDaysISO, dateTimeFR, errorMessage, money, smsHref, telHref, whatsappHref
} from '../../../core/utils';
import { ScanDialogComponent } from '../../../shared/scan-dialog';
import { ModalComponent, StatusBadgeComponent } from '../../../shared/ui';

@Component({
  selector: 'app-courier-today',
  standalone: true,
  imports: [FormsModule, StatusBadgeComponent, ModalComponent, ScanDialogComponent],
  templateUrl: './courier-today.html',
  styleUrl: './courier-today.scss'
})
export class CourierTodayComponent implements OnInit {
  private api = inject(ApiService);
  readonly auth = inject(AuthService);
  private toast = inject(ToastService);

  readonly parcels = signal<ParcelResponse[]>([]);
  readonly pickups = signal<PickupResponse[]>([]);
  readonly wallet = signal<CourierCashSummary | null>(null);
  readonly loading = signal(false);
  readonly statuses = PARCEL_STATUS_ORDER;
  readonly statusLabels = PARCEL_STATUS_LABELS;
  readonly money = money;
  readonly dateTimeFR = dateTimeFR;
  readonly telHref = telHref;
  readonly smsHref = smsHref;
  readonly whatsappHref = whatsappHref;

  filterStatus: ParcelStatus | '' = '';
  filterZone = '';
  scanOpen = false;
  scanAction: 'PICKUP' | 'OUT_FOR_DELIVERY' | 'RETURN_DEPOT' | 'LOOKUP' = 'PICKUP';

  target: ParcelResponse | null = null;
  actionStatus: ParcelStatus = 'LIVRE';
  actionReason = '';
  actionNote = '';
  actionDate = addDaysISO(1);
  saving = false;

  ngOnInit() { this.load(); }

  load() {
    this.loading.set(true);
    const me = this.auth.user()?.id;
    this.api.get<ParcelResponse[]>('/parcels', { courierId: me }).subscribe({
      next: list => { this.loading.set(false); this.parcels.set(list); },
      error: err => { this.loading.set(false); this.toast.error(errorMessage(err)); }
    });
    this.api.get<PickupResponse[]>('/pickups').subscribe(l => this.pickups.set(l.filter(p => p.assignedCourierId === me)));
    this.api.get<CourierCashSummary>('/reconciliations/my-wallet').subscribe(w => this.wallet.set(w));
  }

  get zones(): string[] {
    return [...new Set(this.parcels().map(p => p.cityGovernorate))].sort();
  }

  get visible(): ParcelResponse[] {
    return this.parcels().filter(p =>
      (!this.filterStatus || p.status === this.filterStatus) &&
      (!this.filterZone || p.cityGovernorate === this.filterZone)
    );
  }

  openStatus(p: ParcelResponse, status: ParcelStatus) {
    this.target = p;
    this.actionStatus = status;
    this.actionReason = '';
    this.actionNote = '';
    this.actionDate = addDaysISO(1);
  }

  submitStatus() {
    if (!this.target) return;
    if (this.actionStatus === 'REPORTE' && !this.actionDate) {
      this.toast.error('Une nouvelle date est obligatoire pour un report');
      return;
    }
    if (this.actionStatus === 'RETOUR_EN_COURS' && !this.actionReason.trim()) {
      this.toast.error('Un motif est obligatoire pour un refus ou une annulation');
      return;
    }
    this.saving = true;
    this.api.patch(`/parcels/${this.target.id}/status`, {
      status: this.actionStatus,
      note: this.actionNote || undefined,
      reason: this.actionStatus === 'RETOUR_EN_COURS' ? this.actionReason : undefined,
      rescheduledDate: this.actionStatus === 'REPORTE' ? this.actionDate : undefined
    }).subscribe({
      next: () => {
        this.saving = false;
        this.toast.success("Statut mis à jour et tracé dans l'historique");
        this.target = null;
        this.load();
      },
      error: err => { this.saving = false; this.toast.error(errorMessage(err)); }
    });
  }

  onScanned(code: string) {
    this.api.post<{ success: boolean; message: string }>('/parcels/scan', {
      trackingCode: code, action: this.scanAction
    }).subscribe({
      next: r => {
        this.toast.success(r.message);
        this.scanOpen = false;
        this.load();
      },
      error: err => this.toast.error(errorMessage(err))
    });
  }

  collectPickup(p: PickupResponse) {
    this.api.patch(`/pickups/${p.id}/collected`).subscribe({
      next: () => { this.toast.success('Ramassage confirmé'); this.load(); },
      error: err => this.toast.error(errorMessage(err))
    });
  }

  smsText(p: ParcelResponse): string {
    return `Bonjour ${p.recipientName}, votre colis ${p.trackingCode} (${money(p.codAmount)} à régler) est en cours de livraison par ColisFlow.`;
  }
}
