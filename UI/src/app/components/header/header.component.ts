import { Component, Input, OnInit, Output, EventEmitter, HostListener } from '@angular/core';
import { Router } from '@angular/router';
import { AuthService } from '../../services/auth.service';
import { TemplateRouterService } from '../../services/template-router.service';
import { NotificationService } from '../../services/notification.service';
import { MaipLauncherService } from '../../services/maip-launcher.service';

@Component({
  selector: 'app-header',
  templateUrl: './header.component.html',
  styleUrls: ['./header.component.scss']
})
export class HeaderComponent implements OnInit {
  @Input() instituteName: string = 'Campus Intellect';
  @Input() isNavigationCollapsed: boolean = false;
  @Output() menuToggle = new EventEmitter<void>();

  unreadCount: number = 0;
  searchQuery: string = '';
  showProfileMenu: boolean = false;

  constructor(
    private authService: AuthService,
    private templateRouter: TemplateRouterService,
    private notificationService: NotificationService,
    private maipLauncher: MaipLauncherService,
    private router: Router
  ) {}

  get canManageAiConfig(): boolean {
    return this.authService.isInstituteAdmin();
  }

  ngOnInit(): void {
    this.loadUnreadCount();
  }

  loadUnreadCount(): void {
    const userId = this.authService.getCurrentUserId();
    if (!userId) return;
    this.notificationService.getUnreadCount(userId).subscribe({
      next: (count) => (this.unreadCount = count),
      error: () => {}
    });
  }

  toggleNav(): void {
    this.menuToggle.emit();
  }

  onSearchFocus(): void {
    // Extensible: show search suggestions dropdown
  }

  onSearchBlur(): void {
    // Extensible: hide search suggestions
  }

  onSearchSubmit(): void {
    if (!this.searchQuery?.trim()) return;
    // Extensible: implement global search - navigate to search results or open search modal
    console.log('Search:', this.searchQuery);
  }

  navigateDashboard(): void {
    this.router.navigateByUrl('/dashboard').catch(() => {});
    this.templateRouter.closeAll();
  }

  openProfile(): void {
    this.templateRouter.navigate('profile-popup', {});
  }

  openNotifications(): void {
    const userId = this.authService.getCurrentUserId();
    this.templateRouter.navigate('notifications', { userId: userId ?? undefined });
  }

  openGallery(): void {
    // Extensible: implement gallery modal
    console.log('Gallery clicked');
  }

  openHelp(): void {
    // Extensible: implement help/support modal or external link
    console.log('Help clicked');
  }

  openSettings(): void {
    this.router.navigateByUrl('/settings').catch(() => {});
    this.templateRouter.navigate('settings-page', {});
  }

  openAiPlatform(): void {
    this.maipLauncher.openPlatform();
  }

  openAiConfig(): void {
    this.maipLauncher.openConfig();
  }

  toggleProfileMenu(event: Event): void {
    event.stopPropagation();
    this.showProfileMenu = !this.showProfileMenu;
  }

  closeProfileMenu(): void {
    this.showProfileMenu = false;
  }

  logout(): void {
    this.authService.logout();
    this.router.navigateByUrl('/login').catch(() => {});
  }

  getInitials(): string {
    const name = this.authService.getUserDisplayName();
    if (name && name !== 'User') {
      const parts = name.trim().split(/\s+/);
      if (parts.length >= 2) {
        return (parts[0].charAt(0) + parts[parts.length - 1].charAt(0)).toUpperCase();
      }
      return name.substring(0, 2).toUpperCase();
    }
    const token = this.authService.getToken();
    if (token) {
      try {
        const payload = JSON.parse(atob(token.split('.')[1]));
        const username = payload.username || payload.sub || '';
        if (username) {
          const emailParts = username.split('@')[0];
          if (emailParts.length >= 2) return emailParts.substring(0, 2).toUpperCase();
          return emailParts.substring(0, 1).toUpperCase();
        }
      } catch (e) {}
    }
    return 'U';
  }

  getUserDisplayName(): string {
    const name = this.authService.getUserDisplayName();
    if (name && name !== 'User') return name;
    const token = this.authService.getToken();
    if (token) {
      try {
        const payload = JSON.parse(atob(token.split('.')[1]));
        return payload.name || payload.username || payload.sub || 'User';
      } catch (e) {}
    }
    return 'User';
  }

  getUserEmail(): string {
    const token = this.authService.getToken();
    if (token) {
      try {
        const payload = JSON.parse(atob(token.split('.')[1]));
        return payload.username || payload.email || '';
      } catch (e) {}
    }
    return '';
  }

  @HostListener('document:click', ['$event'])
  onDocumentClick(event: MouseEvent): void {
    const target = event.target as HTMLElement;
    if (target.closest('.header__avatar') || target.closest('.header__profile-menu')) return;
    this.closeProfileMenu();
  }
}
