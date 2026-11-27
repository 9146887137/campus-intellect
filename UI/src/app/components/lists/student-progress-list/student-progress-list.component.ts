import { Component, OnInit, OnChanges, SimpleChanges, Input, ChangeDetectorRef, HostListener } from '@angular/core';
import { firstAiScalar } from '../../../utils/ai-binding-prefill';
import { DepartmentDashboardService, StudentProgress } from '../../../services/department-dashboard.service';
import { AuthService } from '../../../services/auth.service';
import { StudentService } from '../../../services/student.service';
import { ToastService } from '../../../services/toast.service';
import { StudentEnrollmentService } from '../../../services/student-enrollment.service';
import { TemplateRouterService } from '../../../services/template-router.service';

@Component({
  selector: 'app-student-progress-list',
  templateUrl: './student-progress-list.component.html',
  styleUrls: ['./student-progress-list.component.scss']
})
export class StudentProgressListComponent implements OnInit, OnChanges {
  @Input() bindingData: any;
  students: StudentProgress[] = [];
  filteredStudents: StudentProgress[] = [];
  isLoading = false;
  institutionId: number | null = null;
  isStudentView = false;
  filterStage: string = 'ALL';
  sortBy: string = 'days';

  stages = [
    { value: 'ALL', label: 'All Stages' },
    { value: 'PERSONAL_DETAILS', label: 'Personal Details' },
    { value: 'ACADEMIC_DETAILS', label: 'Academic Details' },
    { value: 'DOCUMENT_DETAILS', label: 'Document Details' },
    { value: 'FEES_DETAILS', label: 'Fees Details' }
  ];

