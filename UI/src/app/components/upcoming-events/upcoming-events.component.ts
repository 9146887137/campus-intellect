import { Component, OnInit } from '@angular/core';
import { MeetingEventService, MeetingEvent } from '../../services/meeting-event.service';
import { AuthService } from '../../services/auth.service';
import { TemplateRouterService } from '../../services/template-router.service';

@Component({
  selector: 'app-upcoming-events',
  templateUrl: './upcoming-events.component.html',
  styleUrls: ['./upcoming-events.component.scss']
})
export class UpcomingEventsComponent implements OnInit {
  events: MeetingEvent[] = [];
  loading = true;
  totalCount = 0;
  selectedEventId: number | null = null;

  readonly statusConfig: Record<string, { label: string; class: string }> = {
    SCHEDULED:   { label: 'Scheduled',   class: 'status--scheduled'   },
    PUBLISHED:   { label: 'Published',   class: 'status--published'   },
    CANCELLED:   { label: 'Cancelled',   class: 'status--cancelled'   },
    COMPLETED:   { label: 'Completed',   class: 'status--completed'   },
    IN_PROGRESS: { label: 'Live Now',    class: 'status--live'        },
  };

  readonly monthNames = ['Jan','Feb','Mar','Apr','May','Jun','Jul','Aug','Sep','Oct','Nov','Dec'];

  readonly accentColors = [
    '#6366f1','#8b5cf6','#ec4899','#f59e0b','#10b981','#3b82f6','#ef4444','#06b6d4',
  ];

  constructor(
    private meetingEventService: MeetingEventService,
    private authService: AuthService,
    private templateRouter: TemplateRouterService,
  ) {}

  ngOnInit(): void { this.loadUpcomingEvents(); }

  loadUpcomingEvents(): void {
    const institutionId = this.authService.getCurrentInstitutionId();
    if (!institutionId) { this.loading = false; return; }

    this.meetingEventService.getAllByInstitution(institutionId).subscribe({
      next: (all) => {
        const today = new Date();
        today.setHours(0, 0, 0, 0);
        const filtered = all
          .filter(e => e.status !== 'CANCELLED' && new Date(e.eventDate) >= today)
          .sort((a, b) => new Date(a.eventDate).getTime() - new Date(b.eventDate).getTime());
        this.totalCount = filtered.length;
        this.events = filtered.slice(0, 6);
        this.loading = false;
      },
      error: () => { this.loading = false; }
    });
  }

  openEventDetail(event: MeetingEvent): void {
    this.templateRouter.navigate('event-detail', {
      event,
      readOnly: true,
      onEventChange: () => this.loadUpcomingEvents()
    });
  }

  toggleExpand(id: number): void {
    this.selectedEventId = this.selectedEventId === id ? null : id;
  }

  getDay(dateStr: string): string {
    return new Date(dateStr).getDate().toString().padStart(2, '0');
  }

  getMonth(dateStr: string): string {
    return this.monthNames[new Date(dateStr).getMonth()];
  }

  getDayName(dateStr: string): string {
    return new Date(dateStr).toLocaleDateString('en-US', { weekday: 'short' }).toUpperCase();
  }

  isToday(dateStr: string): boolean {
    const d = new Date(dateStr), t = new Date();
    return d.getDate() === t.getDate() && d.getMonth() === t.getMonth() && d.getFullYear() === t.getFullYear();
  }

  isTomorrow(dateStr: string): boolean {
    const d = new Date(dateStr), t = new Date();
    t.setDate(t.getDate() + 1);
    return d.getDate() === t.getDate() && d.getMonth() === t.getMonth() && d.getFullYear() === t.getFullYear();
  }

  getDaysUntil(dateStr: string): number {
    const today = new Date(); today.setHours(0, 0, 0, 0);
    const event = new Date(dateStr); event.setHours(0, 0, 0, 0);
    return Math.round((event.getTime() - today.getTime()) / 86400000);
  }

  getCountdownLabel(dateStr: string): string {
    if (this.isToday(dateStr)) return 'Today';
    if (this.isTomorrow(dateStr)) return 'Tomorrow';
    const d = this.getDaysUntil(dateStr);
    return d <= 7 ? `In ${d} days` : `In ${Math.ceil(d / 7)} wk`;
  }

  getCountdownClass(dateStr: string): string {
    if (this.isToday(dateStr)) return 'countdown--today';
    if (this.isTomorrow(dateStr)) return 'countdown--tomorrow';
    return this.getDaysUntil(dateStr) <= 7 ? 'countdown--soon' : 'countdown--later';
  }

  formatTime(time: string): string {
    if (!time) return '';
    const [h, m] = time.split(':').map(Number);
    const period = h >= 12 ? 'PM' : 'AM';
    return `${h % 12 || 12}:${String(m).padStart(2, '0')} ${period}`;
  }

  getAccentColor(index: number): string {
    return this.accentColors[index % this.accentColors.length];
  }

  getStatusCfg(status: string) {
    return this.statusConfig[status] ?? { label: status, class: 'status--scheduled' };
  }
}
