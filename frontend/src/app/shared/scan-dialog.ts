import { Component, ElementRef, EventEmitter, Input, OnDestroy, Output, ViewChild, effect } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { BrowserMultiFormatReader, IScannerControls } from '@zxing/browser';
import { ModalComponent } from './ui';

@Component({
  selector: 'app-scan-dialog',
  standalone: true,
  imports: [ModalComponent, FormsModule],
  template: `
    <app-modal [open]="open" [title]="title" (close)="closeDialog()">
      <div class="scan-box">
        <video #video class="scan-video" playsinline muted></video>
        @if (!cameraActive) {
          <div class="scan-placeholder">
            <div class="scan-icon">📷</div>
            <p>{{ cameraError || 'Démarrage de la caméra…' }}</p>
          </div>
        }
        <div class="scan-frame"></div>
      </div>
      <p class="muted small">Pointez la caméra vers le code-barres ou le QR Code du bordereau. Sur ordinateur sans webcam, saisissez le code manuellement.</p>
      <form class="scan-manual" (ngSubmit)="submitManual()">
        <input type="text" [(ngModel)]="manualCode" name="manualCode" placeholder="Ex. CF-2026-000123"
               autocomplete="off" required />
        <button type="submit" class="btn btn-primary">Valider le code</button>
      </form>
    </app-modal>
  `,
  styles: [`
    .scan-box { position: relative; width: 100%; aspect-ratio: 16/9; background: #0f172a; border-radius: 12px; overflow: hidden; margin-bottom: 12px; }
    .scan-video { width: 100%; height: 100%; object-fit: cover; }
    .scan-placeholder { position: absolute; inset: 0; display: flex; flex-direction: column; align-items: center; justify-content: center; color: #cbd5e1; gap: 8px; text-align: center; padding: 20px; }
    .scan-icon { font-size: 38px; }
    .scan-frame { position: absolute; inset: 22% 20%; border: 2px solid #22d3ee; border-radius: 10px; box-shadow: 0 0 0 999px rgba(0,0,0,.2); pointer-events: none; }
    .scan-manual { display: flex; gap: 10px; margin-top: 14px; }
    .scan-manual input { flex: 1; font-family: monospace; text-transform: uppercase; }
  `]
})
export class ScanDialogComponent implements OnDestroy {
  @Input() open = false;
  @Input() title = 'Scanner un colis';
  @Output() scanned = new EventEmitter<string>();
  @Output() close = new EventEmitter<void>();
  @ViewChild('video') videoRef?: ElementRef<HTMLVideoElement>;

  manualCode = '';
  cameraActive = false;
  cameraError = '';
  private controls?: IScannerControls;
  private reader = new BrowserMultiFormatReader();

  constructor() {
    effect(() => {
      if (this.open) queueMicrotask(() => this.startCamera());
      else this.stopCamera();
    });
  }

  async startCamera() {
    this.cameraError = '';
    if (!this.videoRef?.nativeElement || !navigator.mediaDevices?.getUserMedia) {
      this.cameraError = 'Caméra indisponible sur cet appareil ou ce navigateur. Utilisez la saisie manuelle.';
      return;
    }
    try {
      this.controls = await this.reader.decodeFromConstraints(
        { video: { facingMode: 'environment' }, audio: false },
        this.videoRef.nativeElement,
        (result) => {
          if (result) {
            const text = result.getText().trim();
            this.stopCamera();
            this.scanned.emit(text);
          }
        }
      );
      this.cameraActive = true;
    } catch {
      this.cameraError = 'Accès à la caméra refusé ou HTTPS requis. Utilisez la saisie manuelle ci-dessous.';
    }
  }

  stopCamera() {
    try { this.controls?.stop(); } catch { /* ignore */ }
    this.controls = undefined;
    this.cameraActive = false;
  }

  submitManual() {
    const code = this.manualCode.trim().toUpperCase();
    if (!code) return;
    this.manualCode = '';
    this.stopCamera();
    this.scanned.emit(code);
  }

  closeDialog() {
    this.stopCamera();
    this.close.emit();
  }

  ngOnDestroy() { this.stopCamera(); }
}
