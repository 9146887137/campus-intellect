import { Component, OnInit, OnDestroy, ChangeDetectorRef } from '@angular/core';
import { Router, ActivatedRoute, NavigationEnd } from '@angular/router';
import { filter } from 'rxjs/operators';
import { DashboardService } from '../../services/dashboard.service';
import { DashboardData, Institute, InstituteStats, DashboardFilters } from '../../models/institute.model';
import { TemplateRouterService } from '../../services/template-router.service';
import { MeetingEventService } from '../../services/meeting-event.service';
import { AuthService } from '../../services/auth.service';

@Component({
  selector: 'app-dashboard',
  templateUrl: './dashboard.component.html',
  styleUrls: ['./dashboard.component.scss']
})
export class DashboardComponent implements OnInit, OnDestroy {
  dashboardData: DashboardData | null = null;
  institute: Institute | null = null;
  stats: InstituteStats | null = null;
  loading: boolean = true;
  filters: DashboardFilters = {};
  isNavigationCollapsed: boolean = false;
  mobileNavOpen: boolean = false;
  upcomingEventsCount: number = 0;
  isStudent: boolean = false;
  private profilePopupListener?: (event: Event) => void;
  private routeSubscription: any;
  private templateRouteSubscription: any;
  currentRoute: string = '';

  constructor(
    private dashboardService: DashboardService,
    private templateRouter: TemplateRouterService,
    private meetingEventService: MeetingEventService,
    public authService: AuthService,
    private router: Router,
    private activatedRoute: ActivatedRoute,
    private cdr: ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    this.isStudent = this.authService.isStudent();
    this.loadDashboardData();
    this.loadUpcomingEventsCount();
    
    // Listen to route changes for proper navigation
    this.routeSubscription = this.router.events.pipe(
      filter(event => event instanceof NavigationEnd)
    ).subscribe((event: any) => {
      const url = event.url.split('?')[0];
      this.currentRoute = url;
      this.handleRouteChange(url);
      this.cdr.detectChanges();
    });
    
    // Subscribe to template router - trigger change detection when routes change
    this.templateRouteSubscription = this.templateRouter.route$.subscribe(() => {
      this.cdr.detectChanges();
    });
    
    // Handle initial route
    this.currentRoute = this.router.url.split('?')[0];
    this.handleRouteChange(this.currentRoute);
    this.cdr.detectChanges();
    
    // Listen for profile popup event
    this.profilePopupListener = (event: Event) => {
      const customEvent = event as CustomEvent;
      if (customEvent.detail?.needsUpdate) {
        this.templateRouter.navigate('profile-popup', { needsUpdate: true });
      }
    };
    window.addEventListener('showProfilePopup', this.profilePopupListener);
  }

