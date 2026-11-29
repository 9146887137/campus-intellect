import { RoleKey } from '../models/campus.models';

/**
 * One entry in the navigation tree.
 *
 * `label` and `description` are label keys resolved through campus-core, never
 * text: the words belong to MULTILINGUAL_CONFIGURATION so an institution can
 * call its faculty "Teachers" without this file changing.
 */
export interface NavNode {
  /** Path segment. Joined with the parent's to make the route. */
  readonly path: string;
  /** Label key. */
  readonly label: string;
  /** Description key, shown under the caption in the shell's launcher. */
  readonly description: string;
  /** Icon class from the icomoon set the campus-core shell bundles. */
  readonly icon: string;
  /** Which roles are offered this entry. Absent means everyone. */
  readonly roles?: readonly RoleKey[];
  /** Sub-entries. A parent is never a page in its own right. */
  readonly children?: readonly NavNode[];
}

/**
 * The whole of Campus Intellect, as two levels.
 *
 * A parent is a grouping, not a destination: clicking it opens its children
 * rather than a page of its own. That is what keeps a rail of forty entries
 * readable, and it is why no parent carries a component.
 *
 * The tree is the single source for three things that used to be written out
 * separately and drift apart:
 *
 *   - the routes this application serves (campus.routes.ts builds them here)
 *   - the rail it draws when running on its own
 *   - the COMPONENT rows campus-core needs to draw the same rail around it
 *     when it is embedded (tools/generate-menu-seed.mjs writes them)
 *
 * `component` is deliberately absent from most entries. A section with no page
 * yet routes to the placeholder, which says so plainly rather than showing an
 * invented screen.
 */
