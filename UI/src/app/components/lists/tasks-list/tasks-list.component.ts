import { Component, OnInit, OnDestroy, OnChanges, SimpleChanges, Input } from '@angular/core';
import { firstAiScalar } from '../../../utils/ai-binding-prefill';
import { TemplateRouterService } from '../../../services/template-router.service';
import { Task } from '../../../models/chat.model';
import { LecturePlanService, LecturePlan } from '../../../services/lecture-plan.service';
import { AuthService } from '../../../services/auth.service';
import { ClassService, ClassInfo } from '../../../services/class.service';

@Component({
  selector: 'app-tasks-list',
  templateUrl: './tasks-list.component.html',
  styleUrls: ['./tasks-list.component.scss']
})
export class TasksListComponent implements OnInit, OnDestroy, OnChanges {
  @Input() bindingData: any;
  @Input() hideCloseButton = false;

  tasks: Task[] = [];
  filteredTasks: Task[] = [];
  loading = true;
  department = 'CSE';

  classes: ClassInfo[] = [];
  /** Filter lecture plans by class (coordinators); teachers only see their assignments */
  selectedClassId: number | null = null;

  currentPage = 1;
  itemsPerPage = 10;
  totalPages = 1;

  searchTerm = '';
  statusFilter = '';
  priorityFilter = '';

  selectedTasks = new Set<string>();
  selectAll = false;
  showActionMenu: string | null = null;
  expandedTaskId: string | null = null;

  constructor(
    private templateRouter: TemplateRouterService,
    private lecturePlanService: LecturePlanService,
    private authService: AuthService,
    private classService: ClassService
  ) {}

