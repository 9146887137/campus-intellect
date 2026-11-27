import { Component, OnInit, OnDestroy, OnChanges, SimpleChanges, Input } from '@angular/core';
import { firstAiScalar } from '../../utils/ai-binding-prefill';
import { Router } from '@angular/router';
import { TemplateRouterService } from '../../services/template-router.service';
import { NotificationService, Notification } from '../../services/notification.service';
import { ToastService } from '../../services/toast.service';
import { AuthService } from '../../services/auth.service';

@Component({
  selector: 'app-notifications',
  templateUrl: './notifications.component.html',
  styleUrls: ['./notifications.component.scss']
})
export class NotificationsComponent implements OnInit, OnDestroy, OnChanges {
  @Input() bindingData: any;
  
  notifications: Notification[] = [];
  loading = false;
  userId: number | null = null;

  constructor(
    private templateRouter: TemplateRouterService,
    private notificationService: NotificationService,
    private toastService: ToastService,
    private authService: AuthService,
    private router: Router
  ) {}

  ngOnInit(): void {
    document.body.style.overflow = 'hidden';
    this.applyAiBindingPrefill();
    this.loadNotifications();
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['bindingData']) {
      this.applyAiBindingPrefill();
      this.loadNotifications();
    }
  }

  private applyAiBindingPrefill(): void {
    const b = this.bindingData;
    const uid = b ? firstAiScalar(b, 'userId') : null;
    this.userId =
      uid !== null && !Number.isNaN(Number(uid))
        ? Number(uid)
        : (b?.userId ?? this.authService.getCurrentUserId() ?? null);
  }

  ngOnDestroy(): void {
    document.body.style.overflow = '';
  }

  loadNotifications(): void {
    if (this.userId == null) {
      this.loading = false;
      return;
    }
    this.loading = true;
    this.notificationService.getAllByUserId(this.userId).subscribe({
      next: (notifications) => {
        this.notifications = notifications;
        this.loading = false;
      },
      error: (error) => {
        console.error('Error loading notifications:', error);
        this.toastService.showError('Failed to load notifications.');
        this.loading = false;
      }
    });
  }

  markAsRead(notification: Notification): void {
    if (notification.status === 'READ') return;
    
    this.notificationService.markAsRead(notification.id).subscribe({
      next: () => {
        notification.status = 'READ';
        this.toastService.showSuccess('Notification marked as read');
      },
      error: (error) => {
        this.toastService.showError('Failed to mark notification as read.');
      }
    });
  }

  deleteNotification(notification: Notification): void {
    if (confirm('Are you sure you want to delete this notification?')) {
      this.notificationService.delete(notification.id).subscribe({
        next: () => {
          this.notifications = this.notifications.filter(n => n.id !== notification.id);
          this.toastService.showSuccess('Notification deleted successfully');
        },
        error: (error) => {
          this.toastService.showError('Failed to delete notification.');
        }
      });
    }
  }

  close(): void {
    this.templateRouter.close('notifications');
  }

  openSettings(): void {
    this.close();
    this.templateRouter.closeAll();
    this.router.navigateByUrl('/settings').catch(() => {});
  }

  markAllAsRead(): void {
    const unread = this.notifications.filter(n => n.status === 'UNREAD');
    if (unread.length === 0) return;
    let done = 0;
    unread.forEach(n => {
      this.notificationService.markAsRead(n.id).subscribe({
        next: () => {
          n.status = 'READ';
          if (++done === unread.length) {
            this.toastService.showSuccess('All marked as read');
          }
        },
        error: () => {
          if (++done === unread.length) {
            this.toastService.showError('Failed to mark some as read');
          }
        }
      });
    });
  }

  clearAll(): void {
    if (this.notifications.length === 0) return;
    if (!confirm('Clear all notifications? This cannot be undone.')) return;
    const ids = this.notifications.map(n => n.id);
    this.notifications = [];
    ids.forEach(id => this.notificationService.delete(id).subscribe());
    this.toastService.showSuccess('Notifications cleared');
  }

  openNotification(notification: Notification): void {
    if (notification.status === 'UNREAD') {
      this.notificationService.markAsRead(notification.id).subscribe({
        next: () => (notification.status = 'READ')
      });
    }
    this.close();
    const url = notification.actionUrl?.trim();
    if (url) {
      if (url.startsWith('http')) {
        window.open(url, '_blank');
      } else {
        this.router.navigateByUrl(url.startsWith('/') ? url : '/' + url).catch(() => {});
      }
    }
  }

  getRelativeTime(createdTime?: string): string {
    if (!createdTime) return '';
    const d = new Date(createdTime);
    const now = new Date();
    const diffMs = now.getTime() - d.getTime();
    const diffMins = Math.floor(diffMs / 60000);
    const diffHours = Math.floor(diffMs / 3600000);
    const diffDays = Math.floor(diffMs / 86400000);
    if (diffMins < 1) return 'Just now';
    if (diffMins < 60) return `${diffMins}m ago`;
    if (diffHours < 24) return `${diffHours}h ago`;
    if (diffDays < 7) return `${diffDays}d ago`;
    return d.toLocaleDateString();
  }

  getTypeColor(type: string): string {
    const colors: { [key: string]: string } = {
      'STUDENT': '#3b82f6',
      'HOD': '#8b5cf6',
      'ADMIN': '#ef4444',
      'PROFESSOR': '#10b981',
      'ALL': '#64748b'
    };
    return colors[type] || '#64748b';
  }
}
