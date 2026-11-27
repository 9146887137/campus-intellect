import { Component, OnInit, OnDestroy, ElementRef, ViewChild, AfterViewInit, HostListener } from '@angular/core';
import { DepartmentService, Department } from '../../../services/department.service';
import { ClassService, ClassInfo } from '../../../services/class.service';
import { StudentService } from '../../../services/student.service';
import { AuthService } from '../../../services/auth.service';
import { ToastService } from '../../../services/toast.service';
import { TemplateRouterService } from '../../../services/template-router.service';

export interface DepartmentDetails extends Department {
  hod?: {
    id: number;
    firstName: string;
    lastName: string;
    email: string;
  };
  teachers?: any[];
  classes?: ClassInfo[];
  teacherCount?: number;
  classCount?: number;
  studentCount?: number;
  studentsByClass?: Record<number, any[]>;
}

@Component({
  selector: 'app-departments-list',
  templateUrl: './departments-list.component.html',
  styleUrls: ['./departments-list.component.scss']
})
export class DepartmentsListComponent implements OnInit, OnDestroy, AfterViewInit {
  departments: DepartmentDetails[] = [];
  filteredDepartments: DepartmentDetails[] = [];
  searchTerm: string = '';
  loading: boolean = false;
  isDeleting: boolean = false;
  institutionId: number | null = null;
  selectedDepartment: DepartmentDetails | null = null;
  showDetails: boolean = false;
  showActionMenu: number | null = null;
  menuPosition: { top: number; left: number } | null = null;

  // Hierarchy expand/collapse state (directory-style)
  isStudent = false;
  hierarchyExpanded = {
    hod: true,
    teachers: {} as Record<number, boolean>,
    classes: {} as Record<number, boolean>
  };

  // Workflow pan/zoom state
  workflowPanX = 0;
  workflowPanY = 0;
  workflowZoom = 1;
  workflowIsPanning = false;
  private workflowStartX = 0;
  private workflowStartY = 0;
  private workflowStartPanX = 0;
  private workflowStartPanY = 0;
  private workflowDidPan = false;

  constructor(
    private departmentService: DepartmentService,
    private classService: ClassService,
    private studentService: StudentService,
    private authService: AuthService,
    private toastService: ToastService,
    private templateRouter: TemplateRouterService
  ) {}

  ngOnInit(): void {
    this.isStudent = this.authService.isStudent();
    this.institutionId = this.authService.getCurrentInstitutionId();
    if (this.institutionId) {
      this.loadDepartments();
    } else {
      this.toastService.showError('No institution ID available. Please login again.');
    }
  }

  @ViewChild('workflowEditor') workflowEditorRef?: ElementRef<HTMLElement>;
  private workflowClickCaptureHandler?: (e: Event) => void;
  private workflowWheelHandler?: (e: WheelEvent) => void;
  private workflowEditorEl: HTMLElement | null = null;

  ngAfterViewInit(): void {
    this.setupWorkflowClickCapture();
  }

  ngOnDestroy(): void {
    this.removeWorkflowListeners();
  }

  private setupWorkflowClickCapture(): void {
    this.removeWorkflowListeners();
    const el = this.workflowEditorRef?.nativeElement;
    if (!el) return;
    this.workflowEditorEl = el;
    this.workflowClickCaptureHandler = (e: Event) => {
      if (this.workflowDidPan) {
        e.preventDefault();
        e.stopPropagation();
        e.stopImmediatePropagation();
      }
    };
    el.addEventListener('click', this.workflowClickCaptureHandler, true);
    this.workflowWheelHandler = (e: WheelEvent) => this.onWorkflowWheel(e);
    el.addEventListener('wheel', this.workflowWheelHandler, { passive: false });
  }

  private removeWorkflowListeners(): void {
    const el = this.workflowEditorEl;
    if (el && this.workflowClickCaptureHandler) {
      el.removeEventListener('click', this.workflowClickCaptureHandler, true);
    }
    if (el && this.workflowWheelHandler) {
      el.removeEventListener('wheel', this.workflowWheelHandler);
    }
    this.workflowEditorEl = null;
    this.workflowClickCaptureHandler = undefined;
    this.workflowWheelHandler = undefined;
  }