  ngOnInit(): void {
    document.body.style.overflow = 'hidden';
    this.applyAiBindingPrefill();
    this.loadClassesThenTasks();
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['bindingData']) {
      this.applyAiBindingPrefill();
      this.loadTasks();
    }
  }

  private applyAiBindingPrefill(): void {
    const b = this.bindingData;
    if (!b || typeof b !== 'object') return;
    const dept = firstAiScalar(b, 'department', 'departmentCode', 'departmentName');
    if (dept !== null) this.department = String(dept);
    const cid = firstAiScalar(b, 'classInfoId', 'classId');
    if (cid !== null && !Number.isNaN(Number(cid))) {
      this.selectedClassId = Number(cid);
    }
    const st = firstAiScalar(b, 'searchTerm', 'query');
    if (st !== null) this.searchTerm = String(st);
  }

  ngOnDestroy(): void {
    document.body.style.overflow = '';
  }

  private loadClassesThenTasks(): void {
    const institutionId = this.authService.getCurrentInstitutionId();
    if (!institutionId) {
      this.loadTasks();
      return;
    }
    this.classService.getAllByInstitutionId(institutionId).subscribe({
      next: (c) => {
        this.classes = c || [];
        this.loadTasks();
      },
      error: () => {
        this.classes = [];
        this.loadTasks();
      }
    });
  }

  onClassFilterChange(): void {
    this.loadTasks();
  }

  loadTasks(): void {
    this.loading = true;
    const institutionId = this.authService.getCurrentInstitutionId();
    if (!institutionId) {
      this.tasks = [];
      this.applyFilters();
      this.loading = false;
      return;
    }

    const today = new Date();
    const start = new Date(today);
    start.setDate(start.getDate() - 7);
    const end = new Date(today);
    end.setDate(end.getDate() + 90);
    const startDate = start.toISOString().split('T')[0];
    const endDate = end.toISOString().split('T')[0];

    const teacherScoped =
      this.authService.isTeacher() && !this.authService.isInstituteAdmin() && !this.authService.isHod();
    const classId = this.selectedClassId;

    const req$ = teacherScoped
      ? this.lecturePlanService.getMyAssignments(startDate, endDate, classId)
      : this.lecturePlanService.getCalendar(institutionId, startDate, endDate, classId);

    req$.subscribe({
      next: (plans) => {
        this.tasks = (plans || []).map((p) => this.mapPlanToTask(p));
        this.applyFilters();
        this.loading = false;
      },
      error: (err) => {
        console.error('Error loading lecture tasks:', err);
        this.tasks = [];
        this.applyFilters();
        this.loading = false;
      }
    });
  }

  private mapPlanToTask(p: LecturePlan): Task {
    const tr = p.teacherResponse || 'PENDING';
    let priority = 'Medium';
    if (tr === 'PENDING') priority = 'High';
    else if (tr === 'ACCEPTED') priority = 'Low';
    else if (tr === 'REJECTED' || tr === 'QUERY_RAISED') priority = 'Medium';

    return {
      id: String(p.id),
      title: p.title,
      teacherName: p.assignedTeacherName || '—',
      className: p.classDisplayName || '—',
      department: this.department,
      fromTime: this.formatTime(p.startTime),
      toTime: p.endTime ? this.formatTime(p.endTime) : '—',
      date: p.lectureDate,
      status: tr,
      priority,
      lecturePlanId: p.id,
      teacherResponse: tr,
      teacherQuery: p.teacherQuery,
      syllabusUnit: p.syllabusUnit,
      subtasks: (p.subtasks || []).map((s) => ({ title: s.title, sortOrder: s.sortOrder }))
    };
  }

  private formatTime(t: string): string {
    if (!t) return '—';
    const parts = t.split(':');
    if (parts.length < 2) return t;
    let h = parseInt(parts[0], 10);
    const m = parts[1];
    const ampm = h >= 12 ? 'PM' : 'AM';
    h = h % 12;
    if (h === 0) h = 12;
    return `${h}:${m} ${ampm}`;
  }

  applyFilters(): void {
    this.filteredTasks = this.tasks.filter((task) => {
      const matchesSearch =
        !this.searchTerm ||
        task.title.toLowerCase().includes(this.searchTerm.toLowerCase()) ||
        task.teacherName.toLowerCase().includes(this.searchTerm.toLowerCase()) ||
        task.className.toLowerCase().includes(this.searchTerm.toLowerCase());

      const matchesStatus = !this.statusFilter || task.status === this.statusFilter;
      const matchesPriority = !this.priorityFilter || task.priority === this.priorityFilter;

      return matchesSearch && matchesStatus && matchesPriority;
    });

    this.totalPages = Math.ceil(this.filteredTasks.length / this.itemsPerPage) || 1;
    this.currentPage = 1;
  }

  get paginatedTasks(): Task[] {
    const start = (this.currentPage - 1) * this.itemsPerPage;
    return this.filteredTasks.slice(start, start + this.itemsPerPage);
  }

  toggleExpand(task: Task): void {
    if (!task.lecturePlanId || !task.subtasks?.length) return;
    this.expandedTaskId = this.expandedTaskId === task.id ? null : task.id;
  }

  toggleSelectAll(): void {
    if (this.selectAll) {
      this.paginatedTasks.forEach((task) => this.selectedTasks.add(task.id));
    } else {
      this.paginatedTasks.forEach((task) => this.selectedTasks.delete(task.id));
    }
  }

  toggleSelect(taskId: string): void {
    if (this.selectedTasks.has(taskId)) {
      this.selectedTasks.delete(taskId);
    } else {
      this.selectedTasks.add(taskId);
    }
    this.selectAll = this.paginatedTasks.every((t) => this.selectedTasks.has(t.id));
  }

  toggleActionMenu(taskId: string, event?: Event): void {
    event?.stopPropagation();
    this.showActionMenu = this.showActionMenu === taskId ? null : taskId;
  }

  closeActionMenu(): void {
    this.showActionMenu = null;
  }

  acceptTask(task: Task): void {
    if (!task.lecturePlanId) return;
    this.closeActionMenu();
    this.lecturePlanService.teacherResponse(task.lecturePlanId, { responseStatus: 'ACCEPTED' }).subscribe({
      next: () => this.loadTasks(),
      error: (e) => alert(e.message || 'Failed')
    });
  }

  rejectTask(task: Task): void {
    if (!task.lecturePlanId) return;
    this.closeActionMenu();
    const reason = window.prompt('Optional note for rejection:', '');
    this.lecturePlanService
      .teacherResponse(task.lecturePlanId, { responseStatus: 'REJECTED', queryText: reason || undefined })
      .subscribe({
        next: () => this.loadTasks(),
        error: (e) => alert(e.message || 'Failed')
      });
  }

  queryTask(task: Task): void {
    if (!task.lecturePlanId) return;
    this.closeActionMenu();
    const q = window.prompt('Describe your question or clarification for HOD:', '');
    if (!q?.trim()) return;
    this.lecturePlanService
      .teacherResponse(task.lecturePlanId, { responseStatus: 'QUERY_RAISED', queryText: q.trim() })
      .subscribe({
        next: () => this.loadTasks(),
        error: (e) => alert(e.message || 'Failed')
      });
  }

  onSearch(): void {
    this.applyFilters();
  }

  onStatusFilterChange(status: string): void {
    this.statusFilter = status;
    this.applyFilters();
  }

  onPriorityFilterChange(priority: string): void {
    this.priorityFilter = priority;
    this.applyFilters();
  }

  goToPage(page: number): void {
    if (page >= 1 && page <= this.totalPages) {
      this.currentPage = page;
    }
  }

  previousPage(): void {
    if (this.currentPage > 1) this.currentPage--;
  }

  nextPage(): void {
    if (this.currentPage < this.totalPages) this.currentPage++;
  }

  getPageNumbers(): number[] {
    const pages: number[] = [];
    const maxVisible = 5;
    let start = Math.max(1, this.currentPage - Math.floor(maxVisible / 2));
    let end = Math.min(this.totalPages, start + maxVisible - 1);
    if (end - start < maxVisible - 1) {
      start = Math.max(1, end - maxVisible + 1);
    }
    for (let i = start; i <= end; i++) {
      pages.push(i);
    }
    return pages;
  }

  close(): void {
    this.templateRouter.closeAndReturnToChat('tasks-list');
  }

  addTask(): void {
    this.templateRouter.navigate('lecture-planner', {
      onSuccess: () => this.loadTasks()
    });
  }

  getInitials(name: string): string {
    const parts = (name || '').split(' ');
    if (parts.length >= 2) {
      return (parts[0][0] + parts[parts.length - 1][0]).toUpperCase();
    }
    return (name || 'NA').substring(0, 2).toUpperCase();
  }

  refresh(): void {
    this.loading = true;
    this.loadTasks();
  }

  get showTeacherActions(): boolean {
    return (
      this.authService.isTeacher() && !this.authService.isInstituteAdmin() && !this.authService.isHod()
    );
  }
}