export const NAV_TREE: readonly NavNode[] = [
  {
    path: 'home', label: 'CI_NAV_HOME', description: 'CI_NAV_HOME_DESC', icon: 'dashboard',
    children: [
      { path: 'dashboard', label: 'CI_NAV_DASHBOARD', description: 'CI_NAV_DASHBOARD_DESC', icon: 'dashboard' },
      { path: 'assistant', label: 'CI_NAV_ASSISTANT', description: 'CI_NAV_ASSISTANT_DESC', icon: 'chats-circle-bold' },
      { path: 'multi-agent', label: 'CI_NAV_MULTI_AGENT', description: 'CI_NAV_MULTI_AGENT_DESC', icon: 'tree-structure-bold' },
    ],
  },
  {
    path: 'platform', label: 'CI_NAV_PLATFORM_SECTION', description: 'CI_NAV_PLATFORM_SECTION_DESC',
    icon: 'gear-bold',
    children: [
      { path: 'overview', label: 'CI_NAV_PLATFORM_OVERVIEW', description: 'CI_NAV_PLATFORM_OVERVIEW_DESC', icon: 'gear-bold' },
      { path: 'users', label: 'CI_NAV_PLATFORM_USERS', description: 'CI_NAV_PLATFORM_USERS_DESC', icon: 'users-bold' },
      { path: 'roles', label: 'CI_NAV_PLATFORM_ROLES', description: 'CI_NAV_PLATFORM_ROLES_DESC', icon: 'identification-badge-bold' },
      { path: 'menus', label: 'CI_NAV_PLATFORM_MENUS', description: 'CI_NAV_PLATFORM_MENUS_DESC', icon: 'tree-structure-bold' },
      { path: 'languages', label: 'CI_NAV_PLATFORM_LANGUAGES', description: 'CI_NAV_PLATFORM_LANGUAGES_DESC', icon: 'translate-bold' },
    ],
  },
  {
    path: 'institution', label: 'CI_NAV_INSTITUTION', description: 'CI_NAV_INSTITUTION_DESC', icon: 'buildings-bold',
    children: [
      { path: 'departments', label: 'CI_NAV_DEPARTMENTS', description: 'CI_NAV_DEPARTMENTS_DESC', icon: 'buildings-bold' },
      { path: 'programmes', label: 'CI_NAV_PROGRAMMES', description: 'CI_NAV_PROGRAMMES_DESC', icon: 'graduation-cap-bold' },
      { path: 'batches', label: 'CI_NAV_BATCHES', description: 'CI_NAV_BATCHES_DESC', icon: 'users-bold' },
      { path: 'structure', label: 'CI_NAV_STRUCTURE', description: 'CI_NAV_STRUCTURE_DESC', icon: 'tree-structure-bold' },
      { path: 'academic-years', label: 'CI_NAV_ACADEMIC_YEARS', description: 'CI_NAV_ACADEMIC_YEARS_DESC', icon: 'calendar' },
    ],
  },
  {
    path: 'admissions', label: 'CI_NAV_ADMISSIONS', description: 'CI_NAV_ADMISSIONS_DESC', icon: 'user-list-bold',
    children: [
      { path: 'applications', label: 'CI_NAV_APPLICATIONS', description: 'CI_NAV_APPLICATIONS_DESC', icon: 'user-list-bold' },
      { path: 'cycles', label: 'CI_NAV_CYCLES', description: 'CI_NAV_CYCLES_DESC', icon: 'calendar' },
      { path: 'offers', label: 'CI_NAV_OFFERS', description: 'CI_NAV_OFFERS_DESC', icon: 'certificate-bold' },
      { path: 'interviews', label: 'CI_NAV_INTERVIEWS', description: 'CI_NAV_INTERVIEWS_DESC', icon: 'chalkboard-bold' },
    ],
  },
  {
    path: 'students', label: 'CI_NAV_STUDENTS', description: 'CI_NAV_STUDENTS_DESC', icon: 'student-bold',
    children: [
      { path: 'directory', label: 'CI_NAV_STUDENT_DIRECTORY', description: 'CI_NAV_STUDENT_DIRECTORY_DESC', icon: 'student-bold' },
      { path: 'enrolment', label: 'CI_NAV_ENROLMENT', description: 'CI_NAV_ENROLMENT_DESC', icon: 'user-list-bold' },
      { path: 'attendance', label: 'CI_NAV_ATTENDANCE', description: 'CI_NAV_ATTENDANCE_DESC', icon: 'exam-bold' },
      { path: 'guardians', label: 'CI_NAV_GUARDIANS', description: 'CI_NAV_GUARDIANS_DESC', icon: 'users-bold' },
    ],
  },
  {
    path: 'faculty', label: 'CI_NAV_FACULTY', description: 'CI_NAV_FACULTY_DESC', icon: 'chalkboard-teacher-bold',
    children: [
      { path: 'directory', label: 'CI_NAV_FACULTY_DIRECTORY', description: 'CI_NAV_FACULTY_DIRECTORY_DESC', icon: 'chalkboard-teacher-bold' },
      { path: 'workload', label: 'CI_NAV_WORKLOAD', description: 'CI_NAV_WORKLOAD_DESC', icon: 'chart-line-bold' },
      { path: 'leave', label: 'CI_NAV_LEAVE', description: 'CI_NAV_LEAVE_DESC', icon: 'calendar' },
    ],
  },
  {
    path: 'academics', label: 'CI_NAV_ACADEMICS', description: 'CI_NAV_ACADEMICS_DESC', icon: 'table-bold',
    children: [
      { path: 'timetable', label: 'CI_NAV_TIMETABLE', description: 'CI_NAV_TIMETABLE_DESC', icon: 'table-bold' },
      { path: 'courses', label: 'CI_NAV_COURSES', description: 'CI_NAV_COURSES_DESC', icon: 'notebook-bold' },
      { path: 'lesson-plans', label: 'CI_NAV_LESSON_PLANS', description: 'CI_NAV_LESSON_PLANS_DESC', icon: 'note-bold' },
      { path: 'assignments', label: 'CI_NAV_ASSIGNMENTS', description: 'CI_NAV_ASSIGNMENTS_DESC', icon: 'clipboard-text-bold' },
    ],
  },
  {
    path: 'examinations', label: 'CI_NAV_EXAMINATIONS', description: 'CI_NAV_EXAMINATIONS_DESC', icon: 'exam-bold',
    children: [
      { path: 'schedule', label: 'CI_NAV_EXAM_SCHEDULE', description: 'CI_NAV_EXAM_SCHEDULE_DESC', icon: 'calendar' },
      { path: 'marks', label: 'CI_NAV_MARK_ENTRY', description: 'CI_NAV_MARK_ENTRY_DESC', icon: 'note-pencil-bold' },
      { path: 'results', label: 'CI_NAV_RESULTS', description: 'CI_NAV_RESULTS_DESC', icon: 'certificate-bold' },
      { path: 'revaluation', label: 'CI_NAV_REVALUATION', description: 'CI_NAV_REVALUATION_DESC', icon: 'arrow-counter-clockwise-bold' },
    ],
  },
  {
    path: 'fees', label: 'CI_NAV_FEES', description: 'CI_NAV_FEES_DESC', icon: 'invoice-bold',
    children: [
      { path: 'structures', label: 'CI_NAV_FEE_STRUCTURES', description: 'CI_NAV_FEE_STRUCTURES_DESC', icon: 'invoice-bold' },
      { path: 'invoices', label: 'CI_NAV_INVOICES', description: 'CI_NAV_INVOICES_DESC', icon: 'file-text-bold' },
      { path: 'payments', label: 'CI_NAV_PAYMENTS', description: 'CI_NAV_PAYMENTS_DESC', icon: 'money-bold' },
      { path: 'concessions', label: 'CI_NAV_CONCESSIONS', description: 'CI_NAV_CONCESSIONS_DESC', icon: 'coins-bold' },
    ],
  },
  {
    path: 'documents', label: 'CI_NAV_DOCUMENTS', description: 'CI_NAV_DOCUMENTS_DESC', icon: 'certificate-bold',
    children: [
      { path: 'requests', label: 'CI_NAV_DOC_REQUESTS', description: 'CI_NAV_DOC_REQUESTS_DESC', icon: 'file-text-bold' },
      { path: 'templates', label: 'CI_NAV_DOC_TEMPLATES', description: 'CI_NAV_DOC_TEMPLATES_DESC', icon: 'notebook-bold' },
      { path: 'issued', label: 'CI_NAV_DOC_ISSUED', description: 'CI_NAV_DOC_ISSUED_DESC', icon: 'certificate-bold' },
    ],
  },
  {
    path: 'calendar', label: 'CI_NAV_CALENDAR', description: 'CI_NAV_CALENDAR_DESC', icon: 'event',
    children: [
      { path: 'academic', label: 'CI_NAV_ACADEMIC_CALENDAR', description: 'CI_NAV_ACADEMIC_CALENDAR_DESC', icon: 'event' },
      { path: 'events', label: 'CI_NAV_EVENTS', description: 'CI_NAV_EVENTS_DESC', icon: 'calendar-blank-bold' },
      { path: 'notices', label: 'CI_NAV_NOTICES', description: 'CI_NAV_NOTICES_DESC', icon: 'note-bold' },
    ],
  },
  {
    path: 'analytics', label: 'CI_NAV_ANALYTICS', description: 'CI_NAV_ANALYTICS_DESC', icon: 'chart-line-bold',
    children: [
      { path: 'reports', label: 'CI_NAV_REPORTS', description: 'CI_NAV_REPORTS_DESC', icon: 'chart-bar-bold' },
      { path: 'dashboards', label: 'CI_NAV_DASHBOARDS', description: 'CI_NAV_DASHBOARDS_DESC', icon: 'dashboard' },
    ],
  },
  {
    path: 'administration', label: 'CI_NAV_ADMINISTRATION', description: 'CI_NAV_ADMINISTRATION_DESC', icon: 'shield',
    roles: ['PRINCIPAL', 'INSTITUTE_ADMIN', 'HOD'],
    children: [
      { path: 'workflows', label: 'CI_NAV_WORKFLOWS', description: 'CI_NAV_WORKFLOWS_DESC', icon: 'tree-structure-bold' },
      { path: 'tasks', label: 'CI_NAV_TASKS', description: 'CI_NAV_TASKS_DESC', icon: 'clipboard-bold' },
      { path: 'audit', label: 'CI_NAV_AUDIT', description: 'CI_NAV_AUDIT_DESC', icon: 'shield' },
      { path: 'access', label: 'CI_NAV_ACCESS', description: 'CI_NAV_ACCESS_DESC', icon: 'identification-badge-bold' },
    ],
  },
];

/**
 * The tree a role is offered.
 *
 * A parent whose children are all withheld is dropped with them: an empty
 * grouping is a dead end, and absence is a clearer signal than a heading that
 * opens onto nothing.
 *
 * @param role the signed-in person's role
 * @returns the tree, pruned
 */
export function navigationFor(role: RoleKey): NavNode[] {
  const allowed = (node: NavNode): boolean => !node.roles || node.roles.includes(role);

  const pruned: NavNode[] = [];
  for (const parent of NAV_TREE) {
    if (!allowed(parent)) {
      continue;
    }
    const children = (parent.children ?? []).filter(allowed);
    if (children.length > 0) {
      pruned.push({ ...parent, children });
    }
  }
  return pruned;
}

/** The label key for each role. Resolved through campus-core like any other. */
export const ROLE_LABEL_KEY: Record<RoleKey, string> = {
  PRINCIPAL: 'CI_ROLE_PRINCIPAL',
  INSTITUTE_ADMIN: 'CI_ROLE_INSTITUTE_ADMIN',
  HOD: 'CI_ROLE_HOD',
  TEACHER: 'CI_ROLE_TEACHER',
  STUDENT: 'CI_ROLE_STUDENT',
  PARENT: 'CI_ROLE_PARENT',
};
