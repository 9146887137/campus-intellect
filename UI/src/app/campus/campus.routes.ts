import { Routes } from '@angular/router';
import { NAV_TREE, NavNode } from './core/nav/navigation';
import { ShellComponent } from './layout/shell.component';

/**
 * The pages that are actually built.
 *
 * Keyed by the route the navigation tree produces. Anything not listed here is
 * routed to the placeholder, which says plainly that it is not built yet
 * rather than showing an invented screen. Adding a page is one line here; the
 * tree already carries its route, caption and description.
 */
const BUILT_PAGES: Record<string, () => Promise<unknown>> = {
  'home/dashboard': () => import('./features/dashboard/dashboard.page').then((m) => m.DashboardPage),
  'home/assistant': () => import('./features/assistant/assistant.page').then((m) => m.AssistantPage),
  'home/platform': () => import('./features/landing/landing.page').then((m) => m.LandingPage),
  'platform/overview': () =>
    import('./features/platform/platform-overview.page').then((m) => m.PlatformOverviewPage),
  'platform/users': () =>
    import('./features/platform/platform-users.page').then((m) => m.PlatformUsersPage),
  'platform/roles': () =>
    import('./features/platform/platform-roles.page').then((m) => m.PlatformRolesPage),
  'home/multi-agent': () => import('./features/assistant/multi-agent.page').then((m) => m.MultiAgentPage),
  'institution/departments': () => import('./features/departments/departments.page').then((m) => m.DepartmentsPage),
  'institution/programmes': () => import('./features/programs/programs.page').then((m) => m.ProgramsPage),
  'institution/batches': () => import('./features/batches/batches.page').then((m) => m.BatchesPage),
  'admissions/applications': () => import('./features/admissions/admissions.page').then((m) => m.AdmissionsPage),
  'admissions/cycles': () => import('./features/admissions/cycles.page').then((m) => m.CyclesPage),
  'students/directory': () => import('./features/students/students.page').then((m) => m.StudentsPage),
  'faculty/directory': () => import('./features/faculty/faculty.page').then((m) => m.FacultyPage),
};

/**
 * The detail pages, which the navigation tree knows nothing about.
 *
 * A department's page is reached from a row, not from the rail, so it has no
 * entry in the tree - but it still belongs to the section it sits under, which
 * is why its path starts with that section's.
 */
const DETAIL_PAGES: Record<string, () => Promise<unknown>> = {
  'admissions/applications/:publicId': () =>
    import('./features/admissions/application-detail.page').then((m) => m.ApplicationDetailPage),
  'institution/departments/:publicId': () =>
    import('./features/departments/department-detail.page').then((m) => m.DepartmentDetailPage),
  'faculty/directory/:publicId': () =>
    import('./features/faculty/staff-detail.page').then((m) => m.StaffDetailPage),
  'students/directory/:publicId': () =>
    import('./features/students/student-detail.page').then((m) => m.StudentDetailPage),
};

/**
 * Turns one navigation entry into its route.
 *
 * The caption and description keys travel with the route, so the placeholder
 * can render a real heading for a section that has no component, and so the
 * breadcrumb has something to read without consulting the tree again.
 */
function toRoute(parent: NavNode, child: NavNode) {
  const path = `${parent.path}/${child.path}`;
  const built = BUILT_PAGES[path];

  return {
    path,
    data: {
      titleKey: child.label,
      descriptionKey: child.description,
      parentKey: parent.label,
    },
    loadComponent: built
      ? (built as () => Promise<never>)
      : () => import('./features/shared/placeholder.page').then((m) => m.PlaceholderPage),
  };
}

/**
 * Every screen, inside the one frame.
 *
 * Built from the navigation tree rather than listed by hand: a rail entry with
 * no route and a route with no rail entry are both bugs nobody notices until
 * someone clicks, and generating one from the other makes them impossible.
 *
 * The frame itself is not lazy. It is on screen for the whole session, so
 * deferring it would only delay the first paint.
 */
function buildChildRoutes(): Routes {
  const routes: Routes = [
    { path: '', pathMatch: 'full', redirectTo: 'home/dashboard' },
  ];

  for (const parent of NAV_TREE) {
    for (const child of parent.children ?? []) {
      routes.push(toRoute(parent, child));
    }
    // A parent is a grouping, not a page: landing on one opens its first child.
    const first = parent.children?.[0];
    if (first) {
      routes.push({ path: parent.path, pathMatch: 'full', redirectTo: `${parent.path}/${first.path}` });
    }
  }

  for (const [path, page] of Object.entries(DETAIL_PAGES)) {
    routes.push({ path, loadComponent: page as () => Promise<never> });
  }

  routes.push({ path: '**', redirectTo: 'home/dashboard' });
  return routes;
}

export const CAMPUS_ROUTES: Routes = [
  {
    path: '',
    component: ShellComponent,
    children: buildChildRoutes(),
  },
];
