import { Component, OnInit, inject } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { AuthService } from './core/auth.service';
import { ToastService } from './core/toast.service';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet],
  templateUrl: './app.html',
  styleUrl: './app.scss'
})
export class App implements OnInit {
  readonly toast = inject(ToastService);
  private auth = inject(AuthService);

  ngOnInit() {
    if (this.auth.token()) this.auth.refreshMe().subscribe();
  }
}