  loadDepartments(): void {
    if (!this.institutionId) return;

    this.loading = true;
    this.departmentService.getAllByInstitutionId(this.institutionId).subscribe({
      next: (departments) => {
        this.departments = departments;
        this.loadDepartmentDetails();
      },
      error: (error) => {
        console.error('Error loading departments:', error);
        this.toastService.showError('Failed to load departments');
        this.loading = false;
      }
    });
  }

  loadDepartmentDetails(): void {
    let loadedCount = 0;
    const totalDepartments = this.departments.length;

    if (totalDepartments === 0) {
      this.loading = false;
      this.filteredDepartments = [];
      return;
    }

    this.departments.forEach((dept, index) => {
      // Load teachers
      this.departmentService.getDepartmentTeachers(dept.id).subscribe({
        next: (teachers) => {
          dept.teachers = teachers;
          dept.teacherCount = teachers.length;
          
          // Find HOD
          const hod = teachers.find((t: any) => t.type === 'HOD');
          if (hod) {
            dept.hod = {
              id: hod.id,
              firstName: hod.firstName,
              lastName: hod.lastName,
              email: hod.email
            };
          }

          // Load classes
          this.classService.getAllByDepartmentId(dept.id).subscribe({
            next: (classes) => {
              dept.classes = classes;
              dept.classCount = classes.length;
              
              // Load student count for this department
              this.loadStudentCount(dept);
              
              loadedCount++;
              if (loadedCount === totalDepartments) {
                this.filteredDepartments = [...this.departments];
                this.loading = false;
              }
            },
            error: (error) => {
              console.error(`Error loading classes for department ${dept.id}:`, error);
              dept.classes = [];
              dept.classCount = 0;
              dept.studentCount = 0;
              
              loadedCount++;
              if (loadedCount === totalDepartments) {
                this.filteredDepartments = [...this.departments];
                this.loading = false;
              }
            }
          });
        },
        error: (error) => {
          console.error(`Error loading teachers for department ${dept.id}:`, error);
          dept.teachers = [];
          dept.teacherCount = 0;
          
          // Still try to load classes
          this.classService.getAllByDepartmentId(dept.id).subscribe({
            next: (classes) => {
              dept.classes = classes;
              dept.classCount = classes.length;
              this.loadStudentCount(dept);
            },
            error: () => {
              dept.classes = [];
              dept.classCount = 0;
              dept.studentCount = 0;
            }
          });
          
          loadedCount++;
          if (loadedCount === totalDepartments) {
            this.filteredDepartments = [...this.departments];
            this.loading = false;
          }
        }
      });
    });
  }

  onSearch(): void {
    if (!this.searchTerm.trim()) {
      this.filteredDepartments = [...this.departments];
      return;
    }

    const term = this.searchTerm.toLowerCase().trim();
    this.filteredDepartments = this.departments.filter(dept =>
      dept.name.toLowerCase().includes(term) ||
      dept.departmentCode.toLowerCase().includes(term) ||
      (dept.description && dept.description.toLowerCase().includes(term)) ||
      (dept.hod && `${dept.hod.firstName} ${dept.hod.lastName}`.toLowerCase().includes(term))
    );
  }

  toggleActionMenu(departmentId: number, event?: Event): void {
    if (event) {
      event.stopPropagation();
      event.preventDefault();
    }
    if (this.showActionMenu === departmentId) {
      this.showActionMenu = null;
      this.menuPosition = null;
      return;
    }
    if (event?.target) {
      const rect = (event.target as HTMLElement).getBoundingClientRect();
      const menuWidth = 140;
      let left = rect.right - menuWidth;
      if (left < 8) left = 8;
      this.menuPosition = {
        top: rect.bottom + 6,
        left
      };
    } else {
      this.menuPosition = { top: 0, left: 0 };
    }
    this.showActionMenu = departmentId;
  }

  closeActionMenu(): void {
    this.showActionMenu = null;
    this.menuPosition = null;
  }

  getSelectedDepartment(): DepartmentDetails | undefined {
    if (this.showActionMenu == null) return undefined;
    return this.filteredDepartments.find(d => d.id === this.showActionMenu);
  }

  onContainerClick(event: MouseEvent): void {
    const target = event.target as HTMLElement;
    if (target.closest('.btn-menu') || target.closest('.action-menu-overlay')) {
      return;
    }
    this.closeActionMenu();
  }

  @HostListener('document:click', ['$event'])
  onDocumentClick(event: MouseEvent): void {
    const target = event.target as HTMLElement;
    if (target.closest('.btn-menu') || target.closest('.action-menu-overlay')) {
      return;
    }
    this.closeActionMenu();
  }