  handleRouteChange(url: string): void {
    const cleanUrl = (url || '').split('?')[0].replace(/\/$/, '') || '/';
    
    // Map URL paths to template routes
    const routeMap: { [key: string]: string } = {
      '/dashboard': '',
      '/agent': 'campus-agent',
      '/students/list': 'students-list',
      '/students/enroll': 'enroll-student',
      '/students/groups': 'groups-list-student',
      '/teachers/list': 'teachers-list',
      '/teachers/groups': 'groups-list-teacher',
      '/departments/list': 'departments-list',
      '/departments/create': 'create-department',
      '/events/list': 'meeting-events-calendar',
      '/events/calendar': 'meeting-events-calendar',
      '/events/create': 'create-event',
      '/notices/list': 'notifications',
      '/notices/publish': 'publish-notice',
      '/documents/request': 'request-document',
      '/documents/my-requests': 'document-request-list',
      '/documents/management': 'document-management',
      '/documents/upload': 'uploads',
      '/tasks/list': 'tasks-list',
      '/tasks/today': 'tasks-list',
      '/meetings/schedule': 'schedule-meeting',
      '/lectures/open-scheduling-form': 'lecture-planner',
      '/calendar': 'student-calendar',
      '/admission/dashboard': 'admission-dashboard',
      '/admission/in-progress': 'student-progress-list',
      '/admission/progress': 'student-progress-list',
      '/accounting/dashboard': 'accounting-dashboard',
      '/accounting/fees': 'accounting-dashboard',
      '/accounting/pending': 'accounting-dashboard',
      '/accounting/overdue': 'accounting-dashboard',
      '/accounting/transactions': 'accounting-dashboard',
      '/document-verification/dashboard': 'document-verification-dashboard',
      '/document-verification/pending': 'document-verification-dashboard',
      '/document-verification/verified': 'document-verification-dashboard',
      '/document-verification/expiring': 'document-verification-dashboard',
      '/support/list': 'support-list',
      '/settings': 'settings-page'
    };

    const templateRoute = routeMap[cleanUrl];
    
    if (cleanUrl === '/dashboard') {
      this.templateRouter.closeAll();
    } else if (templateRoute && templateRoute !== '') {
      // Preserve AI-provided bindingData in split view.
      // Chat transfer opens campus-agent + target route with bindingData, then URL sync
      // triggers this handler. Re-navigating the same route here without bindingData
      // would overwrite/clear prefilled values.
      if (this.templateRouter.hasRoute('campus-agent') && this.templateRouter.hasRoute(templateRoute)) {
        return;
      }
      if (templateRoute === 'groups-list-student') {
        this.templateRouter.navigate('groups-list', { type: 'STUDENT' });
      } else if (templateRoute === 'groups-list-teacher') {
        this.templateRouter.navigate('groups-list', { type: 'TEACHER' });
      } else if (templateRoute === 'student-progress-list' && this.authService.isStudent()) {
        this.templateRouter.navigate('student-progress-list', { isStudentView: true });
      } else if (templateRoute === 'meeting-events-calendar' && cleanUrl === '/events/list') {
        this.templateRouter.navigate('meeting-events-calendar', { viewMode: 'list' });
      } else if (templateRoute === 'meeting-events-calendar') {
        this.templateRouter.navigate('meeting-events-calendar', { viewMode: 'calendar' });
      } else {
        this.templateRouter.navigate(templateRoute);
      }
    }
  }

  ngOnDestroy(): void {
    if (this.profilePopupListener) {
      window.removeEventListener('showProfilePopup', this.profilePopupListener);
    }
    this.routeSubscription?.unsubscribe();
    this.templateRouteSubscription?.unsubscribe();
  }

  loadDashboardData(): void {
    this.dashboardService.getDashboardData().subscribe({
      next: (data) => {
        this.dashboardData = data;
        this.institute = data.institute;
        this.stats = data.stats;
        this.loading = false;
        this.cdr.detectChanges();
      },
      error: (error) => {
        console.error('Error loading dashboard data:', error);
        this.loading = false;
        this.dashboardData = this.dashboardService.getEmptyDashboardData();
        this.institute = this.dashboardData.institute;
        this.stats = this.dashboardData.stats;
        this.cdr.detectChanges();
      }
    });
  }

  loadUpcomingEventsCount(): void {
    const institutionId = this.authService.getCurrentInstitutionId();
    if (!institutionId) return;
    this.meetingEventService.getAllByInstitution(institutionId).subscribe({
      next: (events) => {
        const today = new Date();
        today.setHours(0, 0, 0, 0);
        this.upcomingEventsCount = events.filter(
          e => e.status !== 'CANCELLED' && new Date(e.eventDate) >= today
        ).length;
        this.cdr.detectChanges();
      },
      error: () => { this.upcomingEventsCount = 0; }
    });
  }

  openCampusAgent(): void {
    this.templateRouter.navigate('campus-agent');
    this.router.navigateByUrl('/agent').catch(() => {});
  }

  onFiltersChange(filters: DashboardFilters): void {
    this.filters = filters;
    // In future, reload data based on filters
    // For now, components will handle filtering internally
  }

  onNavigationCollapseChanged(collapsed: boolean): void {
    this.isNavigationCollapsed = collapsed;
  }

  hasActiveRoute(): boolean {
    const routes = this.templateRouter.getActiveRoutes();
    if (routes.length === 0) return false;
    // Overlay-style routes should not hide dashboard background content.
    if (routes.length === 1 && (routes[0] === 'event-detail' || routes[0] === 'notifications')) return false;
    return true;
  }

  hasCampusAgentRoute(): boolean {
    return this.templateRouter.hasRoute('campus-agent');
  }

  isChatSplitViewActive(): boolean {
    return this.templateRouter.isChatSplitViewActive();
  }
}

