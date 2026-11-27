import { Component, OnInit, ChangeDetectorRef } from '@angular/core';
import { AcademicYearService } from '../../../services/academic-year.service';
import { AuthService } from '../../../services/auth.service';
import { ToastService } from '../../../services/toast.service';
import { TemplateRouterService } from '../../../services/template-router.service';
import { AcademicYear } from '../../../models/academic-year.model';

@Component({
  selector: 'app-academic-year-list',
  templateUrl: './academic-year-list.component.html',
  styleUrls: ['./academic-year-list.component.scss']
})
export class AcademicYearListComponent implements OnInit {
  academicYears: AcademicYear[] = [];
  institutionId: number | null = null;
  isLoading = false;
  showForm = false;
  selectedYear: AcademicYear | null = null;

  constructor(
    private academicYearService: AcademicYearService,
    private authService: AuthService,
    private toastService: ToastService,
    private templateRouter: TemplateRouterService,
    private cdr: ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    this.institutionId = this.authService.getInstitutionId();
    this.loadAcademicYears();
  }

  loadAcademicYears(): void {
    if (!this.institutionId) {
      this.toastService.showError('Institution ID not found');
      return;
    }
    
    this.isLoading = true;
    this.academicYearService.findAllByInstitution(this.institutionId).subscribe({
      next: (response) => {
        this.academicYears = response.response || [];
        this.isLoading = false;
        this.cdr.detectChanges();
      },
      error: (error) => {
        console.error('Error loading academic years:', error);
        this.toastService.showError('Failed to load academic years');
        this.isLoading = false;
        this.cdr.detectChanges();
      }
    });
  }

  openCreateForm(): void {
    this.selectedYear = null;
    this.showForm = true;
  }

  editYear(year: AcademicYear): void {
    this.selectedYear = {...year};
    this.showForm = true;
  }

  setAsCurrent(year: AcademicYear): void {
    if (!year.id) return;
    
    if (confirm(`Set ${year.yearLabel} as the current academic year?`)) {
      this.academicYearService.setAsCurrent(year.id).subscribe({
        next: (response) => {
          this.toastService.showSuccess('Academic year set as current');
          this.loadAcademicYears();
        },
        error: (error) => {
          console.error('Error setting current year:', error);
          this.toastService.showError('Failed to set academic year as current');
        }
      });
    }
  }

  deleteYear(year: AcademicYear): void {
    if (!year.id) return;
    
    if (confirm(`Are you sure you want to delete ${year.yearLabel}? This action cannot be undone.`)) {
      this.academicYearService.delete(year.id).subscribe({
        next: () => {
          this.toastService.showSuccess('Academic year deleted successfully');
          this.loadAcademicYears();
        },
        error: (error) => {
          console.error('Error deleting year:', error);
          this.toastService.showError('Failed to delete academic year. It may have associated records.');
        }
      });
    }
  }

  onFormClose(reload: boolean = false): void {
    this.showForm = false;
    this.selectedYear = null;
    if (reload) {
      this.loadAcademicYears();
    }
  }

  close(): void {
    this.templateRouter.close('academic-years');
  }

  getYearStatus(year: AcademicYear): string {
    if (year.isCurrent) return 'Current Year';
    if (year.promotionCompleted) return 'Completed';
    if (year.isActive) return 'Active';
    return 'Inactive';
  }

  getStatusClass(year: AcademicYear): string {
    if (year.isCurrent) return 'status-current';
    if (year.promotionCompleted) return 'status-completed';
    if (year.isActive) return 'status-active';
    return 'status-inactive';
  }

  formatDate(date: Date | string | undefined): string {
    if (!date) return '-';
    return new Date(date).toLocaleDateString('en-US', { 
      year: 'numeric', 
      month: 'short', 
      day: 'numeric' 
    });
  }

  trackByYearId(index: number, year: AcademicYear): number {
    return year.id || index;
  }
}