  getClassesForTeacher(department: DepartmentDetails, teacher: any): ClassInfo[] {
    if (!department.classes || !teacher?.id) return [];
    return department.classes.filter(c => c.classTeacherId === teacher.id);
  }

  getUnassignedClasses(department: DepartmentDetails | null): ClassInfo[] {
    if (!department?.classes) return [];
    // Classes without a class teacher, or whose teacher is not in department teachers
    const teacherIds = new Set((department.teachers || []).map((t: any) => t.id));
    return department.classes.filter(c => !c.classTeacherId || !teacherIds.has(c.classTeacherId));
  }

  viewDepartmentDetails(department: DepartmentDetails): void {
    this.selectedDepartment = department;
    this.showDetails = true;
    this.resetHierarchyExpandState(department);
    this.loadStudentsForHierarchy(department);
    this.resetWorkflowView();
    setTimeout(() => this.setupWorkflowClickCapture(), 0);
  }

  resetWorkflowView(): void {
    this.workflowPanX = 0;
    this.workflowPanY = 0;
    this.workflowZoom = 1;
  }

  onWorkflowMouseDown(event: MouseEvent): void {
    this.workflowIsPanning = true;
    this.workflowDidPan = false;
    this.workflowStartX = event.clientX;
    this.workflowStartY = event.clientY;
    this.workflowStartPanX = this.workflowPanX;
    this.workflowStartPanY = this.workflowPanY;
  }

  onWorkflowMouseMove(event: MouseEvent): void {
    if (this.workflowIsPanning) {
      const dx = event.clientX - this.workflowStartX;
      const dy = event.clientY - this.workflowStartY;
      if (Math.abs(dx) > 3 || Math.abs(dy) > 3) {
        this.workflowDidPan = true;
      }
      this.workflowPanX = this.workflowStartPanX + dx;
      this.workflowPanY = this.workflowStartPanY + dy;
    }
  }

  onWorkflowMouseUp(_event: MouseEvent): void {
    this.workflowIsPanning = false;
  }

  onWorkflowWheel(event: WheelEvent): void {
    event.preventDefault();
    const delta = event.deltaY > 0 ? -0.1 : 0.1;
    this.workflowZoom = Math.max(0.5, Math.min(2, this.workflowZoom + delta));
  }

  workflowZoomIn(): void {
    this.workflowZoom = Math.min(2, this.workflowZoom + 0.2);
  }

  workflowZoomOut(): void {
    this.workflowZoom = Math.max(0.5, this.workflowZoom - 0.2);
  }

  resetHierarchyExpandState(department: DepartmentDetails): void {
    const teachers: Record<number, boolean> = {};
    const classes: Record<number, boolean> = {};
    (department.teachers || []).forEach((t: any) => { teachers[t.id] = true; });
    (department.classes || []).forEach(c => { classes[c.id] = true; });
    this.hierarchyExpanded = { hod: true, teachers, classes };
  }

  toggleHod(): void {
    this.hierarchyExpanded.hod = !this.hierarchyExpanded.hod;
  }

  toggleTeacher(teacherId: number): void {
    this.hierarchyExpanded.teachers[teacherId] = !this.hierarchyExpanded.teachers[teacherId];
  }

  toggleClass(classId: number): void {
    this.hierarchyExpanded.classes[classId] = !this.hierarchyExpanded.classes[classId];
  }

  isTeacherExpanded(teacherId: number): boolean {
    return this.hierarchyExpanded.teachers[teacherId] !== false;
  }

  isClassExpanded(classId: number): boolean {
    return this.hierarchyExpanded.classes[classId] !== false;
  }

  loadStudentsForHierarchy(department: DepartmentDetails): void {
    if (!this.institutionId || !department.id) {
      department.studentsByClass = {};
      return;
    }
    this.studentService.getAllByDepartmentId(this.institutionId, department.id).subscribe({
      next: (students) => {
        const byClass: Record<number, any[]> = {};
        students.forEach(s => {
          if (s.classId) {
            if (!byClass[s.classId]) byClass[s.classId] = [];
            byClass[s.classId].push(s);
          }
        });
        department.studentsByClass = byClass;
      },
      error: () => {
        department.studentsByClass = {};
      }
    });
  }

  getStudentsForClass(department: DepartmentDetails, classId: number): any[] {
    return (department?.studentsByClass && department.studentsByClass[classId]) || [];
  }

