import { Injectable, computed, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, catchError, of, tap } from 'rxjs';
import { ApiService } from './api.service';
import { AuthResponse, Role, UserSummary } from './models';

const TOKEN_KEY = 'colisflow_token';
const USER_KEY = 'colisflow_user';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private _token = signal<string | null>(localStorage.getItem(TOKEN_KEY));
  private _user = signal<UserSummary | null>(this.readStoredUser());

  readonly token = this._token.asReadonly();
  readonly user = this._user.asReadonly();
  readonly isLoggedIn = computed(() => !!this._token() && !!this._user());
  readonly homeRoute = computed(() => {
    switch (this._user()?.role) {
      case 'ADMIN':
      case 'AGENT': return '/admin/dashboard';
      case 'LIVREUR': return '/courier/today';
      case 'CLIENT': return '/client/dashboard';
      default: return '/login';
    }
  });

  constructor(private api: ApiService, private router: Router) {}

  private readStoredUser(): UserSummary | null {
    try {
      const raw = localStorage.getItem(USER_KEY);
      return raw ? JSON.parse(raw) as UserSummary : null;
    } catch {
      return null;
    }
  }

  hasRole(...roles: Role[]): boolean {
    const u = this._user();
    return !!u && roles.includes(u.role);
  }

  login(email: string, password: string): Observable<AuthResponse> {
    return this.api.post<AuthResponse>('/auth/login', { email, password }).pipe(
      tap(res => this.store(res))
    );
  }

  register(payload: Record<string, unknown>): Observable<{ message: string; user: UserSummary }> {
    return this.api.post<{ message: string; user: UserSummary }>('/auth/register', payload);
  }

  me(): Observable<UserSummary | null> {
    return this.api.get<UserSummary>('/auth/me').pipe(
      tap(u => this.setUser(u)),
      catchError(() => {
        this.logout();
        return of(null);
      })
    );
  }

  updateProfile(payload: Record<string, unknown>): Observable<UserSummary> {
    return this.api.put<UserSummary>('/auth/profile', payload).pipe(tap(u => this.setUser(u)));
  }

  changePassword(currentPassword: string, newPassword: string): Observable<{ message: string }> {
    return this.api.post<{ message: string }>('/auth/change-password', { currentPassword, newPassword });
  }

  refreshMe(): Observable<UserSummary | null> {
    return this.me();
  }

  logout(): void {
    this._token.set(null);
    this._user.set(null);
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(USER_KEY);
    this.router.navigate(['/login']);
  }

  private store(res: AuthResponse): void {
    this._token.set(res.token);
    localStorage.setItem(TOKEN_KEY, res.token);
    this.setUser(res.user);
  }

  private setUser(u: UserSummary | null): void {
    this._user.set(u);
    if (u) localStorage.setItem(USER_KEY, JSON.stringify(u));
    else localStorage.removeItem(USER_KEY);
  }
}
