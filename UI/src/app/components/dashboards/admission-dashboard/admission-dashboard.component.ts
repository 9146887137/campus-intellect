import { Component, OnInit, OnDestroy, ChangeDetectorRef, HostListener } from '@angular/core';
import { Subscription } from 'rxjs';
import { DepartmentDashboardService, AdmissionDashboard, StudentProgress, RecentActivity } from '../../../services/department-dashboard.service';
import { AuthService } from '../../../services/auth.service';
import { ToastService } from '../../../services/toast.service';
import { TemplateRouterService } from '../../../services/template-router.service';
import { ChartConfiguration, ChartData, ChartType } from 'chart.js';

@Component({
  selector: 'app-admission-dashboard',
  templateUrl: './admission-dashboard.component.html',
  styleUrls: ['./admission-dashboard.component.scss']
})
export class AdmissionDashboardComponent implements OnInit, OnDestroy {
  dashboard: AdmissionDashboard | null = null;
  recentActivities: RecentActivity[] = [];
  isLoading = true; // Start with loading true
  institutionId: number | null = null;
  private routeSubscription?: Subscription;
  
  // Initialize with empty dashboard structure
  private getEmptyDashboard(): AdmissionDashboard {
    return {
      totalRegistrations: 0,
      pendingAdmissions: 0,
      inProgressAdmissions: 0,
      completedAdmissions: 0,
      rejectedAdmissions: 0,
      statusChart: {
        pending: 0,
        inProgress: 0,
        completed: 0,
        rejected: 0,
        pendingPercentage: 0,
        inProgressPercentage: 0,
        completedPercentage: 0,
        rejectedPercentage: 0
      },
      inProgressStudents: [],
      recentActivities: [],
      departmentStats: [],
      weeklyTrends: [],
      monthlyTrends: []
    };
  }

  // Pie Chart for Admission Status
  public pieChartType: ChartType = 'pie';
  public pieChartData: ChartData<'pie'> = {
    labels: ['Pending', 'In Progress', 'Completed', 'Rejected'],
    datasets: [{
      data: [0, 0, 0, 0],
      backgroundColor: ['#FFA726', '#42A5F5', '#66BB6A', '#EF5350'],
      hoverBackgroundColor: ['#FF9800', '#2196F3', '#4CAF50', '#F44336']
    }]
  };
  public pieChartOptions: ChartConfiguration['options'] = {
    responsive: true,
    maintainAspectRatio: false,
    plugins: {
      legend: {
        position: 'bottom',
      },
      title: {
        display: true,
        text: 'Admission Status Distribution'
      }
    }
  };

  // Bar Chart for Weekly Trends
  public barChartType: ChartType = 'bar';
  public barChartData: ChartData<'bar'> = {
    labels: [],
    datasets: [
      {
        label: 'Registrations',
        data: [],
        backgroundColor: '#42A5F5'
      },
      {
        label: 'Completions',
        data: [],
        backgroundColor: '#66BB6A'
      },
      {
        label: 'Pending',
        data: [],
        backgroundColor: '#FFA726'
      }
    ]
  };
  public barChartOptions: ChartConfiguration['options'] = {
    responsive: true,
    maintainAspectRatio: false,
    scales: {
      y: {
        beginAtZero: true
      }
    },
    plugins: {
      legend: {
        display: true,
        position: 'top'
      },
      title: {
        display: true,
        text: 'Weekly Admission Trends'
      }
    }
  };

  constructor(
    private dashboardService: DepartmentDashboardService,
    private authService: AuthService,
    private toastService: ToastService,
    private templateRouter: TemplateRouterService,
    private cdr: ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    console.log('AdmissionDashboardComponent: ngOnInit called');
    
    // Initialize with empty dashboard so component is visible
    this.dashboard = this.getEmptyDashboard();
    
    // Load data immediately on component initialization
    this.loadInstitutionIdAndData();
    
    // Listen for route changes to reload data when component becomes active
    this.routeSubscription = this.templateRouter.route$.subscribe(data => {
      console.log('AdmissionDashboardComponent: Route change detected:', data.templateRoute);
      if (data.templateRoute === 'admission-dashboard') {
        // Reload data when this route becomes active
        this.loadInstitutionIdAndData();
      }
    });
  }

  ngOnDestroy(): void {
    if (this.routeSubscription) {
      this.routeSubscription.unsubscribe();
    }
  }

