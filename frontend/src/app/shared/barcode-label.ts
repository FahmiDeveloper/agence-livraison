import { AfterViewInit, Component, ElementRef, Input, OnChanges, ViewChild, signal } from '@angular/core';
import JsBarcode from 'jsbarcode';
import QRCode from 'qrcode';
import { AgencyInfo, ParcelResponse } from '../core/models';
import { money } from '../core/utils';

@Component({
  selector: 'app-label-item',
  standalone: true,
  template: `
    <div class="shipping-label">
      <div class="label-header">
        <div>
          <div class="label-agency">{{ agency.name }}</div>
          <div class="label-sub">Bordereau d'expédition • {{ agency.phone }}</div>
        </div>
        <div class="label-cod">COD<br><strong>{{ money(parcel.codAmount) }}</strong></div>
      </div>
      <div class="label-divider"></div>
      <div class="label-grid">
        <div>
          <div class="label-k">DESTINATAIRE</div>
          <div class="label-strong">{{ parcel.recipientName }}</div>
          <div>{{ parcel.recipientPhone }}</div>
          <div>{{ parcel.deliveryAddress }}</div>
          <div class="label-strong">{{ parcel.cityGovernorate }}</div>
        </div>
        <div class="label-qr"><img #qrImg alt="QR Code" /></div>
      </div>
      <div class="label-divider"></div>
      <div class="label-meta">
        <span>Zone : <strong>{{ parcel.zoneName }}</strong></span>
        <span>Poids : <strong>{{ parcel.weightKg }} kg</strong></span>
        <span>@if (parcel.fragile) { <b class="flag">FRAGILE</b> } @if (parcel.openable) { <b class="flag">OUVRABLE</b> }</span>
      </div>
      @if (parcel.description) { <div class="label-desc">{{ parcel.description }}</div> }
      <svg #barcode class="label-barcode"></svg>
      <div class="label-code">{{ parcel.trackingCode }}</div>
      <div class="label-footer">{{ agency.address }} • {{ agency.email }}</div>
    </div>
  `,
  styles: [`
    .shipping-label { border: 2px solid #111827; border-radius: 8px; padding: 12px 14px; background: #fff; color: #111827; font-family: Arial, sans-serif; }
    .label-header { display: flex; justify-content: space-between; align-items: flex-start; gap: 10px; }
    .label-agency { font-size: 18px; font-weight: 800; letter-spacing: .3px; }
    .label-sub { font-size: 10px; color: #4b5563; }
    .label-cod { text-align: right; font-size: 10px; background: #111827; color: #fff; padding: 5px 9px; border-radius: 5px; line-height: 1.35; }
    .label-cod strong { font-size: 14px; }
    .label-divider { border-top: 1.5px dashed #6b7280; margin: 9px 0; }
    .label-grid { display: flex; justify-content: space-between; gap: 10px; font-size: 12px; line-height: 1.45; }
    .label-k { font-size: 9px; letter-spacing: 1px; font-weight: 700; color: #6b7280; margin-bottom: 2px; }
    .label-strong { font-weight: 800; font-size: 14px; }
    .label-qr img { width: 78px; height: 78px; display: block; }
    .label-meta { display: flex; flex-wrap: wrap; gap: 12px; font-size: 11px; }
    .flag { background: #fef3c7; border: 1px solid #d97706; padding: 1px 5px; border-radius: 3px; font-size: 9px; }
    .label-desc { font-size: 11px; color: #374151; margin-top: 6px; }
    .label-barcode { width: 100%; height: 58px; margin-top: 6px; }
    .label-code { text-align: center; font-family: monospace; font-size: 14px; font-weight: 700; letter-spacing: 2px; }
    .label-footer { text-align: center; font-size: 9px; color: #6b7280; margin-top: 4px; }
  `]
})
export class LabelItemComponent implements AfterViewInit, OnChanges {
  @Input({ required: true }) parcel!: ParcelResponse;
  @Input() agency: AgencyInfo = {
    name: 'ColisFlow Express', address: 'Tunis', phone: '+216 71 000 000',
    email: 'contact@colisflow.tn', currency: 'DT'
  };
  @ViewChild('barcode') barcodeRef!: ElementRef<SVGSVGElement>;
  @ViewChild('qrImg') qrRef!: ElementRef<HTMLImageElement>;
  readonly money = money;

  ngAfterViewInit() { this.render(); }
  ngOnChanges() { if (this.barcodeRef) this.render(); }

  private render() {
    try {
      JsBarcode(this.barcodeRef.nativeElement, this.parcel.trackingCode, {
        format: 'CODE128', displayValue: false, width: 2, height: 52, margin: 0
      });
    } catch { /* ignore rendering errors */ }
    QRCode.toDataURL(window.location.origin + '/track/' + this.parcel.trackingCode, {
      width: 160, margin: 1, errorCorrectionLevel: 'M'
    }).then(url => {
      if (this.qrRef) this.qrRef.nativeElement.src = url;
    }).catch(() => {});
  }
}

@Component({
  selector: 'app-barcode-label',
  standalone: true,
  imports: [LabelItemComponent],
  template: `
    <div class="label-toolbar no-print">
      <div>
        <strong>{{ parcels.length }} bordereau(x)</strong>
        <span class="muted"> • Code-barres CODE128 + QR Code de suivi</span>
      </div>
      <div class="toolbar-actions">
        <button type="button" class="btn btn-outline" [class.active]="format === 'A4'" (click)="format = 'A4'">Format A4</button>
        <button type="button" class="btn btn-outline" [class.active]="format === 'THERMAL'" (click)="format = 'THERMAL'">Étiquette thermique</button>
        <button type="button" class="btn btn-primary" (click)="print()">🖨️ Imprimer</button>
      </div>
    </div>
    <div class="labels-container" [class.thermal]="format === 'THERMAL'">
      @for (p of parcels; track p.id) {
        <app-label-item [parcel]="p" [agency]="agency" />
      }
    </div>
  `,
  styles: [`
    .label-toolbar { display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 12px; margin-bottom: 16px; }
    .toolbar-actions { display: flex; gap: 8px; flex-wrap: wrap; }
    .labels-container { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 16px; }
    .labels-container.thermal { grid-template-columns: 1fr; max-width: 320px; }
    @media print {
      .labels-container { display: block; }
      .labels-container app-label-item { display: block; break-inside: avoid; page-break-inside: avoid; margin-bottom: 10px; }
      .labels-container.thermal app-label-item { width: 80mm; }
      .no-print { display: none !important; }
    }
  `]
})
export class BarcodeLabelComponent {
  @Input({ required: true }) parcels: ParcelResponse[] = [];
  @Input() agency: AgencyInfo = {
    name: 'ColisFlow Express', address: 'Tunis', phone: '+216 71 000 000',
    email: 'contact@colisflow.tn', currency: 'DT'
  };
  format: 'A4' | 'THERMAL' = 'A4';
  print() { window.print(); }
}
