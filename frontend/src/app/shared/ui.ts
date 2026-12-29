import { Component, EventEmitter, Input, Output } from '@angular/core';
import { statusClass, statusLabel } from '../core/utils';
import { ParcelStatus } from '../core/models';

@Component({
  selector: 'app-status-badge',
  standalone: true,
  template: `<span class="badge" [class]="cls"><span class="badge-dot"></span>{{ label }}</span>`
})
export class StatusBadgeComponent {
  @Input({ required: true }) status!: ParcelStatus | string;
  get cls() { return statusClass(this.status); }
  get label() { return statusLabel(this.status); }
}

@Component({
  selector: 'app-empty-state',
  standalone: true,
  template: `
    <div class="empty-state">
      <div class="empty-icon">{{ icon }}</div>
      <h3>{{ title }}</h3>
      @if (subtitle) { <p>{{ subtitle }}</p> }
      <ng-content />
    </div>
  `
})
export class EmptyStateComponent {
  @Input() icon = '📦';
  @Input() title = 'Aucune donnée';
  @Input() subtitle = '';
}

@Component({
  selector: 'app-kpi-card',
  standalone: true,
  template: `
    <div class="kpi-card" [class.kpi-accent]="accent">
      <div class="kpi-top">
        <span class="kpi-label">{{ label }}</span>
        <span class="kpi-icon">{{ icon }}</span>
      </div>
      <div class="kpi-value">{{ value }}</div>
      @if (hint) { <div class="kpi-hint">{{ hint }}</div> }
    </div>
  `
})
export class KpiCardComponent {
  @Input({ required: true }) label = '';
  @Input({ required: true }) value: string | number = '';
  @Input() icon = '📊';
  @Input() hint = '';
  @Input() accent = false;
}

@Component({
  selector: 'app-modal',
  standalone: true,
  template: `
    @if (open) {
      <div class="modal-backdrop" (click)="close.emit()">
        <div class="modal-panel" [class.modal-lg]="wide" (click)="$event.stopPropagation()">
          <div class="modal-header">
            <h2>{{ title }}</h2>
            <button type="button" class="icon-btn" (click)="close.emit()" aria-label="Fermer">✕</button>
          </div>
          <div class="modal-body"><ng-content /></div>
        </div>
      </div>
    }
  `
})
export class ModalComponent {
  @Input() open = false;
  @Input() title = '';
  @Input() wide = false;
  @Output() close = new EventEmitter<void>();
}