  constructor(
    private dashboardService: DepartmentDashboardService,
    private enrollmentService: StudentEnrollmentService,
    private studentService: StudentService,
    private authService: AuthService,
    private toastService: ToastService,
    private templateRouter: TemplateRouterService,
    private cdr: ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    this.applyAiBindingPrefill();
    this.isStudentView = this.authService.isStudent() || this.bindingData?.isStudentView;
    this.loadInstitutionId();
    if (this.isStudentView) {
      this.loadMyProgress();
    } else if (this.institutionId) {
      this.loadStudents();
    } else {
      setTimeout(() => {
        this.loadInstitutionId();
        if (this.institutionId) {
          this.loadStudents();
        } else {
          console.error('Institution ID not available after retry');
          this.toastService.showError('Institution ID not found. Please login again.');
          this.isLoading = false;
        }
      }, 500);
    }
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['bindingData']) {
      this.applyAiBindingPrefill();
      this.applyFilters();
    }
  }

  private applyAiBindingPrefill(): void {
    const b = this.bindingData;
    if (!b || typeof b !== 'object') return;
    const stage = firstAiScalar(b, 'filterStage', 'stage');
    if (stage !== null) {
      const raw = String(stage).toUpperCase().replace(/-/g, '_').replace(/\s+/g, '_');
      if (this.stages.some((x) => x.value === raw)) {
        this.filterStage = raw;
      }
    }
    const sort = firstAiScalar(b, 'sortBy');
    if (sort !== null && ['days', 'name', 'stage'].includes(String(sort))) {
      this.sortBy = String(sort);
    }
  }

  loadMyProgress(): void {
    this.isLoading = true;
    this.studentService.getCurrentProfile().subscribe({
      next: (profile) => {
        this.institutionId = profile.institutionId ?? this.authService.getCurrentInstitutionId();
        if (this.institutionId) {
          this.dashboardService.getAdmissionDashboard(this.institutionId).subscribe({
            next: (data) => {
              const all = data?.inProgressStudents || [];
              this.students = all.filter((s: StudentProgress) => s.studentId === profile.id);
              this.applyFilters();
              this.isLoading = false;
              this.cdr.detectChanges();
            },
            error: () => {
              this.students = [];
              this.isLoading = false;
              this.cdr.detectChanges();
            }
          });
        } else {
          this.students = [];
          this.isLoading = false;
          this.cdr.detectChanges();
        }
      },
      error: () => {
        this.students = [];
        this.isLoading = false;
        this.cdr.detectChanges();
      }
    });
  }

  loadInstitutionId(): void {
    this.institutionId = this.authService.getCurrentInstitutionId();
    if (!this.institutionId) {
      const info = this.authService.getInstitutionInfo();
      this.institutionId = info?.institutionId || null;
    }
  }

  loadStudents(): void {
    if (!this.institutionId) {
      console.error('No institution ID available');
      this.toastService.showError('Institution ID not found. Please login again.');
      return;
    }

    this.isLoading = true;
    console.log('Loading students for institution:', this.institutionId);
    
    this.dashboardService.getAdmissionDashboard(this.institutionId).subscribe({
      next: (data) => {
        console.log('Admission dashboard data received:', data);
        this.students = data?.inProgressStudents || [];
        console.log('Students loaded:', this.students.length);
        this.applyFilters();
        this.isLoading = false;
        this.cdr.detectChanges();
      },
      error: (error) => {
        this.isLoading = false;
        console.error('Error loading students:', error);
        let errorMessage = 'Failed to load student progress data.';
        if (error?.error?.msg) {
          errorMessage = error.error.msg;
        } else if (error?.message) {
          errorMessage = error.message;
        }
        this.toastService.showError(errorMessage);
        this.cdr.detectChanges();
      }
    });
  }

  applyFilters(): void {
    let filtered = [...this.students];

    // Filter by stage
    if (this.filterStage !== 'ALL') {
      filtered = filtered.filter(s => s.currentStage === this.filterStage);
    }

    // Sort
    filtered.sort((a, b) => {
      if (this.sortBy === 'days') {
        return (b.daysSinceRegistration || 0) - (a.daysSinceRegistration || 0);
      } else if (this.sortBy === 'progress') {
        return (b.progressPercentage || 0) - (a.progressPercentage || 0);
      }
      return 0;
    });

    this.filteredStudents = filtered;
    this.cdr.detectChanges();
  }

  onFilterChange(): void {
    this.applyFilters();
  }

  onSortChange(): void {
    this.applyFilters();
  }

  getFilteredStudents(): StudentProgress[] {
    return this.filteredStudents;
  }

  resumeEnrollment(studentId: number): void {
    if (!studentId) {
      this.toastService.showError('Invalid student ID');
      return;
    }
    
    // Navigate to enroll student modal with student ID
    this.templateRouter.navigate('enroll-student', { 
      studentId: studentId,
      mode: 'resume'
    });
    this.toastService.showSuccess(`Opening enrollment for student ${studentId}`);
  }

  getProgressColor(percentage: number): string {
    if (percentage >= 75) return '#22C55E';
    if (percentage >= 50) return '#F59E0B';
    if (percentage >= 25) return '#F97316';
    return '#EF4444';
  }

  getStageBadgeClass(stage: string): string {
    const map: { [key: string]: string } = {
      'PERSONAL_DETAILS': 'stage-personal',
      'ACADEMIC_DETAILS': 'stage-academic',
      'DOCUMENT_DETAILS': 'stage-document',
      'FEES_DETAILS': 'stage-fees',
      'COMPLETED': 'stage-completed'
    };
    return map[stage] || 'stage-other';
  }

  getStageLabel(stage: string): string {
    const labels: { [key: string]: string } = {
      'PERSONAL_DETAILS': 'Personal Details',
      'ACADEMIC_DETAILS': 'Academic Details',
      'DOCUMENT_DETAILS': 'Document Details',
      'FEES_DETAILS': 'Fees Details',
      'COMPLETED': 'Completed'
    };
    return labels[stage] || stage || 'Unknown';
  }

  trackByStudentId(index: number, student: StudentProgress): any {
    return student.studentId || index;
  }

  showActionMenu: number | null = null;
  menuPosition: { top: number; left: number } | null = null;

  toggleActionMenu(rowIndex: number, event?: Event): void {
    if (event) {
      event.stopPropagation();
      event.preventDefault();
    }
    if (this.showActionMenu === rowIndex) {
      this.showActionMenu = null;
      this.menuPosition = null;
      return;
    }
    if (event?.target) {
      const rect = (event.target as HTMLElement).getBoundingClientRect();
      const menuWidth = 150;
      let left = rect.right - menuWidth;
      if (left < 8) left = 8;
      this.menuPosition = {
        top: rect.bottom + 6,
        left
      };
    } else {
      this.menuPosition = { top: 0, left: 0 };
    }
    this.showActionMenu = rowIndex;
  }

  closeActionMenu(): void {
    this.showActionMenu = null;
    this.menuPosition = null;
  }

  cancelEnrollment(student: StudentProgress): void {
    this.closeActionMenu();
    if (!confirm(`Cancel enrollment for ${student.studentName || 'this student'}? This will remove them from in-progress list.`)) {
      return;
    }
    this.toastService.showError('Cancel enrollment feature is coming soon. Please contact support.');
  }

  @HostListener('document:click', ['$event'])
  onDocumentClick(event: MouseEvent): void {
    const target = event.target as HTMLElement;
    if (target.closest('.btn-menu') || target.closest('.action-menu-overlay')) {
      return;
    }
    this.closeActionMenu();
  }
}
