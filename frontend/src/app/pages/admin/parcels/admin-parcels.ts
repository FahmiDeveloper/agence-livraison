import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../../../core/api.service';
import { AuthService } from '../../../core/auth.service';
import { ToastService } from '../../../core/toast.service';
import {
  AgencyInfo, ParcelResponse, PARCEL_STATUS_LABELS, PARCEL_STATUS_ORDER,
  ParcelStatus, PickupAddressResponse, UserSummary, ZoneResponse
} from '../../../core/models';
import { dateTimeFR, errorMessage, money } from '../../../core/utils';
import {
  ParcelCreateModalComponent, ParcelDetailModalComponent,
  ParcelImportModalComponent, ParcelLabelModalComponent
} from '../../../shared/parcel-modals';
import { ScanDialogComponent } from '../../../shared/scan-dialog';
import { ModalComponent, StatusBadgeComponent } from '../../../shared/ui';

@Component({
  selector: 'app-admin-parcels',
  standalone: true,
  imports: [
    FormsModule, StatusBadgeComponent, ModalComponent, ScanDialogComponent,
    ParcelCreateModalComponent, ParcelImportModalComponent,
    ParcelDetailModalComponent, ParcelLabelModalComponent
  ],
  templateUrl: './admin-parcels.html'
})
export class AdminParcelsComponent implements OnInit {
  private api = inject(ApiService);
  private toast = inject(ToastService);
  readonly auth = inject(AuthService);

  readonly parcels = signal<ParcelResponse[]>([]);
  readonly zones = signal<ZoneResponse[]>([]);
  readonly couriers = signal<UserSummary[]>([]);
  readonly clients = signal<UserSummary[]>([]);
  readonly addresses = signal<PickupAddressResponse[]>([]);
  readonly loading = signal(false);
  readonly statuses = PARCEL_STATUS_ORDER;
  readonly statusLabels = PARCEL_STATUS_LABELS;
  readonly money = money;
  readonly dateTimeFR = dateTimeFR;

  filterStatus: ParcelStatus | '' = '';
  filterZone: number | '' = '';
  filterCourier: number | '' = '';
  search = '';
  selected = new Set<number>();

  showCreate = false;
  showImport = false;
  showHub = false;
  showAssign = false;
  scanOpen = false;
  hubAction: 'HUB_RECEIVE' | 'RETURN_DEPOT' = 'HUB_RECEIVE';
  burstCode = '';
  burstLog: string[] = [];
  assignCourierId: number | null = null;
  detail: ParcelResponse | null = null;
  labelParcels: ParcelResponse[] = [];

  get agencyValue(): AgencyInfo {
    return {
      name: 'ColisFlow Express', address: 'Avenue Habib Bourguiba, Centre Urbain Nord, Tunis',
      phone: '+216 71 000 000', email: 'contact@colisflow.tn', currency: 'DT'
    };
  }

  ngOnInit() {
    this.api.get<ZoneResponse[]>('/pricing/zones').subscribe(z => this.zones.set(z));
    this.api.get<UserSummary[]>('/users/couriers').subscribe(u => this.couriers.set(u));
    this.api.get<UserSummary[]>('/users/clients').subscribe(u => this.clients.set(u));
    this.api.get<PickupAddressResponse[]>('/pickup-addresses').subscribe(a => this.addresses.set(a));
    this.load();
  }

  load() {
    this.loading.set(true);
    this.api.get<ParcelResponse[]>('/parcels', {
      status: this.filterStatus || undefined,
      zoneId: this.filterZone || undefined,
      courierId: this.filterCourier || undefined,
      q: this.search || undefined
    }).subscribe({
      next: list => { this.loading.set(false); this.parcels.set(list); this.selected.clear(); },
      error: err => { this.loading.set(false); this.toast.error(errorMessage(err)); }
    });
  }

  toggle(id: number) { if (this.selected.has(id)) this.selected.delete(id); else this.selected.add(id); }
  toggleAll() {
    if (this.selected.size === this.parcels().length) this.selected.clear();
    else this.parcels().forEach(p => this.selected.add(p.id));
  }
  selectedParcels(): ParcelResponse[] { return this.parcels().filter(p => this.selected.has(p.id)); }

  printLabels(p?: ParcelResponse) {
    this.labelParcels = p ? [p] : this.selectedParcels();
    if (!this.labelParcels.length) this.toast.info('Sélectionnez au moins un colis');
  }

  openAssign() {
    if (!this.selected.size) { this.toast.info('Sélectionnez des colis à dispatcher'); return; }
    this.assignCourierId = this.couriers()[0]?.id ?? null;
    this.showAssign = true;
  }

  submitAssign() {
    if (!this.assignCourierId) return;
    this.api.post('/parcels/assign', {
      courierId: this.assignCourierId, parcelIds: [...this.selected]
    }).subscribe({
      next: () => {
        this.toast.success(`${this.selected.size} colis assigné(s) au livreur`);
        this.showAssign = false;
        this.load();
      },
      error: err => this.toast.error(errorMessage(err))
    });
  }

  scanCode(code: string) {
    const c = code.trim().toUpperCase();
    if (!c) return;
    this.api.post<{ message: string }>('/parcels/scan', { trackingCode: c, action: this.hubAction }).subscribe({
      next: r => {
        this.toast.success(r.message);
        this.burstLog.unshift(`✓ ${r.message}`);
        this.burstCode = '';
        this.load();
      },
      error: err => {
        this.toast.error(errorMessage(err));
        this.burstLog.unshift(`✕ ${c} : ${errorMessage(err)}`);
      }
    });
  }

  markReturned(p: ParcelResponse) {
    this.api.patch(`/parcels/${p.id}/status`, {
      status: 'RETOURNE_EXPEDITEUR',
      note: "Restitution physique effectuée à l'expéditeur"
    }).subscribe({
      next: () => { this.toast.success('Retour clôturé'); this.load(); },
      error: err => this.toast.error(errorMessage(err))
    });
  }
}
