import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../../../core/api.service';
import { AuthService } from '../../../core/auth.service';
import { ToastService } from '../../../core/toast.service';
import {
  ClientBalanceSummary, CourierCashSummary, INVOICE_STATUS_LABELS,
  InvoiceResponse, RECONCILIATION_STATUS_LABELS, ReconciliationResponse, UserSummary
} from '../../../core/models';
import { addDaysISO, dateFR, downloadBlob, errorMessage, money, todayISO } from '../../../core/utils';
import { KpiCardComponent, ModalComponent } from '../../../shared/ui';

@Component({
  selector: 'app-admin-finances',
  standalone: true,
  imports: [FormsModule, KpiCardComponent, ModalComponent],
  templateUrl: './admin-finances.html'
})
export class AdminFinancesComponent implements OnInit {
  private api = inject(ApiService);
  private toast = inject(ToastService);
  readonly auth = inject(AuthService);

  readonly summaries = signal<CourierCashSummary[]>([]);
  readonly reconciliations = signal<ReconciliationResponse[]>([]);
  readonly balances = signal<ClientBalanceSummary[]>([]);
  readonly invoices = signal<InvoiceResponse[]>([]);
  readonly clients = signal<UserSummary[]>([]);
  readonly money = money;
  readonly dateFR = dateFR;
  readonly invoiceLabels = INVOICE_STATUS_LABELS;
  readonly reconciliationLabels = RECONCILIATION_STATUS_LABELS;
  readonly toNumber = Number;

  tab: 'cash' | 'invoices' = 'cash';
  cashTarget: CourierCashSummary | null = null;
  remittedAmount = 0;
  reconNotes = '';
  showInvoice = false;
  invoiceForm = { clientId: null as number | null, periodStart: addDaysISO(-30), periodEnd: todayISO(), notes: '' };

  ngOnInit() { this.load(); }

  summaryExpected(): number {
    return this.summaries().reduce((acc, s) => acc + Number(s.expectedCashInHand || 0), 0);
  }

  totalNetPayable(): number {
    return this.balances().reduce((acc, b) => acc + Number(b.pendingNetPayable || 0), 0);
  }

  load() {
    this.api.get<CourierCashSummary[]>('/reconciliations/summaries').subscribe(l => this.summaries.set(l));
    this.api.get<ReconciliationResponse[]>('/reconciliations').subscribe(l => this.reconciliations.set(l));
    this.api.get<ClientBalanceSummary[]>('/invoices/balances').subscribe(l => this.balances.set(l));
    this.api.get<InvoiceResponse[]>('/invoices').subscribe(l => this.invoices.set(l));
    this.api.get<UserSummary[]>('/users/clients').subscribe(l => this.clients.set(l));
  }

  openRecon(c: CourierCashSummary) {
    this.cashTarget = c;
    this.remittedAmount = Number(c.expectedCashInHand || 0);
    this.reconNotes = '';
  }

  submitRecon() {
    if (!this.cashTarget) return;
    this.api.post('/reconciliations', {
      courierId: this.cashTarget.courierId,
      remittedAmount: this.remittedAmount,
      notes: this.reconNotes || undefined
    }).subscribe({
      next: () => {
        this.toast.success('Rapprochement de caisse enregistré');
        this.cashTarget = null;
        this.load();
      },
      error: err => this.toast.error(errorMessage(err))
    });
  }

  generateInvoice() {
    if (!this.invoiceForm.clientId) { this.toast.error('Sélectionnez un client'); return; }
    this.api.post('/invoices', this.invoiceForm).subscribe({
      next: () => {
        this.toast.success('Facture générée');
        this.showInvoice = false;
        this.load();
      },
      error: err => this.toast.error(errorMessage(err))
    });
  }

  markPaid(inv: InvoiceResponse) {
    this.api.patch(`/invoices/${inv.id}/pay`, { paymentReference: 'VIREMENT-' + inv.invoiceNumber }).subscribe({
      next: () => { this.toast.success('Facture marquée payée'); this.load(); },
      error: err => this.toast.error(errorMessage(err))
    });
  }

  download(id: number, number: string) {
    this.api.download(`/invoices/${id}/pdf`).subscribe({
      next: blob => downloadBlob(blob, `${number}.pdf`),
      error: err => this.toast.error(errorMessage(err))
    });
  }
}
