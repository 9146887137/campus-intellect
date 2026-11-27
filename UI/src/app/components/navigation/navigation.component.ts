import { Component, OnInit, Input, Output, EventEmitter } from '@angular/core';
import { Router, NavigationEnd } from '@angular/router';
import { AuthService } from '../../services/auth.service';
import { TemplateRouterService } from '../../services/template-router.service';

interface MenuItem {
  label: string;
  icon: string;
  route: string;
  badge?: number;
  expanded?: boolean;
  children?: MenuItem[];
}

@Component({
  selector: 'app-navigation',
  templateUrl: './navigation.component.html',
  styleUrls: ['./navigation.component.scss']
})
export class NavigationComponent implements OnInit {
  @Input() forceExpanded: boolean = false; // For mobile menu toggle
  @Output() collapseStateChanged = new EventEmitter<boolean>();
  @Output() navigated = new EventEmitter<void>();
  isCollapsed: boolean = true; // Start collapsed, expand on hover
  private hoverLeaveTimer: any;
  activeRoute: string = '';
  menuItems: MenuItem[] = [];

  constructor(
    private router: Router,
    private authService: AuthService,
    private templateRouter: TemplateRouterService
  ) {
    this.router.events.subscribe(event => {
      if (event instanceof NavigationEnd) {
        this.activeRoute = event.urlAfterRedirects.split('?')[0];
        this.expandActiveParent();
      }
    });
  }

  ngOnInit(): void {
    this.setupMenuItems();
    this.activeRoute = this.router.url.split('?')[0];
    this.expandActiveParent();
    this.collapseStateChanged.emit(this.isCollapsed);
  }

  expandActiveParent(): void {
    this.menuItems.forEach(item => {
      if (item.children) {
        const childMatches = item.children.some(c => 
          this.activeRoute === c.route || this.activeRoute.startsWith(c.route + '/')
        );
        if (childMatches) {
          item.expanded = true;
        }
      }
    });
  }

  setupMenuItems(): void {
    const isStudent = this.authService.isStudent();
    const isTeacher = this.authService.isTeacher();
    const isInstituteAdmin = this.authService.isInstituteAdmin();
    if (isStudent) {
      this.menuItems = this.getStudentMenuItems();
    } else if (isTeacher && !isInstituteAdmin) {
      this.menuItems = this.getTeacherMenuItems();
    } else {
      this.menuItems = this.getInstituteMenuItems();
    }
  }

  private getStudentMenuItems(): MenuItem[] {
    return [
      { label: 'Dashboard', icon: 'dashboard', route: '/dashboard' },
      { label: 'Campus Agent', icon: 'smart_toy', route: '__agent__' },
      { label: 'Calendar', icon: 'calendar_today', route: '/calendar' },
      {
        label: 'Student Groups',
        icon: 'groups',
        route: '/students/groups'
      },
      {
        label: 'Tasks',
        icon: 'task',
        route: '/tasks',
        children: [
          { label: 'All Tasks', icon: 'list', route: '/tasks/list' },
          { label: 'Today\'s Tasks', icon: 'today', route: '/tasks/today' }
        ]
      },
      {
        label: 'Attendance',
        icon: 'qr_code_scanner',
        route: '/attendance',
        children: [
          { label: 'My Attendance', icon: 'dashboard', route: '/attendance/dashboard' }
        ]
      },
      {
        label: 'Departments',
        icon: 'business',
        route: '/departments',
        children: [
          { label: 'View Departments', icon: 'business', route: '/departments/list' }
        ]
      },
      {
        label: 'My Admission',
        icon: 'how_to_reg',
        route: '/admission',
        children: [
          { label: 'My Progress', icon: 'trending_up', route: '/admission/progress' }
        ]
      },
      { label: 'My Fees', icon: 'account_balance', route: '/accounting/fees' },
      {
        label: 'Document Requests',
        icon: 'description',
        route: '/documents',
        children: [
          { label: 'Request Document', icon: 'add_circle', route: '/documents/request' },
          { label: 'My Requests', icon: 'list', route: '/documents/my-requests' }
        ]
      },
      {
        label: 'Notifications',
        icon: 'notifications',
        route: '/notices',
        children: [
          { label: 'All Notices', icon: 'notifications', route: '/notices/list' }
        ]
      },
      {
        label: 'Emergency Support',
        icon: 'emergency',
        route: '/support',
        children: [
          { label: 'Support', icon: 'support', route: '/support/list' }
        ]
      }
    ];
  }

