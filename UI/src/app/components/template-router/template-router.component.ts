import { Component, OnInit, OnDestroy, ChangeDetectorRef } from '@angular/core';
import { Subscription } from 'rxjs';
import { TemplateRouterService } from '../../services/template-router.service';

@Component({
  selector: 'app-template-router',
  templateUrl: './template-router.component.html',
  styleUrls: ['./template-router.component.scss']
})
export class TemplateRouterComponent implements OnInit, OnDestroy {
  activeRoutes: Set<string> = new Set();
  routeDataMap: Map<string, any> = new Map();
  private subscription: Subscription = new Subscription();

  constructor(
    private templateRouter: TemplateRouterService,
    private cdr: ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    // Sync immediately with current state - fixes first-click blank screen when component is recreated
    const activeRoutes = this.templateRouter.getActiveRoutes();
    activeRoutes.forEach(r => this.activeRoutes.add(r));
    const routeDataMap = this.templateRouter.getRouteDataMap();
    routeDataMap.forEach((v, k) => this.routeDataMap.set(k, v));
    this.cdr.detectChanges();

    this.subscription = this.templateRouter.route$.subscribe(data => {
      if (data.templateRoute === 'close') {
        // Close the specific route from bindingData, or the last opened one
        const closedRoute = data.bindingData?.closedRoute;
        if (closedRoute) {
          this.activeRoutes.delete(closedRoute);
          this.routeDataMap.delete(closedRoute);
        } else {
          // Clear all routes
          this.activeRoutes.clear();
          this.routeDataMap.clear();
        }
        // Re-sync from service (closeAndReturnToChat may have added campus-agent)
        const current = this.templateRouter.getActiveRoutes();
        current.forEach(r => this.activeRoutes.add(r));
        this.templateRouter.getRouteDataMap().forEach((v, k) => this.routeDataMap.set(k, v));
        this.cdr.detectChanges();
      } else if (data.templateRoute) {
        // Define mutually exclusive route groups
        const listViewRoutes = ['campus-agent', 'students-list', 'teachers-list', 'groups-list', 'departments-list', 'meeting-events-calendar', 'support-list', 'document-request-list', 'document-management'];
        const dashboardRoutes = ['admission-dashboard', 'accounting-dashboard', 'document-verification-dashboard', 'student-progress-list', 'attendance-dashboard'];
        const modalRoutes = ['enroll-student', 'work-group-modal', 'add-teacher', 'create-department'];

        if (data.templateRoute === 'department-academics') {
          this.activeRoutes.delete('departments-list');
          this.routeDataMap.delete('departments-list');
        }
        
        // If navigating to a list view or dashboard, clear all other list views and dashboards
        if (listViewRoutes.includes(data.templateRoute) || dashboardRoutes.includes(data.templateRoute)) {
          // Clear all list views and dashboards (except the one we're navigating to)
          [...listViewRoutes, ...dashboardRoutes].forEach(route => {
            if (route !== data.templateRoute) {
              this.activeRoutes.delete(route);
              this.routeDataMap.delete(route);
            }
          });
        }
        
        // Always set/update the new route
        this.activeRoutes.add(data.templateRoute);
        if (data.bindingData) {
          this.routeDataMap.set(data.templateRoute, data.bindingData);
        } else if (!this.routeDataMap.has(data.templateRoute)) {
          this.routeDataMap.set(data.templateRoute, null);
        }
        
        this.cdr.detectChanges();
      }
    });
  }

  ngOnDestroy(): void {
    this.subscription.unsubscribe();
  }

  hasRoute(route: string): boolean {
    return this.activeRoutes.has(route);
  }

  getChatPanelRoute(): string | null {
    return this.templateRouter.getChatPanelRoute();
  }

  getBindingData(route: string): any {
    return this.routeDataMap.get(route) || null;
  }

  getActiveRoutesString(): string {
    return Array.from(this.activeRoutes).join(', ') || 'none';
  }

  private panelTitleMap: Record<string, string> = {
    'schedule-meeting': 'Meeting Manager',
    'lecture-planner': 'Lecture Planner',
    'uploads': 'Upload Files',
    'enroll-student': 'Student Enrollment',
    'create-department': 'Create Department',
    'create-event': 'Create Event',
    'event-detail': 'Event Details',
    'publish-notice': 'Publish Notice',
    'work-group-modal': 'Work Group',
    'request-document': 'Request Document',
    'students-list': 'Students List',
    'teachers-list': 'Teachers List',
    'groups-list': 'Groups List',
    'departments-list': 'Departments List',
    'meeting-events-calendar': 'Meeting Events Calendar',
    'tasks-list': "Today's Tasks",
    'student-calendar': 'Student Calendar',
    'admission-dashboard': 'Admission Dashboard',
    'accounting-dashboard': 'Accounting Dashboard',
    'document-verification-dashboard': 'Document Verification',
    'student-progress-list': 'Student Progress',
    'create-teacher-group': 'Create Teacher Group',
    'add-teacher': 'Add Teacher',
    'department-academics': 'Department Academics',
    'subject-details': 'Subject Details',
    'profile-popup': 'Profile',
    'notifications': 'Notifications',
    'attendance-dashboard': 'Attendance',
    'support-list': 'Risks, Issues & Support',
    'document-request-list': 'My Document Requests',
    'document-management': 'Document Management',
    'add-support': 'Add Support Request',
    'support-detail-modal': 'Support Request Details',
    'create-payment': 'Record Payment',
    'create-fee': 'Create Fee',
    'settings-page': 'Settings'
  };

  getPanelTitle(): string {
    const route = this.getChatPanelRoute();
    if (!route) return '';
    // Dynamic title for groups-list based on type
    if (route === 'groups-list') {
      const data = this.getBindingData(route);
      const type = data?.type || 'TEACHER';
      return type === 'STUDENT' ? 'Student Groups' : 'Teacher Groups';
    }
    return this.panelTitleMap[route] || route.split('-').map(w => w.charAt(0).toUpperCase() + w.slice(1)).join(' ');
  }

  closePanel(): void {
    const route = this.getChatPanelRoute();
    if (route) {
      this.templateRouter.close(route);
    }
  }

  /** True when route is shown inside chat panel (don't render standalone) */
  isInChatPanel(route: string): boolean {
    return this.hasRoute('campus-agent') && this.getChatPanelRoute() === route;
  }
}
