import { Injectable, signal } from '@angular/core';

export interface Toast {
  id: number;
  kind: 'success' | 'error' | 'info';
  message: string;
}

@Injectable({ providedIn: 'root' })
export class ToastService {
  private seq = 0;
  readonly items = signal<Toast[]>([]);

  success(message: string) { this.push('success', message); }
  error(message: string) { this.push('error', message); }
  info(message: string) { this.push('info', message); }

  dismiss(id: number) {
    this.items.update(list => list.filter(t => t.id !== id));
  }

  private push(kind: Toast['kind'], message: string) {
    const id = ++this.seq;
    this.items.update(list => [...list, { id, kind, message }]);
    setTimeout(() => this.dismiss(id), 5000);
  }
}