  private getTeacherMenuItems(): MenuItem[] {
    return [
      { label: 'Dashboard', icon: 'dashboard', route: '/dashboard' },
      { label: 'Campus Agent', icon: 'smart_toy', route: '__agent__' },
      { label: 'Calendar', icon: 'calendar_today', route: '/calendar' },
      {
        label: 'Students',
        icon: 'school',
        route: '/students',
        children: [
          { label: 'Department Students', icon: 'people', route: '/students/list' }
        ]
      },
      {
        label: 'Teachers',
        icon: 'person',
        route: '/teachers',
        children: [
          { label: 'Department Teachers', icon: 'people', route: '/teachers/list' }
        ]
      },
      {
        label: 'Departments',
        icon: 'business',
        route: '/departments',
        children: [
          { label: 'All Departments', icon: 'business', route: '/departments/list' }
        ]
      },
      {
        label: 'Events',
        icon: 'event',
        route: '/events',
        children: [
          { label: 'Meeting Events', icon: 'calendar_month', route: '/events/calendar' },
          { label: 'Events List', icon: 'list', route: '/events/list' }
        ]
      },
      {
        label: 'Notices',
        icon: 'notifications',
        route: '/notices',
        children: [
          { label: 'All Notices', icon: 'notifications', route: '/notices/list' }
        ]
      },
      {
        label: 'Documents',
        icon: 'description',
        route: '/documents',
        children: [
          { label: 'Request Document', icon: 'request_quote', route: '/documents/request' },
          { label: 'Document Management', icon: 'folder_managed', route: '/documents/management' },
          { label: 'Upload Files', icon: 'cloud_upload', route: '/documents/upload' }
        ]
      },
      {
        label: 'Tasks',
        icon: 'task',
        route: '/tasks',
        children: [
          { label: 'All Tasks', icon: 'list', route: '/tasks/list' },
          { label: 'Today\'s Tasks', icon: 'today', route: '/tasks/today' }
        ]
      },
      {
        label: 'Emergency Support',
        icon: 'emergency',
        route: '/support',
        children: [
          { label: 'Risks, Issues & Support', icon: 'support', route: '/support/list' }
        ]
      },
      {
        label: 'Meetings',
        icon: 'meeting',
        route: '/meetings',
        children: [
          { label: 'Schedule Meeting', icon: 'event_available', route: '/meetings/schedule' }
        ]
      },
      {
        label: 'Attendance',
        icon: 'qr_code_scanner',
        route: '/attendance',
        children: [
          { label: 'Dashboard', icon: 'dashboard', route: '/attendance/dashboard' }
        ]
      },
      { label: 'Settings', icon: 'settings', route: '/settings' }
    ];
  }

