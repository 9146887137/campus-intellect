import { Component } from '@angular/core';
import { AuthService } from '../../../services/auth.service';
import { MaipLauncherService } from '../../../services/maip-launcher.service';
import { environment } from '../../../../environments/environment';

@Component({
  selector: 'app-settings-page',
  templateUrl: './settings-page.component.html',
  styleUrls: ['./settings-page.component.scss']
})
export class SettingsPageComponent {
  maipUiUrl = environment.maipUiUrl || 'http://localhost:5173';
  platformUrl = '';
  configUrl = '';

  constructor(
    public authService: AuthService,
    private maipLauncher: MaipLauncherService
  ) {
    this.platformUrl = this.maipLauncher.getPlatformUrl();
    this.configUrl = this.maipLauncher.getConfigUrl();
  }

  get canManageAiConfig(): boolean {
    return this.authService.isInstituteAdmin();
  }

  openPlatform(): void {
    this.maipLauncher.openPlatform();
  }

  openConfig(): void {
    this.maipLauncher.openConfig();
  }
}
