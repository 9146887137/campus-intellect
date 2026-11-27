import { Component, Input } from '@angular/core';
import { RecentActivity, ActivityDashboardType } from '../../../services/department-dashboard.service';

@Component({
  selector: 'app-recent-activity',
  templateUrl: './recent-activity.component.html',
  styleUrls: ['./recent-activity.component.scss']
})
export class RecentActivityComponent {
  @Input() activities: RecentActivity[] = [];
  @Input() dashboardType: ActivityDashboardType = 'ADMISSION';
  @Input() showHeader = true;
  @Input() maxHeight = '400px';

  getInitials(activity: RecentActivity): string {
    return activity.actorInitials || this.fallbackInitials(activity.actorName);
  }

  private fallbackInitials(name?: string): string {
    if (!name || !name.trim()) return '?';
    const parts = name.trim().split(/\s+/);
    if (parts.length >= 2) {
      return (parts[0][0] + parts[1][0]).toUpperCase();
    }
    return parts[0].substring(0, 2).toUpperCase() || '?';
  }

  formatTimestamp(createdTime: string | undefined): string {
    if (!createdTime) return '';
    const d = new Date(createdTime);
    const now = new Date();
    const diffMs = now.getTime() - d.getTime();
    const diffMins = Math.floor(diffMs / 60000);
    const diffHours = Math.floor(diffMs / 3600000);
    const diffDays = Math.floor(diffMs / 86400000);

    if (diffMins < 1) return 'Just now';
    if (diffMins < 60) return `${diffMins} min ago`;
    if (diffHours < 24) return `${diffHours} hour${diffHours > 1 ? 's' : ''} ago`;
    if (diffDays === 1) return 'Yesterday ' + d.toLocaleTimeString('en-US', { hour: 'numeric', minute: '2-digit' });
    if (diffDays < 7) return `${diffDays} days ago`;
    return d.toLocaleDateString('en-US', { month: 'short', day: 'numeric', year: d.getFullYear() !== now.getFullYear() ? 'numeric' : undefined });
  }

  getAvatarColor(activity: RecentActivity): string {
    const type = activity.activityType || '';
    const colors = [
      '#9564eb', // purple - admission
      '#0d9488', // teal - fees
      '#0891b2', // cyan - document
      '#8b5cf6', // violet
      '#6366f1', // indigo
    ];
    const idx = type.length % colors.length;
    return colors[idx];
  }
}