  private getInstituteMenuItems(): MenuItem[] {
    return [
      {
        label: 'Dashboard',
        icon: 'dashboard',
        route: '/dashboard'
      },
      {
        label: 'Campus Agent',
        icon: 'smart_toy',
        route: '__agent__'
      },
      {
        label: 'Calendar',
        icon: 'calendar_today',
        route: '/calendar'
      },
      {
        label: 'Students',
        icon: 'school',
        route: '/students',
        children: [
          { label: 'All Students', icon: 'people', route: '/students/list' },
          { label: 'Enroll Student', icon: 'person_add', route: '/students/enroll' },
          { label: 'Student Groups', icon: 'groups', route: '/students/groups' }
        ]
      },
      {
        label: 'Teachers',
        icon: 'person',
        route: '/teachers',
        children: [
          { label: 'All Teachers', icon: 'people', route: '/teachers/list' },
          { label: 'Teacher Groups', icon: 'work', route: '/teachers/groups' }
        ]
      },
      {
        label: 'Departments',
        icon: 'business',
        route: '/departments',
        children: [
          { label: 'All Departments', icon: 'business', route: '/departments/list' },
          { label: 'Create Department', icon: 'add_business', route: '/departments/create' }
        ]
      },
      {
        label: 'Events',
        icon: 'event',
        route: '/events',
        children: [
          { label: 'Meeting Events', icon: 'calendar_month', route: '/events/calendar' },
          { label: 'Events List', icon: 'list', route: '/events/list' },
          { label: 'Create Event', icon: 'add_circle', route: '/events/create' }
        ]
      },
      {
        label: 'Notices',
        icon: 'notifications',
        route: '/notices',
        children: [
          { label: 'All Notices', icon: 'notifications', route: '/notices/list' },
          { label: 'Publish Notice', icon: 'publish', route: '/notices/publish' }
        ]
      },
      {
        label: 'Documents',
        icon: 'description',
        route: '/documents',
        children: [
          { label: 'Request Document', icon: 'request_quote', route: '/documents/request' },
          { label: 'Document Management', icon: 'folder_managed', route: '/documents/management' },
          { label: 'Upload Files', icon: 'cloud_upload', route: '/documents/upload' }
        ]
      },
      {
        label: 'Tasks',
        icon: 'task',
        route: '/tasks',
        children: [
          { label: 'All Tasks', icon: 'list', route: '/tasks/list' },
          { label: 'Today\'s Tasks', icon: 'today', route: '/tasks/today' }
        ]
      },
      {
        label: 'Emergency Support',
        icon: 'emergency',
        route: '/support',
        children: [
          { label: 'Risks, Issues & Support', icon: 'support', route: '/support/list' }
        ]
      },
      {
        label: 'Meetings',
        icon: 'meeting',
        route: '/meetings',
        children: [
          { label: 'Schedule Meeting', icon: 'event_available', route: '/meetings/schedule' }
        ]
      },
      {
        label: 'Admission Department',
        icon: 'how_to_reg',
        route: '/admission',
        children: [
          { label: 'Dashboard', icon: 'dashboard', route: '/admission/dashboard' },
          { label: 'In-Progress Enrollments', icon: 'pending_actions', route: '/admission/in-progress' },
          { label: 'Student Progress', icon: 'trending_up', route: '/admission/progress' }
        ]
      },
      {
        label: 'Document Verification',
        icon: 'verified',
        route: '/document-verification',
        children: [
          { label: 'Dashboard', icon: 'dashboard', route: '/document-verification/dashboard' },
          { label: 'Pending Documents', icon: 'pending', route: '/document-verification/pending' },
          { label: 'Verified Documents', icon: 'check_circle', route: '/document-verification/verified' },
          { label: 'Expiring Documents', icon: 'schedule', route: '/document-verification/expiring' }
        ]
      },
      {
        label: 'Accounting Department',
        icon: 'account_balance',
        route: '/accounting',
        children: [
          { label: 'Dashboard', icon: 'dashboard', route: '/accounting/dashboard' },
          { label: 'Fees Management', icon: 'payments', route: '/accounting/fees' },
          { label: 'Pending Fees', icon: 'pending', route: '/accounting/pending' },
          { label: 'Overdue Fees', icon: 'warning', route: '/accounting/overdue' },
          { label: 'Transactions', icon: 'receipt', route: '/accounting/transactions' }
        ]
      },
      {
        label: 'Attendance',
        icon: 'qr_code_scanner',
        route: '/attendance',
        children: [
          { label: 'Dashboard', icon: 'dashboard', route: '/attendance/dashboard' }
        ]
      },
      {
        label: 'Settings',
        icon: 'settings',
        route: '/settings'
      }
    ];
  }

  onNavMouseEnter(): void {
    if (window.innerWidth < 768) return; // Hover only on desktop
    if (this.hoverLeaveTimer) {
      clearTimeout(this.hoverLeaveTimer);
      this.hoverLeaveTimer = null;
    }
    this.isCollapsed = false;
    this.collapseStateChanged.emit(false);
  }

  onNavMouseLeave(): void {
    if (window.innerWidth < 768) return;
    this.hoverLeaveTimer = setTimeout(() => {
      if (!this.forceExpanded) {
        this.isCollapsed = true;
        this.collapseStateChanged.emit(true);
      }
      this.hoverLeaveTimer = null;
    }, 200);
  }

