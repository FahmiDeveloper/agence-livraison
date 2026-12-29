import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../../../core/api.service';
import { ToastService } from '../../../core/toast.service';
import {
  AgencyInfo, ParcelResponse, PARCEL_STATUS_LABELS, PARCEL_STATUS_ORDER,
  ParcelStatus, PickupAddressResponse, ZoneResponse
} from '../../../core/models';
import { dateTimeFR, errorMessage, money, todayISO } from '../../../core/utils';
import {
  ParcelCreateModalComponent, ParcelDetailModalComponent,
  ParcelImportModalComponent, ParcelLabelModalComponent
} from '../../../shared/parcel-modals';
import { ModalComponent, StatusBadgeComponent } from '../../../shared/ui';

@Component({
  selector: 'app-client-parcels',
  standalone: true,
  imports: [
    FormsModule, StatusBadgeComponent, ModalComponent,
    ParcelCreateModalComponent, ParcelImportModalComponent,
    ParcelDetailModalComponent, ParcelLabelModalComponent
  ],
  templateUrl: './client-parcels.html'
})
export class ClientParcelsComponent implements OnInit {
  private api = inject(ApiService);
  private toast = inject(ToastService);

  readonly parcels = signal<ParcelResponse[]>([]);
  readonly zones = signal<ZoneResponse[]>([]);
  readonly addresses = signal<PickupAddressResponse[]>([]);
  readonly agency = signal<AgencyInfo | null>(null);
  readonly loading = signal(false);
  readonly statuses = PARCEL_STATUS_ORDER;
  readonly statusLabels = PARCEL_STATUS_LABELS;
  readonly money = money;
  readonly dateTimeFR = dateTimeFR;
  get agencyValue(): AgencyInfo {
    return this.agency() ?? {
      name: 'ColisFlow Express', address: 'Tunis', phone: '+216 71 000 000',
      email: 'contact@colisflow.tn', currency: 'DT'
    };
  }

  filterStatus: ParcelStatus | '' = '';
  filterZone: number | '' = '';
  search = '';
  selected = new Set<number>();

  showCreate = false;
  showImport = false;
  showPickup = false;
  detail: ParcelResponse | null = null;
  labelParcels: ParcelResponse[] = [];

  pickupForm = { pickupAddressId: null as number | null, requestedDate: todayISO(), parcelCount: 1, notes: '' };

  ngOnInit() {
    this.api.get<ZoneResponse[]>('/public/zones').subscribe(z => this.zones.set(z));
    this.api.get<PickupAddressResponse[]>('/pickup-addresses').subscribe(a => this.addresses.set(a));
    this.api.get<AgencyInfo>('/public/info').subscribe(a => this.agency.set(a));
    this.load();
  }

  load() {
    this.loading.set(true);
    this.api.get<ParcelResponse[]>('/parcels', {
      status: this.filterStatus || undefined,
      zoneId: this.filterZone || undefined,
      q: this.search || undefined
    }).subscribe({
      next: list => { this.loading.set(false); this.parcels.set(list); this.selected.clear(); },
      error: err => { this.loading.set(false); this.toast.error(errorMessage(err)); }
    });
  }

  get filtered(): ParcelResponse[] {
    return this.parcels();
  }

  toggle(id: number) {
    if (this.selected.has(id)) this.selected.delete(id); else this.selected.add(id);
  }

  toggleAll() {
    if (this.selected.size === this.parcels().length) this.selected.clear();
    else this.parcels().forEach(p => this.selected.add(p.id));
  }

  selectedParcels(): ParcelResponse[] {
    return this.parcels().filter(p => this.selected.has(p.id));
  }

  printLabels(p?: ParcelResponse) {
    this.labelParcels = p ? [p] : this.selectedParcels();
    if (!this.labelParcels.length) this.toast.info('Sélectionnez au moins un colis');
  }

  openPickup() {
    this.pickupForm.parcelCount = Math.max(1, this.selected.size);
    this.showPickup = true;
  }

  submitPickup() {
    this.api.post('/pickups', this.pickupForm).subscribe({
      next: () => {
        this.toast.success("Demande de ramassage envoyée à l'agence");
        this.showPickup = false;
      },
      error: err => this.toast.error(errorMessage(err))
    });
  }
}
