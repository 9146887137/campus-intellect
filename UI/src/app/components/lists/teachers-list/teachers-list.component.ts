import { Component, OnInit, OnDestroy, Input, HostListener } from '@angular/core';
import { DashboardService } from '../../../services/dashboard.service';
import { TemplateRouterService } from '../../../services/template-router.service';
import { TeacherGroupService, Teacher } from '../../../services/teacher-group.service';
import { AuthService } from '../../../services/auth.service';
import { ToastService } from '../../../services/toast.service';
import { DepartmentService } from '../../../services/department.service';

@Component({
  selector: 'app-teachers-list',
  templateUrl: './teachers-list.component.html',
  styleUrls: ['./teachers-list.component.scss']
})
export class TeachersListComponent implements OnInit {
  teachers: any[] = [];
  filteredTeachers: any[] = [];
  loading: boolean = true;
  
  // Filters
  searchTerm: string = '';
  statusFilter: string = '';
  departmentFilter: string = '';
  availableDepartments: string[] = [];
  
  // Selection
  selectedTeachers: Set<number> = new Set();
  selectAll: boolean = false;
  
  // Actions
  showActionMenu: number | null = null;
  menuPosition: { top: number; left: number } | null = null;

  /** When true, hides the close button (e.g. when opened from side navigation) */
  @Input() hideCloseButton = false;
  
  institutionId: number | null = null;
  departmentId: number | null = null;

  constructor(
    private dashboardService: DashboardService,
    private templateRouter: TemplateRouterService,
    private teacherGroupService: TeacherGroupService,
    private authService: AuthService,
    private toastService: ToastService,
    private departmentService: DepartmentService
  ) {}

  ngOnInit(): void {
    this.institutionId = this.authService.getCurrentInstitutionId();
    this.departmentId = this.authService.getCurrentDepartmentId();
    this.loadDepartments();
    this.loadTeachers();
  }

  getInitials(name: string): string {
    if (!name) return '';
    const parts = name.trim().split(' ').filter(Boolean);
    if (parts.length >= 2) {
      return (parts[0].charAt(0) + parts[parts.length - 1].charAt(0)).toUpperCase();
    }
    return parts[0].charAt(0).toUpperCase();
  }

  loadDepartments(): void {
    if (!this.institutionId) {
      return;
    }
    
    this.departmentService.getAllByInstitutionId(this.institutionId).subscribe({
      next: (departments) => {
        this.availableDepartments = departments.map(d => d.name || d.departmentCode).filter(Boolean);
      },
      error: (error) => {
        console.error('Error loading departments:', error);
      }
    });
  }

  loadTeachers(): void {
    if (!this.institutionId) {
      this.toastService.showError('No institution ID available. Please login again.');
      this.loading = false;
      return;
    }

    this.loading = true;
    
    // Load teachers filtered by institution and optionally by department
    this.teacherGroupService.getAllTeachers(this.institutionId, this.departmentId || undefined).subscribe({
      next: (teachers: Teacher[]) => {
        // Convert Teacher API model to display format
        this.teachers = teachers.map(t => ({
          id: t.id,
          teacherId: t.teacherId || `TCH-${t.id}`,
          name: `${t.firstName || ''} ${t.middleName || ''} ${t.lastName || ''}`.trim(),
          email: t.email || '',
          department: t.departmentName || t.department || 'N/A',
          subject: t.specialization || 'N/A',
          status: t.status || 'ACTIVE',
          phoneNumber: t.phoneNumber || '',
          qualification: t.qualification || 'N/A'
        }));
        this.applyFilters();
        this.loading = false;
      },
      error: (error) => {
        console.error('Error loading teachers:', error);
        this.toastService.showError('Failed to load teachers. Please try again.');
        this.teachers = [];
        this.applyFilters();
        this.loading = false;
      }
    });
  }

