import { Injectable } from '@angular/core';
import { environment } from '../../environments/environment';
import { AuthService } from './auth.service';

/**
 * Opens the separate Multi-Agent AI Platform UI (multiagent-ai/ui on port 5173).
 */
@Injectable({ providedIn: 'root' })
export class MaipLauncherService {

  constructor(private authService: AuthService) {}

  openPlatform(): void {
    const url = this.buildUrl(environment.maipPlatformPath || '/chat');
    window.open(url, '_blank', 'noopener,noreferrer');
  }

  openConfig(): void {
    const url = this.buildUrl(environment.maipConfigPath || '/modules');
    window.open(url, '_blank', 'noopener,noreferrer');
  }

  openDashboard(): void {
    const url = this.buildUrl(environment.maipPlatformPath || '/dashboard');
    window.open(url, '_blank', 'noopener,noreferrer');
  }

  getPlatformUrl(): string {
    return this.buildUrl(environment.maipPlatformPath || '/chat');
  }

  getConfigUrl(): string {
    return this.buildUrl(environment.maipConfigPath || '/modules');
  }

  private buildUrl(path: string): string {
    const base = (environment.maipUiUrl || 'http://localhost:5173').replace(/\/$/, '');
    const p = path.startsWith('/') ? path : `/${path}`;
    let url = `${base}${p}`;
    const token = this.authService.getToken();
    if (token) {
      const sep = url.includes('?') ? '&' : '?';
      url += `${sep}campusToken=${encodeURIComponent(token)}`;
    }
    return url;
  }
}
