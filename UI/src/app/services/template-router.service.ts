import { Injectable } from '@angular/core';
import { Router } from '@angular/router';
import { Subject } from 'rxjs';

export interface TemplateRouteData {
  templateRoute: string;
  bindingData?: any;
}

@Injectable({
  providedIn: 'root'
})
export class TemplateRouterService {
  private routeSubject = new Subject<TemplateRouteData>();
  public route$ = this.routeSubject.asObservable();
  private modalStack: TemplateRouteData[] = [];

  constructor(private router: Router) {}

  navigate(templateRoute: string, bindingData?: any): void {
    const routeData: TemplateRouteData = { templateRoute, bindingData };
    // Mutually exclusive list views - only one can be active at a time
    // Keep campus-agent when navigating to list/dashboard routes (so they open in chat right panel)
    const listViewRoutes = ['students-list', 'teachers-list', 'groups-list', 'departments-list', 'meeting-events-calendar', 'support-list', 'document-request-list', 'document-management'];
    const dashboardRoutes = ['admission-dashboard', 'accounting-dashboard', 'document-verification-dashboard', 'student-progress-list'];
    const exclusiveRoutes = [...listViewRoutes, ...dashboardRoutes];

    if (exclusiveRoutes.includes(templateRoute) || templateRoute === 'campus-agent') {
      // Remove other list views and dashboards from stack, but NEVER remove campus-agent (so components open in chat right panel)
      this.modalStack = this.modalStack.filter(r =>
        r.templateRoute === 'campus-agent' ||
        !exclusiveRoutes.includes(r.templateRoute) ||
        r.templateRoute === templateRoute
      );
    }
    // Opening department-academics from departments list should replace the list (otherwise standalone list stays mounted and covers the panel)
    if (templateRoute === 'department-academics') {
      this.modalStack = this.modalStack.filter(r => r.templateRoute !== 'departments-list');
    }

    // Remove if already exists to avoid duplicates
    const existingIndex = this.modalStack.findIndex(r => r.templateRoute === templateRoute);
    if (existingIndex > -1) {
      this.modalStack.splice(existingIndex, 1);
    }
    this.modalStack.push(routeData);
    this.routeSubject.next(routeData);
  }

  close(routeName?: string): void {
    if (routeName) {
      // Close specific route - remove from stack
      const index = this.modalStack.findIndex(r => r.templateRoute === routeName);
      if (index > -1) {
        this.modalStack.splice(index, 1);
      }
      // Always send close event even if route wasn't in stack
      // This allows the component to close routes that were cleared due to conflicts
      this.routeSubject.next({ templateRoute: 'close', bindingData: { closedRoute: routeName } });
    } else if (this.modalStack.length > 0) {
      // Close the last opened route (topmost modal)
      const closedRoute = this.modalStack.pop();
      this.routeSubject.next({ templateRoute: 'close', bindingData: { closedRoute: closedRoute?.templateRoute } });
    } else {
      // Fallback: close all
      this.routeSubject.next({ templateRoute: 'close' });
    }
  }

  closeAll(): void {
    this.modalStack = [];
    this.routeSubject.next({ templateRoute: 'close' });
  }

  getCurrentRoute(): string {
    return this.modalStack.length > 0 ? this.modalStack[this.modalStack.length - 1].templateRoute : '';
  }

  hasActiveRoutes(): boolean {
    return this.modalStack.length > 0;
  }

  hasRoute(route: string): boolean {
    return this.modalStack.some(r => r.templateRoute === route);
  }

  getActiveRoutes(): string[] {
    return this.modalStack.map(r => r.templateRoute);
  }

  getRouteDataMap(): Map<string, any> {
    const map = new Map<string, any>();
    this.modalStack.forEach(r => {
      map.set(r.templateRoute, r.bindingData ?? null);
    });
    return map;
  }

  /** Routes that open in the right panel when campus-agent is active */
  private chatPanelRoutes = [
    'schedule-meeting', 'lecture-planner', 'uploads', 'enroll-student', 'create-department', 'create-event', 'publish-notice',
    'work-group-modal', 'request-document',
    'students-list', 'teachers-list', 'groups-list', 'departments-list', 'meeting-events-calendar', 'support-list',
    'document-request-list', 'document-management',
    'add-support', 'support-detail-modal',
    'tasks-list', 'student-calendar',
    'admission-dashboard', 'accounting-dashboard', 'document-verification-dashboard', 'student-progress-list',
    'create-teacher-group', 'add-teacher', 'department-academics', 'subject-details', 'profile-popup', 'notifications',
    'create-payment',
    'create-fee',
    'settings-page'
  ];

  /** Returns the active route in chat right panel, or null if not in split view */
  getChatPanelRoute(): string | null {
    if (!this.hasRoute('campus-agent')) return null;
    const routes = this.getActiveRoutes();
    for (let i = routes.length - 1; i >= 0; i--) {
      if (this.chatPanelRoutes.includes(routes[i])) return routes[i];
    }
    return null;
  }

  /** True when chat split view is active (campus-agent + component in right panel) */
  isChatSplitViewActive(): boolean {
    return this.getChatPanelRoute() !== null;
  }

  /** Close a route and return to chat if stack would be empty - prevents blank screen */
  closeAndReturnToChat(routeName: string): void {
    const index = this.modalStack.findIndex(r => r.templateRoute === routeName);
    const hadCampusAgent = this.hasRoute('campus-agent');
    if (index > -1) {
      this.modalStack.splice(index, 1);
    }
    this.routeSubject.next({ templateRoute: 'close', bindingData: { closedRoute: routeName } });
    // If no campus-agent in stack, navigate to chat (prevents blank screen)
    if (!hadCampusAgent && !this.hasRoute('campus-agent')) {
      // Use navigate() for consistent state, then update URL so dashboard syncs
      this.navigate('campus-agent');
      setTimeout(() => this.router.navigateByUrl('/agent', { replaceUrl: true }).catch(() => {}), 0);
    }
  }
}

