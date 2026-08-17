import { Injectable, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { firstValueFrom } from 'rxjs';

export interface UserInfo {
  authenticated: boolean;
  name?: string;
  email?: string;
  picture?: string;
  subject?: string;
}

/**
 * The single app origin. There's no separate gateway anymore - this same
 * app (security module) runs the OAuth2 login and serves /me, /employees,
 * /departments, all on :8080.
 */
const API_ORIGIN = 'http://localhost:8080';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);

  readonly user = signal<UserInfo>({ authenticated: false });

  /**
   * Runs on app startup (via APP_INITIALIZER). Probes /me:
   *   - authenticated  → resolve, the app renders normally.
   *   - not authenticated (or error) → redirect the whole page to Auth0 and
   *     return a promise that never resolves, so the UI never flashes before
   *     the browser navigates away. No login button, no click required.
   */
  async ensureAuthenticated(): Promise<void> {
    try {
      const info = await firstValueFrom(
        this.http.get<UserInfo>(`${API_ORIGIN}/me`, { withCredentials: true })
      );
      if (info?.authenticated) {
        this.user.set(info);
        return;
      }
    } catch {
      // app unreachable / other error → treat as unauthenticated
    }
    this.login();
    return new Promise<void>(() => {}); // halt bootstrap; page is navigating away
  }

  /** Full-page redirect that starts the Auth0 Authorization Code flow. */
  login(): void {
    window.location.href = `${API_ORIGIN}/oauth2/authorization/auth0`;
  }

  /** Full-page POST to /logout (Spring Security requires POST). */
  logout(): void {
    const form = document.createElement('form');
    form.method = 'POST';
    form.action = `${API_ORIGIN}/logout`;
    document.body.appendChild(form);
    form.submit();
  }
}