  navigate(route: string, event?: Event): void {
    if (event) {
      event.preventDefault();
      event.stopPropagation();
    }

    if (route === '__agent__') {
      this.templateRouter.navigate('campus-agent');
      this.router.navigateByUrl('/agent').catch(() => {});
      if (window.innerWidth < 768) {
        this.isCollapsed = true;
        this.navigated.emit();
      }
      return;
    }
    
    const normalizedRoute = route.startsWith('/') ? route : '/' + route;
    const templateRoute = this.getTemplateRoute(normalizedRoute);
    
    if (templateRoute && templateRoute.templateRoute) {
      // Open template component FIRST so it shows immediately
      this.templateRouter.navigate(templateRoute.templateRoute, templateRoute.bindingData);
      // Then update URL
      this.router.navigateByUrl(normalizedRoute).catch(() => {});
    } else {
      this.router.navigateByUrl(normalizedRoute).catch(() => {});
    }
    
    if (window.innerWidth < 768) {
      this.isCollapsed = true;
      this.navigated.emit();
    }
  }

  getTemplateRoute(route: string): { templateRoute: string, bindingData?: any } | null {
    // Normalize route (remove trailing slash, ensure leading slash)
    const normalizedRoute = route.startsWith('/') ? route : '/' + route;
    const cleanRoute = normalizedRoute.replace(/\/$/, '');
    
    // Map routes to popup components with binding data
    const getPopupData = (route: string): { templateRoute: string, bindingData?: any } | null => {
      const popupMap: { [key: string]: { templateRoute: string, bindingData?: any } } = {
        '/calendar': { templateRoute: 'student-calendar' },
        '/students/list': { templateRoute: 'students-list' },
        '/students/enroll': { 
          templateRoute: 'enroll-student',
          bindingData: {
            fields: [
              // Personal Information Section
              { name: 'firstName', label: 'First Name', type: 'text', required: true, section: 'personal' },
              { name: 'middleName', label: 'Middle Name', type: 'text', required: false, section: 'personal' },
              { name: 'lastName', label: 'Last Name', type: 'text', required: true, section: 'personal' },
              { name: 'dateOfBirth', label: 'Date of Birth', type: 'date', required: true, section: 'personal' },
              { name: 'gender', label: 'Gender', type: 'select', required: true, options: ['MALE', 'FEMALE', 'OTHER'], section: 'personal' },
              { name: 'bloodGroup', label: 'Blood Group', type: 'select', required: true, options: ['A_POSITIVE', 'A_NEGATIVE', 'B_POSITIVE', 'B_NEGATIVE', 'AB_POSITIVE', 'AB_NEGATIVE', 'O_POSITIVE', 'O_NEGATIVE'], section: 'personal' },
              { name: 'status', label: 'Status', type: 'select', required: true, options: ['ACTIVE', 'INACTIVE', 'GRADUATED', 'TRANSFERRED', 'SUSPENDED', 'DROPPED_OUT'], section: 'personal' },
              // Contact Information Section
              { name: 'email', label: 'Email', type: 'email', required: false, section: 'contact' },
              { name: 'phoneNumber', label: 'Phone Number', type: 'tel', required: false, pattern: '^\\d{10}$', hint: '10 digits only', section: 'contact' },
              // Address Section
              { name: 'address', label: 'Address', type: 'text', required: true, section: 'address' },
              { name: 'city', label: 'City', type: 'text', required: false, section: 'address' },
              { name: 'state', label: 'State', type: 'text', required: false, section: 'address' },
              { name: 'pincode', label: 'Pincode', type: 'text', required: false, section: 'address' },
              // Parent/Guardian Information Section
              { name: 'fatherName', label: 'Father\'s Name', type: 'text', required: true, section: 'parent' },
              { name: 'motherName', label: 'Mother\'s Name', type: 'text', required: false, section: 'parent' },
              { name: 'fatherPhone', label: 'Father\'s Phone', type: 'tel', required: false, pattern: '^\\d{10}$', hint: '10 digits only', section: 'parent' },
              // Academic Information Section
              { name: 'departmentId', label: 'Department', type: 'select', required: true, section: 'academic' },
              { name: 'classId', label: 'Class', type: 'select', required: true, section: 'academic' },
              { name: 'studentId', label: 'Student ID', type: 'text', required: false, section: 'academic', hint: 'Auto-generated if not provided' }
            ]
          }
        },
        '/students/groups': { 
          templateRoute: 'groups-list',
          bindingData: { type: 'STUDENT' }
        },
        '/teachers/list': { templateRoute: 'teachers-list' },
        '/teachers/groups': { 
          templateRoute: 'groups-list',
          bindingData: { type: 'TEACHER' }
        },
        '/departments/list': { templateRoute: 'departments-list' },
        '/departments/create': { templateRoute: 'create-department' },
        '/events/list': { templateRoute: 'meeting-events-calendar', bindingData: { viewMode: 'list' } },
        '/events/calendar': { templateRoute: 'meeting-events-calendar', bindingData: { viewMode: 'calendar' } },
        '/events/create': { templateRoute: 'create-event' },
        '/notices/list': { templateRoute: 'notifications' },
        '/notices/publish': { templateRoute: 'publish-notice' },
        '/documents/request': { templateRoute: 'request-document' },
        '/documents/upload': { templateRoute: 'uploads' },
        '/tasks/list': { templateRoute: 'tasks-list' },
        '/tasks/today': { templateRoute: 'tasks-list' },
        '/meetings/schedule': { templateRoute: 'schedule-meeting' },
        '/lectures/open-scheduling-form': { templateRoute: 'lecture-planner' },
        '/admission/dashboard': { templateRoute: 'admission-dashboard' },
        '/admission/in-progress': { templateRoute: 'student-progress-list' },
        '/admission/progress': { templateRoute: 'student-progress-list' },
        '/document-verification/dashboard': { templateRoute: 'document-verification-dashboard' },
        '/document-verification/pending': { templateRoute: 'pending-documents' },
        '/document-verification/verified': { templateRoute: 'verified-documents' },
        '/document-verification/expiring': { templateRoute: 'expiring-documents' },
        '/accounting/dashboard': { templateRoute: 'accounting-dashboard' },
        '/accounting/fees': { templateRoute: 'fees-management' },
        '/accounting/pending': { templateRoute: 'pending-fees' },
        '/accounting/overdue': { templateRoute: 'overdue-fees' },
        '/accounting/transactions': { templateRoute: 'fee-transactions' },
        '/attendance/dashboard': { templateRoute: 'attendance-dashboard' },
        '/settings': { templateRoute: 'settings-page' }
      };
      
      // Try exact match first
      if (popupMap[route]) {
        return popupMap[route];
      }
      
      // Try with trailing slash
      if (popupMap[route + '/']) {
        return popupMap[route + '/'];
      }
      
      // Try without leading slash
      const routeWithoutSlash = route.startsWith('/') ? route.substring(1) : route;
      if (popupMap['/' + routeWithoutSlash]) {
        return popupMap['/' + routeWithoutSlash];
      }
      
      // No match found
      return null;
    };
    
    return getPopupData(cleanRoute);
  }

  isActive(route: string): boolean {
    return this.activeRoute.startsWith(route);
  }

  /** Parent items with children: only highlight when no child route is active (Figma-style) */
  isParentActive(item: MenuItem): boolean {
    if (this.hasChildren(item)) {
      return false; // Never highlight parent when it has children - only the active child gets highlighted
    }
    return this.isActive(item.route);
  }

  hasChildren(item: MenuItem): boolean {
    return !!(item.children && item.children.length > 0);
  }

  toggleChildren(item: MenuItem, event: Event): void {
    event.preventDefault();
    event.stopPropagation();
    const isExpanded = !this.isCollapsed || this.forceExpanded;
    if (this.hasChildren(item) && isExpanded) {
      // Toggle expansion for parent items
      item.expanded = !item.expanded;
    } else if (!this.hasChildren(item)) {
      // If no children, navigate directly
      this.navigate(item.route, event);
    }
    // If has children and is collapsed, child click will handle navigation
  }
}