  loadInstitutionIdAndData(): void {
    this.institutionId = this.authService.getCurrentInstitutionId();
    if (!this.institutionId) {
      const info = this.authService.getInstitutionInfo();
      this.institutionId = info?.institutionId || null;
    }
    
    if (this.institutionId) {
      this.loadDashboard();
    } else {
      // Retry after a short delay
      setTimeout(() => {
        this.institutionId = this.authService.getCurrentInstitutionId();
        if (!this.institutionId) {
          const info = this.authService.getInstitutionInfo();
          this.institutionId = info?.institutionId || null;
        }
        if (this.institutionId) {
          this.loadDashboard();
        } else {
          console.error('Institution ID not available');
          this.toastService.showError('Institution ID not found. Please login again.');
          this.isLoading = false;
        }
      }, 500);
    }
  }

  loadDashboard(): void {
    if (!this.institutionId) {
      console.error('Cannot load dashboard: Institution ID is null');
      return;
    }

    this.isLoading = true;
    console.log('Loading admission dashboard for institution:', this.institutionId);
    
    this.dashboardService.getRecentActivities(this.institutionId, 'ADMISSION').subscribe({
      next: (activities) => {
        this.recentActivities = activities || [];
        this.cdr.detectChanges();
      }
    });

    this.dashboardService.getAdmissionDashboard(this.institutionId).subscribe({
      next: (data) => {
        console.log('Admission dashboard data received:', data);
        this.dashboard = data;
        this.updateCharts();
        this.isLoading = false;
        this.cdr.detectChanges();
      },
      error: (error) => {
        this.isLoading = false;
        console.error('Error loading admission dashboard:', error);
        let errorMessage = 'Failed to load admission dashboard data.';
        if (error?.error?.msg) {
          errorMessage = error.error.msg;
        } else if (error?.message) {
          errorMessage = error.message;
        }
        this.toastService.showError(errorMessage);
        // Set empty dashboard to prevent template errors
        this.dashboard = {
          totalRegistrations: 0,
          pendingAdmissions: 0,
          inProgressAdmissions: 0,
          completedAdmissions: 0,
          rejectedAdmissions: 0,
          statusChart: {
            pending: 0,
            inProgress: 0,
            completed: 0,
            rejected: 0,
            pendingPercentage: 0,
            inProgressPercentage: 0,
            completedPercentage: 0,
            rejectedPercentage: 0
          },
          inProgressStudents: [],
          recentActivities: [],
          departmentStats: [],
          weeklyTrends: [],
          monthlyTrends: []
        };
        // Update charts with empty data
        this.updateCharts();
        this.cdr.detectChanges();
      }
    });
  }

  updateCharts(): void {
    if (!this.dashboard) return;

    // Update Pie Chart
    this.pieChartData = {
      labels: ['Pending', 'In Progress', 'Completed', 'Rejected'],
      datasets: [{
        data: [
          this.dashboard.statusChart.pending,
          this.dashboard.statusChart.inProgress,
          this.dashboard.statusChart.completed,
          this.dashboard.statusChart.rejected
        ],
        backgroundColor: ['#FFA726', '#42A5F5', '#66BB6A', '#EF5350'],
        hoverBackgroundColor: ['#FF9800', '#2196F3', '#4CAF50', '#F44336']
      }]
    };

    // Update Bar Chart
    if (this.dashboard.weeklyTrends && this.dashboard.weeklyTrends.length > 0) {
      this.barChartData = {
        labels: this.dashboard.weeklyTrends.map(t => t.period),
        datasets: [
          {
            label: 'Registrations',
            data: this.dashboard.weeklyTrends.map(t => t.registrations),
            backgroundColor: '#42A5F5'
          },
          {
            label: 'Completions',
            data: this.dashboard.weeklyTrends.map(t => t.completions),
            backgroundColor: '#66BB6A'
          },
          {
            label: 'Pending',
            data: this.dashboard.weeklyTrends.map(t => t.pending),
            backgroundColor: '#FFA726'
          }
        ]
      };
    }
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
    if (!stage) return 'Personal Details';
    const labels: { [key: string]: string } = {
      'PERSONAL_DETAILS': 'Personal Details',
      'ACADEMIC_DETAILS': 'Academic Details',
      'DOCUMENT_DETAILS': 'Document Details',
      'FEES_DETAILS': 'Fees Details',
      'COMPLETED': 'Completed'
    };
    return labels[stage] || stage;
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

  trackByDeptId(index: number, dept: any): any {
    return dept?.departmentId || index;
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

  onContainerClick(event: MouseEvent): void {
    const target = event.target as HTMLElement;
    if (target.closest('.btn-menu') || target.closest('.action-menu-overlay')) {
      return;
    }
    this.closeActionMenu();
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