  closeDetails(): void {
    this.showDetails = false;
    this.selectedDepartment = null;
    this.removeWorkflowListeners();
  }

  openDepartmentAcademics(department: DepartmentDetails): void {
    this.closeActionMenu();
    const institutionId = this.authService.getCurrentInstitutionId();
    this.templateRouter.navigate('department-academics', {
      departmentId: department.id,
      institutionId,
      departmentName: department.name
    });
  }

  editDepartment(department: DepartmentDetails): void {
    this.closeActionMenu();
    this.templateRouter.navigate('create-department', {
      department: department,
      onSuccess: () => {
        this.loadDepartments();
      }
    });
  }

  deleteDepartment(department: DepartmentDetails): void {
    this.closeActionMenu();
    if (confirm(`Are you sure you want to delete "${department.name}"? This action cannot be undone.`)) {
      if (!department.uniqueId) {
        this.toastService.showError('Department unique ID is missing. Cannot delete department.');
        return;
      }
      
      this.isDeleting = true;
      this.departmentService.deleteDepartmentByUniqueId(department.uniqueId).subscribe({
        next: () => {
          this.isDeleting = false;
          this.toastService.showSuccess('Department deleted successfully!');
          this.loadDepartments();
        },
        error: (error) => {
          this.isDeleting = false;
          const errorMessage = error.error?.msg || error.message || 'Failed to delete department. Please try again.';
          this.toastService.showError(errorMessage);
        }
      });
    }
  }

  createDepartment(): void {
    this.templateRouter.navigate('create-department', {
      onSuccess: () => {
        this.loadDepartments();
      }
    });
  }

  getInitials(name: string): string {
    if (!name) return '??';
    const parts = name.trim().split(/\s+/);
    if (parts.length >= 2) {
      return (parts[0][0] + parts[parts.length - 1][0]).toUpperCase();
    }
    return name.substring(0, 2).toUpperCase();
  }

  getDepartmentHeaderColor(index: number): string {
    const colors = [
      '#9564eb', // Purple
      '#3b82f6', // Blue
      '#10b981', // Green
      '#f59e0b', // Orange
      '#ef4444', // Red
      '#ec4899', // Pink
      '#14b8a6', // Teal
      '#8b5cf6', // Violet
      '#06b6d4', // Cyan
      '#f97316'  // Orange-red
    ];
    return colors[index % colors.length];
  }

  formatDate(date: string | Date): string {
    if (!date) return 'N/A';
    const d = new Date(date);
    return d.toLocaleDateString('en-US', { 
      year: 'numeric', 
      month: 'long', 
      day: 'numeric' 
    });
  }

  formatClassType(classType: string | undefined | null): string {
    if (!classType) return 'N/A';
    return classType.replace(/_/g, ' ').replace(/\b\w/g, (l) => l.toUpperCase());
  }

  getHodName(department: DepartmentDetails): string {
    if (department.hod) {
      return `${department.hod.firstName} ${department.hod.lastName}`;
    }
    return 'Not assigned';
  }

  getClassTeacherName(cls: ClassInfo, department: DepartmentDetails): string {
    if (cls.classTeacherName) return cls.classTeacherName;
    if (!cls.classTeacherId || !department.teachers) return 'Not assigned';
    const teacher = department.teachers.find((t: any) => t.id === cls.classTeacherId);
    return teacher ? `${teacher.firstName} ${teacher.lastName}` : 'Not assigned';
  }

  getTeacherClassesDisplay(department: DepartmentDetails, teacher: any): string {
    const classes = this.getClassesForTeacher(department, teacher);
    return classes.map(c => c.className + (c.section ? ' - ' + c.section : '')).join(', ');
  }

  loadStudentCount(department: DepartmentDetails): void {
    if (!this.institutionId || !department.id) {
      department.studentCount = 0;
      return;
    }

    // Get all students in the institution and filter by department
    this.studentService.getAll(this.institutionId).subscribe({
      next: (students) => {
        // Filter students by department ID
        const deptStudents = students.filter(s => s.departmentId === department.id);
        department.studentCount = deptStudents.length;
      },
      error: (error) => {
        console.error(`Error loading students for department ${department.id}:`, error);
        department.studentCount = 0;
      }
    });
  }

  close(): void {
    this.templateRouter.closeAndReturnToChat('departments-list');
  }

  goToDashboard(): void {
    this.templateRouter.close('departments-list');
  }
}
