import { Component, OnInit, inject, signal } from '@angular/core';
import { ApiService } from '../../../core/api.service';
import { ToastService } from '../../../core/toast.service';
import { ClientBalanceSummary, INVOICE_STATUS_LABELS, InvoiceResponse } from '../../../core/models';
import { dateFR, downloadBlob, errorMessage, money } from '../../../core/utils';
import { KpiCardComponent, ModalComponent } from '../../../shared/ui';

@Component({
  selector: 'app-client-finances',
  standalone: true,
  imports: [KpiCardComponent, ModalComponent],
  template: `
    <div class="page-head">
      <h1>Suivi financier & facturation</h1>
      <div class="subtitle">Consultez votre solde COD, les frais déduits et téléchargez vos bordereaux de paiement</div>
    </div>

    @if (balance(); as b) {
      <div class="grid-4" style="margin-bottom:18px">
        <app-kpi-card label="COD encaissé en attente" [value]="money(b.pendingCodTotal)" icon="💵" />
        <app-kpi-card label="Frais déduits" [value]="money(b.pendingDeliveryFees + b.pendingReturnFees)" icon="🏷️" />
        <app-kpi-card label="Net à recevoir" [value]="money(b.pendingNetPayable)" icon="💰" [accent]="true" />
        <app-kpi-card label="Déjà reversé" [value]="money(b.totalAlreadyPaid)" icon="✅" />
      </div>
      <div class="card" style="margin-bottom:18px">
        <div class="card-header"><div class="card-title">Coordonnées bancaires pour virement</div></div>
        <div class="row" style="gap:24px">
          <div><span class="muted small">Titulaire</span><div><strong>{{ b.clientName }}</strong> {{ b.companyName ? '(' + b.companyName + ')' : '' }}</div></div>
          <div><span class="muted small">RIB</span><div class="mono">{{ b.rib || 'Non renseigné — complétez votre profil' }}</div></div>
          <div><span class="muted small">Banque</span><div>{{ b.bankName || '—' }}</div></div>
        </div>
      </div>
    }

    <div class="card">
      <div class="card-header"><div><div class="card-title">Factures & bordereaux de paiement</div><div class="card-sub">{{ invoices().length }} document(s)</div></div></div>
      @if (invoices().length) {
        <div class="table-wrap">
          <table>
            <thead><tr><th>N° Facture</th><th>Période</th><th>Colis livrés</th><th>Retours</th><th>COD</th><th>Frais</th><th>Net à payer</th><th>Statut</th><th></th></tr></thead>
            <tbody>
              @for (i of invoices(); track i.id) {
                <tr>
                  <td class="mono">{{ i.invoiceNumber }}</td>
                  <td>{{ dateFR(i.periodStart) }} → {{ dateFR(i.periodEnd) }}</td>
                  <td>{{ i.totalDeliveredCount }}</td>
                  <td>{{ i.totalReturnedCount }}</td>
                  <td>{{ money(i.totalCodCollected) }}</td>
                  <td class="text-red">− {{ money(i.totalDeliveryFees + i.totalReturnFees) }}</td>
                  <td><strong>{{ money(i.netPayable) }}</strong></td>
                  <td><span class="badge" [class]="i.status === 'PAID' ? 'badge-green' : 'badge-amber'">{{ invoiceLabels[i.status] }}</span></td>
                  <td>
                    <div class="actions-cell">
                      <button type="button" class="btn btn-outline btn-sm" (click)="detail = i">Détail</button>
                      <button type="button" class="btn btn-primary btn-sm" (click)="download(i.id)">⬇ PDF</button>
                    </div>
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      } @else {
        <div class="empty-state"><div class="empty-icon">🧾</div><h3>Aucune facture émise</h3><p>Vos bordereaux de paiement apparaîtront ici dès leur génération par l'agence.</p></div>
      }
    </div>

    <app-modal [open]="!!detail" [title]="'Facture ' + (detail?.invoiceNumber || '')" (close)="detail = null">
      @if (detail; as inv) {
        <div class="stack">
          <div class="grid-2">
            <div class="detail-box"><strong>Période</strong><div>{{ dateFR(inv.periodStart) }} → {{ dateFR(inv.periodEnd) }}</div></div>
            <div class="detail-box"><strong>Net à payer</strong><div class="mono" style="font-size:18px">{{ money(inv.netPayable) }}</div></div>
          </div>
          <div class="table-wrap">
            <table>
              <thead><tr><th>Colis</th><th>Destinataire</th><th>Ville</th><th>COD</th><th>Frais</th><th>Net</th></tr></thead>
              <tbody>
                @for (it of inv.items; track it.trackingCode) {
                  <tr><td class="mono">{{ it.trackingCode }}</td><td>{{ it.recipientName }}</td><td>{{ it.cityGovernorate }}</td>
                    <td>{{ money(it.codAmount) }}</td><td>− {{ money(it.feeApplied) }}</td><td><strong>{{ money(it.netLineAmount) }}</strong></td></tr>
                }
              </tbody>
            </table>
          </div>
          <div class="form-actions"><button type="button" class="btn btn-primary" (click)="download(inv.id)">⬇ Télécharger le PDF</button></div>
        </div>
      }
    </app-modal>
  `,
  styles: [`.detail-box { background:#f8fafc; border:1px solid var(--border); border-radius:9px; padding:12px 14px; font-size:13px; }`]
})
export class ClientFinancesComponent implements OnInit {
  private api = inject(ApiService);
  private toast = inject(ToastService);
  readonly balance = signal<ClientBalanceSummary | null>(null);
  readonly invoices = signal<InvoiceResponse[]>([]);
  readonly invoiceLabels = INVOICE_STATUS_LABELS;
  readonly money = money;
  readonly dateFR = dateFR;
  detail: InvoiceResponse | null = null;

  ngOnInit() {
    this.api.get<ClientBalanceSummary>('/invoices/my-balance').subscribe(b => this.balance.set(b));
    this.api.get<InvoiceResponse[]>('/invoices').subscribe(l => this.invoices.set(l));
  }

  download(id: number) {
    this.api.download(`/invoices/${id}/pdf`).subscribe({
      next: blob => downloadBlob(blob, `facture-${id}.pdf`),
      error: err => this.toast.error(errorMessage(err))
    });
  }
}
