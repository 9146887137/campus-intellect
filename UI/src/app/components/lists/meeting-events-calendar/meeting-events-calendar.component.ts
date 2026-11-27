import { Component, OnInit, OnDestroy, OnChanges, SimpleChanges, Input, HostListener } from '@angular/core';
import { firstAiScalar } from '../../../utils/ai-binding-prefill';
import { TemplateRouterService } from '../../../services/template-router.service';
import { AuthService } from '../../../services/auth.service';
import { MeetingEventService, MeetingEvent } from '../../../services/meeting-event.service';
import { LecturePlanService, LecturePlan } from '../../../services/lecture-plan.service';
import { forkJoin } from 'rxjs';
import { ToastService } from '../../../services/toast.service';

@Component({
  selector: 'app-meeting-events-calendar',
  templateUrl: './meeting-events-calendar.component.html',
  styleUrls: ['./meeting-events-calendar.component.scss']
})
export class MeetingEventsCalendarComponent implements OnInit, OnDestroy, OnChanges {
  @Input() bindingData: any;

  currentDate: Date = new Date();
  selectedDate: Date = new Date();
  daysOfWeek = ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'];
  monthNames = ['January', 'February', 'March', 'April', 'May', 'June',
    'July', 'August', 'September', 'October', 'November', 'December'];

  events: MeetingEvent[] = [];
  allEvents: MeetingEvent[] = [];
  eventsByDate: Map<string, MeetingEvent[]> = new Map();
  lecturePlans: LecturePlan[] = [];
  lecturePlansByDate: Map<string, LecturePlan[]> = new Map();
  loading = false;
  institutionId: number | null = null;
  selectedEvent: MeetingEvent | null = null;
  viewMode: 'calendar' | 'weekly' | 'list' = 'calendar';
  searchTerm = '';
  openMenuEventId: number | null = null;

  private get shouldUseAssignedLecturesOnly(): boolean {
    return (
      this.authService.isTeacher() &&
      !this.authService.isInstituteAdmin() &&
      !this.authService.isHod()
    );
  }

  /** Teachers (non-admin) have read-only event access */
  get canCreateEvent(): boolean {
    return (
      !this.authService.isTeacher() ||
      this.authService.isInstituteAdmin() ||
      this.authService.isHod()
    );
  }

  constructor(
    private templateRouter: TemplateRouterService,
    private authService: AuthService,
    private meetingEventService: MeetingEventService,
    private lecturePlanService: LecturePlanService,
    private toastService: ToastService
  ) {}