  applyFilters(): void {
    this.filteredTeachers = this.teachers.filter(teacher => {
      const matchesSearch = !this.searchTerm || 
        teacher.name.toLowerCase().includes(this.searchTerm.toLowerCase()) ||
        teacher.teacherId.toLowerCase().includes(this.searchTerm.toLowerCase()) ||
        teacher.email.toLowerCase().includes(this.searchTerm.toLowerCase());
      
      const matchesStatus = !this.statusFilter || teacher.status === this.statusFilter;
      const matchesDepartment = !this.departmentFilter || teacher.department === this.departmentFilter;
      
      return matchesSearch && matchesStatus && matchesDepartment;
    });
  }

  toggleSelectAll(): void {
    if (this.selectAll) {
      this.filteredTeachers.forEach(teacher => this.selectedTeachers.add(teacher.id));
    } else {
      this.filteredTeachers.forEach(teacher => this.selectedTeachers.delete(teacher.id));
    }
  }

  toggleSelect(teacherId: number): void {
    if (this.selectedTeachers.has(teacherId)) {
      this.selectedTeachers.delete(teacherId);
    } else {
      this.selectedTeachers.add(teacherId);
    }
    this.selectAll = this.filteredTeachers.every(t => this.selectedTeachers.has(t.id));
  }

  toggleActionMenu(teacherId: number, event?: Event): void {
    if (event) {
      event.stopPropagation();
      event.preventDefault();
    }
    if (this.showActionMenu === teacherId) {
      this.showActionMenu = null;
      this.menuPosition = null;
      return;
    }
    if (event?.target) {
      const rect = (event.target as HTMLElement).getBoundingClientRect();
      const menuWidth = 130;
      let left = rect.right - menuWidth;
      if (left < 8) left = 8;
      this.menuPosition = {
        top: rect.bottom + 6,
        left
      };
    } else {
      this.menuPosition = { top: 0, left: 0 };
    }
    this.showActionMenu = teacherId;
  }

  close(): void {
    this.templateRouter.closeAndReturnToChat('teachers-list');
  }

  closeActionMenu(): void {
    this.showActionMenu = null;
    this.menuPosition = null;
  }

  onContainerClick(event: MouseEvent): void {
    const target = event.target as HTMLElement;
    if (target.closest('.btn-menu') || target.closest('.action-menu-overlay')) {
      return;
    }
    this.closeActionMenu();
  }

  getSelectedTeacher(): any {
    if (this.showActionMenu == null) return undefined;
    return this.filteredTeachers.find(t => t.id === this.showActionMenu);
  }

  @HostListener('document:click', ['$event'])
  onDocumentClick(event: MouseEvent): void {
    const target = event.target as HTMLElement;
    if (target.closest('.btn-menu') || target.closest('.action-menu-overlay')) {
      return;
    }
    this.closeActionMenu();
  }

  editTeacher(teacher: any): void {
    this.showActionMenu = null;
    console.log('Edit teacher:', teacher);
    alert(`Edit teacher: ${teacher.name}`);
  }

  deleteTeacher(teacher: any): void {
    this.showActionMenu = null;
    if (confirm(`Are you sure you want to delete ${teacher.name}?`)) {
      const index = this.teachers.findIndex(t => t.id === teacher.id);
      if (index > -1) {
        this.teachers.splice(index, 1);
        this.applyFilters();
        alert('Teacher deleted successfully!');
      }
    }
  }

  onSearch(): void {
    this.applyFilters();
  }

  onStatusFilterChange(status: string): void {
    this.statusFilter = status;
    this.applyFilters();
  }

  onDepartmentFilterChange(department: string): void {
    this.departmentFilter = department;
    this.applyFilters();
  }

  addTeacher(): void {
    this.templateRouter.navigate('add-teacher', {
      onSuccess: (teacher: any) => {
        // Refresh the teacher list after successful addition
        this.loadTeachers();
      }
    });
  }

  refresh(): void {
    this.loadTeachers();
  }
}