  ngOnInit(): void {
    this.institutionId = this.authService.getCurrentInstitutionId();
    this.applyAiBindingPrefill();
    if (this.bindingData?.viewMode === 'list') {
      this.viewMode = 'list';
      this.loadAllEvents();
    } else if (this.bindingData?.viewMode === 'weekly') {
      this.viewMode = 'weekly';
      this.loadWeeklyEvents();
    } else {
      this.loadEvents();
    }
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['bindingData']) {
      this.applyAiBindingPrefill();
    }
  }

  private applyAiBindingPrefill(): void {
    const b = this.bindingData;
    if (!b || typeof b !== 'object') return;
    const vm = firstAiScalar(b, 'viewMode');
    if (vm === 'list' || vm === 'weekly' || vm === 'calendar') {
      this.viewMode = vm as 'calendar' | 'weekly' | 'list';
    }
    const dateHint = firstAiScalar(b, 'initialDate', 'startDate', 'date', 'focusDate');
    if (dateHint !== null) {
      const d = new Date(String(dateHint));
      if (!Number.isNaN(d.getTime())) {
        this.currentDate = d;
        this.selectedDate = d;
      }
    }
    const st = firstAiScalar(b, 'searchTerm');
    if (st !== null) this.searchTerm = String(st);
  }

  ngOnDestroy(): void {
    document.body.style.overflow = '';
  }

  loadEvents(): void {
    if (!this.institutionId) {
      this.toastService.showError('No institution ID available. Please login again.');
      return;
    }
    this.loading = true;
    const year = this.currentDate.getFullYear();
    const month = this.currentDate.getMonth();
    const startDate = `${year}-${String(month + 1).padStart(2, '0')}-01`;
    const lastDay = new Date(year, month + 1, 0).getDate();
    const endDate = `${year}-${String(month + 1).padStart(2, '0')}-${String(lastDay).padStart(2, '0')}`;

    const lectures$ = this.shouldUseAssignedLecturesOnly
      ? this.lecturePlanService.getMyAssignments(startDate, endDate)
      : this.lecturePlanService.getCalendar(this.institutionId, startDate, endDate, null);
    forkJoin({
      events: this.meetingEventService.getByDateRange(this.institutionId, startDate, endDate),
      lectures: lectures$
    }).subscribe({
      next: ({ events, lectures }) => {
        this.events = events || [];
        this.lecturePlans = lectures || [];
        this.buildEventsByDate();
        this.buildLecturePlansByDate();
        this.loading = false;
      },
      error: (err) => {
        console.error('Error loading calendar:', err);
        this.loading = false;
        this.events = [];
        this.lecturePlans = [];
        this.buildEventsByDate();
        this.buildLecturePlansByDate();
      }
    });
  }

  loadAllEvents(): void {
    if (!this.institutionId) {
      this.toastService.showError('No institution ID available. Please login again.');
      return;
    }
    this.loading = true;
    this.meetingEventService.getAllByInstitution(this.institutionId).subscribe({
      next: (events) => {
        this.allEvents = events || [];
        this.loading = false;
      },
      error: (err) => {
        console.error('Error loading events list:', err);
        this.loading = false;
        this.allEvents = [];
      }
    });
  }

  loadWeeklyEvents(): void {
    if (!this.institutionId) {
      this.toastService.showError('No institution ID available. Please login again.');
      return;
    }
    this.loading = true;
    const weekStart = this.getWeekStart(this.currentDate);
    const weekEnd = new Date(weekStart);
    weekEnd.setDate(weekEnd.getDate() + 6);
    const startDate = this.formatDateForApi(weekStart);
    const endDate = this.formatDateForApi(weekEnd);
    const lectures$ = this.shouldUseAssignedLecturesOnly
      ? this.lecturePlanService.getMyAssignments(startDate, endDate)
      : this.lecturePlanService.getCalendar(this.institutionId!, startDate, endDate, null);
    forkJoin({
      events: this.meetingEventService.getByDateRange(this.institutionId!, startDate, endDate),
      lectures: lectures$
    }).subscribe({
      next: ({ events, lectures }) => {
        this.events = events || [];
        this.lecturePlans = lectures || [];
        this.buildEventsByDate();
        this.buildLecturePlansByDate();
        this.loading = false;
      },
      error: (err) => {
        console.error('Error loading weekly events:', err);
        this.loading = false;
        this.events = [];
        this.lecturePlans = [];
        this.buildEventsByDate();
        this.buildLecturePlansByDate();
      }
    });
  }

  private getWeekStart(d: Date): Date {
    const date = new Date(d);
    const day = date.getDay();
    const diff = date.getDate() - day;
    return new Date(date.getFullYear(), date.getMonth(), diff);
  }

  private formatDateForApi(d: Date): string {
    const y = d.getFullYear();
    const m = String(d.getMonth() + 1).padStart(2, '0');
    const day = String(d.getDate()).padStart(2, '0');
    return `${y}-${m}-${day}`;
  }

  getWeekDates(): Date[] {
    const weekStart = this.getWeekStart(this.currentDate);
    const dates: Date[] = [];
    for (let i = 0; i < 7; i++) {
      const d = new Date(weekStart);
      d.setDate(d.getDate() + i);
      dates.push(d);
    }
    return dates;
  }

  getEventsForWeekDay(date: Date): MeetingEvent[] {
    return this.getEventsForDate(date);
  }

  getVisibleWeekEvents(day: Date, limit = 3): MeetingEvent[] {
    return this.getEventsForWeekDay(day).slice(0, limit);
  }

  getHiddenWeekEventsCount(day: Date, limit = 3): number {
    const total = this.getEventsForWeekDay(day).length;
    return total > limit ? total - limit : 0;
  }

  getWeekRangeLabel(): string {
    const weekStart = this.getWeekStart(this.currentDate);
    const weekEnd = new Date(weekStart);
    weekEnd.setDate(weekEnd.getDate() + 6);
    const fm = (d: Date) => d.toLocaleDateString('en-US', { month: 'short', day: 'numeric', year: 'numeric' });
    return `${fm(weekStart)} – ${fm(weekEnd)}`;
  }

  // ── Time-slot weekly grid ────────────────────────────────────────────────────
  readonly timeSlotStartHour = 6;
  readonly timeSlotEndHour = 22;
  readonly hourHeight = 52;

  get timeSlots(): { label: string; hour: number }[] {
    const slots: { label: string; hour: number }[] = [{ label: 'All Day', hour: -1 }];
    for (let h = this.timeSlotStartHour; h <= this.timeSlotEndHour; h++) {
      const ampm = h >= 12 ? 'PM' : 'AM';
      const h12 = h % 12 || 12;
      slots.push({ label: `${h12} ${ampm}`, hour: h });
    }
    return slots;
  }

  getTimedEventsForWeek(): MeetingEvent[] {
    const weekDates = this.getWeekDates();
    const startKey = this.formatDateKey(weekDates[0]);
    const endKey = this.formatDateKey(weekDates[6]);
    return this.events.filter(e => {
      const key = this.normalizeEventDate(e.eventDate);
      return key >= startKey && key <= endKey && e.startTime;
    }).filter(e => this.matchesSearch(e));
  }

  getEventsInTimeSlot(day: Date, slot: { label: string; hour: number }): MeetingEvent[] {
    if (slot.hour === -1) return []; // All Day – no support yet
    const key = this.formatDateKey(day);
    const list = this.getEventsForDate(day);
    return list.filter(ev => {
      const startH = this.parseHour(ev.startTime);
      return startH === slot.hour;
    });
  }

  private parseHour(timeStr: string): number {
    if (!timeStr) return 0;
    const parts = String(timeStr).split(':');
    return parseInt(parts[0] || '0', 10);
  }

  getEventStyle(ev: MeetingEvent): { top: string; height: string; left: string; width: string } | null {
    const weekDates = this.getWeekDates();
    const dateKey = this.normalizeEventDate(ev.eventDate);
    let dayIndex = -1;
    for (let i = 0; i < weekDates.length; i++) {
      if (this.formatDateKey(weekDates[i]) === dateKey) {
        dayIndex = i;
        break;
      }
    }
    if (dayIndex < 0) return null;

    const startH = this.parseHour(ev.startTime);
    const startM = this.parseMinute(ev.startTime);
    const endH = ev.endTime ? this.parseHour(ev.endTime) : startH + 1;
    const endM = ev.endTime ? this.parseMinute(ev.endTime) : 0;

    const topOffset = (startH - this.timeSlotStartHour) * this.hourHeight + (startM / 60) * this.hourHeight;
    const durationHours = (endH - startH) + (endM - startM) / 60;
    const height = Math.max(this.hourHeight * 0.4, durationHours * this.hourHeight);

    const left = (dayIndex / 7) * 100;
    const width = 100 / 7;

    return {
      top: `${topOffset}px`,
      height: `${height}px`,
      left: `${left}%`,
      width: `${width}%`
    };
  }

  private parseMinute(timeStr: string): number {
    if (!timeStr) return 0;
    const parts = String(timeStr).split(':');
    return parseInt(parts[1] || '0', 10);
  }

  onTimeCellClick(day: Date, slot: { label: string; hour: number }): void {
    this.createEventAtSlot(day, slot);
  }

  createEventAtSlot(day: Date, slot: { label: string; hour: number }): void {
    const dateStr = this.formatDateForApi(day);
    const startHour = (slot.hour < 0) ? 9 : slot.hour;
    const startTime = `${String(startHour).padStart(2, '0')}:00`;
    const endTime = `${String(startHour + 1).padStart(2, '0')}:00`;
    this.templateRouter.navigate('create-event', {
      initialDate: dateStr,
      initialTime: startTime,
      initialEndTime: endTime,
      onSuccess: () => this.refreshCurrentView()
    });
  }

  previousWeek(): void {
    this.currentDate = new Date(this.currentDate);
    this.currentDate.setDate(this.currentDate.getDate() - 7);
    this.loadWeeklyEvents();
  }

  nextWeek(): void {
    this.currentDate = new Date(this.currentDate);
    this.currentDate.setDate(this.currentDate.getDate() + 7);
    this.loadWeeklyEvents();
  }

  goToThisWeek(): void {
    this.currentDate = new Date();
    this.loadWeeklyEvents();
  }

  setViewMode(mode: 'calendar' | 'weekly' | 'list'): void {
    this.viewMode = mode;
    if (mode === 'list') {
      this.loadAllEvents();
    } else if (mode === 'weekly') {
      this.loadWeeklyEvents();
    } else {
      this.loadEvents();
    }
  }

  buildEventsByDate(): void {
    this.eventsByDate.clear();
    this.events.forEach(e => {
      const key = this.normalizeEventDate(e.eventDate);
      if (!this.eventsByDate.has(key)) {
        this.eventsByDate.set(key, []);
      }
      this.eventsByDate.get(key)!.push(e);
    });
  }

  private normalizeEventDate(dateStr: string): string {
    if (!dateStr) return '';
    const s = String(dateStr).split('T')[0];
    if (/^\d{4}-\d{2}-\d{2}$/.test(s)) return s;
    const d = new Date(dateStr);
    if (isNaN(d.getTime())) return s || '';
    return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
  }

  getDaysInMonth(): Date[] {
    const year = this.currentDate.getFullYear();
    const month = this.currentDate.getMonth();
    const firstDay = new Date(year, month, 1);
    const lastDay = new Date(year, month + 1, 0);
    const daysInMonth = lastDay.getDate();
    const startingDayOfWeek = firstDay.getDay();
    const days: Date[] = [];

    for (let i = 0; i < startingDayOfWeek; i++) {
      days.push(new Date(year, month, 0 - i));
    }
    for (let day = 1; day <= daysInMonth; day++) {
      days.push(new Date(year, month, day));
    }
    const remaining = 42 - days.length;
    for (let day = 1; day <= remaining; day++) {
      days.push(new Date(year, month + 1, day));
    }
    return days;
  }

  formatDateKey(date: Date): string {
    const y = date.getFullYear();
    const m = String(date.getMonth() + 1).padStart(2, '0');
    const d = String(date.getDate()).padStart(2, '0');
    return `${y}-${m}-${d}`;
  }

  getEventsForDate(date: Date): MeetingEvent[] {
    const list = this.eventsByDate.get(this.formatDateKey(date)) || [];
    return this.filterBySearch(list);
  }

  private buildLecturePlansByDate(): void {
    this.lecturePlansByDate.clear();
    for (const lp of this.lecturePlans) {
      const key = lp.lectureDate;
      if (!this.lecturePlansByDate.has(key)) {
        this.lecturePlansByDate.set(key, []);
      }
      this.lecturePlansByDate.get(key)!.push(lp);
    }
  }

  getLecturesForDate(date: Date): LecturePlan[] {
    const list = this.lecturePlansByDate.get(this.formatDateKey(date)) || [];
    if (!this.searchTerm?.trim()) {
      return list;
    }
    const term = this.searchTerm.trim().toLowerCase();
    return list.filter(
      (l) =>
        (l.title || '').toLowerCase().includes(term) ||
        (l.subjectName || '').toLowerCase().includes(term) ||
        (l.classDisplayName || '').toLowerCase().includes(term)
    );
  }

  getTotalAgendaCount(date: Date): number {
    return this.getEventsForDate(date).length + this.getLecturesForDate(date).length;
  }

  getCalendarDots(date: Date): string[] {
    const colors: string[] = [];
    for (const e of this.getEventsForDate(date)) {
      if (colors.length >= 3) {
        break;
      }
      colors.push(this.getEventStatusColor(e.status));
    }
    for (const _l of this.getLecturesForDate(date)) {
      if (colors.length >= 3) {
        break;
      }
      colors.push('#8b5cf6');
    }
    return colors;
  }

  private matchesSearch(event: MeetingEvent): boolean {
    if (!this.searchTerm?.trim()) return true;
    const term = this.searchTerm.trim().toLowerCase();
    const title = (event.title || '').toLowerCase();
    const location = (event.location || '').toLowerCase();
    const desc = (event.description || '').toLowerCase();
    return title.includes(term) || location.includes(term) || desc.includes(term);
  }

  private filterBySearch(events: MeetingEvent[]): MeetingEvent[] {
    return events.filter(e => this.matchesSearch(e));
  }

  getFilteredListEvents(): MeetingEvent[] {
    return this.allEvents.filter(e => this.matchesSearch(e));
  }

  isToday(date: Date): boolean {
    const t = new Date();
    return date.getDate() === t.getDate() && date.getMonth() === t.getMonth() && date.getFullYear() === t.getFullYear();
  }

  isCurrentMonth(date: Date): boolean {
    return date.getMonth() === this.currentDate.getMonth() && date.getFullYear() === this.currentDate.getFullYear();
  }

  selectDate(date: Date): void {
    if (this.isCurrentMonth(date)) {
      this.selectedDate = new Date(date);
      this.selectedEvent = null;
    }
  }

  selectEvent(event: MeetingEvent): void {
    this.selectedEvent = event;
    this.templateRouter.navigate('event-detail', {
      event,
      onEventChange: () => this.refreshCurrentView()
    });
  }

  createEventForDate(day: Date): void {
    const dateStr = this.formatDateForApi(day);
    const now = new Date();
    const startTime = day.getDate() === now.getDate() && day.getMonth() === now.getMonth()
      ? `${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}`
      : '09:00';
    const endTime = day.getDate() === now.getDate() && day.getMonth() === now.getMonth()
      ? `${String(now.getHours()).padStart(2, '0')}:${String(Math.min(59, now.getMinutes() + 30)).padStart(2, '0')}`
      : '10:00';
    this.templateRouter.navigate('create-event', {
      initialDate: dateStr,
      initialTime: startTime,
      initialEndTime: endTime,
      onSuccess: () => this.refreshCurrentView()
    });
  }

  toggleMenu(event: MeetingEvent, e: Event): void {
    e.stopPropagation();
    this.openMenuEventId = this.openMenuEventId === event.id ? null : event.id;
  }

  closeMenu(): void {
    this.openMenuEventId = null;
  }

  @HostListener('document:click', ['$event'])
  onDocumentClick(event: MouseEvent): void {
    const target = event.target as HTMLElement;
    if (target?.closest('.event-menu-trigger') || target?.closest('.event-menu-dropdown')) {
      return;
    }
    this.closeMenu();
  }

  previousMonth(): void {
    this.currentDate = new Date(this.currentDate.getFullYear(), this.currentDate.getMonth() - 1, 1);
    this.loadEvents();
  }

  nextMonth(): void {
    this.currentDate = new Date(this.currentDate.getFullYear(), this.currentDate.getMonth() + 1, 1);
    this.loadEvents();
  }

  goToToday(): void {
    this.currentDate = new Date();
    this.selectedDate = new Date();
    this.loadEvents();
  }

  createEvent(): void {
    this.templateRouter.navigate('create-event', {
      onSuccess: () => this.refreshCurrentView()
    });
  }

  openWeeklyLecturePlanner(): void {
    this.templateRouter.navigate('lecture-planner', {
      weeklyMode: true,
      onSuccess: () => this.refreshCurrentView()
    });
  }

  getSelectedDateLectures(): LecturePlan[] {
    return this.getLecturesForDate(this.selectedDate);
  }

  editEvent(event: MeetingEvent): void {
    this.closeMenu();
    this.templateRouter.navigate('create-event', {
      event,
      onSuccess: () => {
        this.refreshCurrentView();
        this.selectedEvent = null;
      }
    });
  }

  private refreshCurrentView(): void {
    if (this.viewMode === 'list') {
      this.loadAllEvents();
    } else if (this.viewMode === 'weekly') {
      this.loadWeeklyEvents();
    } else {
      this.loadEvents();
    }
  }

  cancelEvent(event: MeetingEvent): void {
    if (!confirm(`Cancel event "${event.title}"?`)) return;
    this.closeMenu();
    this.meetingEventService.cancel(event.id).subscribe({
      next: () => {
        this.toastService.showSuccess('Event cancelled');
        this.refreshCurrentView();
        this.selectedEvent = null;
      },
      error: (err) => this.toastService.showError(err.message)
    });
  }

  publishEvent(event: MeetingEvent): void {
    this.closeMenu();
    this.meetingEventService.publish(event.id).subscribe({
      next: () => {
        this.toastService.showSuccess('Event published');
        this.refreshCurrentView();
        this.selectedEvent = null;
      },
      error: (err) => this.toastService.showError(err.message)
    });
  }

  deleteEvent(event: MeetingEvent): void {
    if (!confirm(`Permanently delete event "${event.title}"? This cannot be undone.`)) return;
    this.closeMenu();
    this.meetingEventService.delete(event.id).subscribe({
      next: () => {
        this.toastService.showSuccess('Event deleted');
        this.refreshCurrentView();
        this.selectedEvent = null;
      },
      error: (err) => this.toastService.showError(err.message)
    });
  }

  getSelectedDateEvents(): MeetingEvent[] {
    return this.getEventsForDate(this.selectedDate);
  }

  getSelectedDateFormatted(): string {
    return this.selectedDate.toLocaleDateString('en-US', {
      weekday: 'long', year: 'numeric', month: 'long', day: 'numeric'
    });
  }

  getEventStatusColor(status: string): string {
    switch (status) {
      case 'PUBLISHED': return '#10b981';
      case 'DRAFT': return '#94a3b8';
      case 'CANCELLED': return '#ef4444';
      case 'UPDATED': return '#3b82f6';
      default: return '#64748b';
    }
  }

  /** Light background color for weekly grid event blocks */
  getEventStatusColorLight(status: string): string {
    switch (status) {
      case 'PUBLISHED': return '#d1fae5';
      case 'DRAFT': return '#f1f5f9';
      case 'CANCELLED': return '#fee2e2';
      case 'UPDATED': return '#dbeafe';
      default: return '#f1f5f9';
    }
  }

  formatTimeRange(startTime: string, endTime?: string): string {
    const start = this.formatTime(startTime);
    if (!endTime) return start;
    return `${start} – ${this.formatTime(endTime)}`;
  }

  formatTime(time: string): string {
    if (!time) return '';
    const parts = String(time).split(':');
    const hour = parseInt(parts[0] || '0', 10);
    const m = parts[1] || '00';
    const ampm = hour >= 12 ? 'PM' : 'AM';
    const h12 = hour % 12 || 12;
    return `${h12}:${m} ${ampm}`;
  }

  formatEventDateDay(dateStr: string): string {
    if (!dateStr) return '';
    const d = new Date(dateStr + 'T12:00:00');
    return isNaN(d.getTime()) ? '' : String(d.getDate());
  }

  formatEventDateMonth(dateStr: string): string {
    if (!dateStr) return '';
    const d = new Date(dateStr + 'T12:00:00');
    return isNaN(d.getTime()) ? '' : this.monthNames[d.getMonth()].substring(0, 3);
  }

  close(): void {
    this.templateRouter.closeAndReturnToChat('meeting-events-calendar');
  }
}
