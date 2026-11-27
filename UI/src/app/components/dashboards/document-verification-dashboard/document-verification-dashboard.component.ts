import { Component, OnInit, OnDestroy, ChangeDetectorRef } from '@angular/core';
import { Subscription } from 'rxjs';
import { DepartmentDashboardService, DocumentVerificationDashboard } from '../../../services/department-dashboard.service';
import { AuthService } from '../../../services/auth.service';
import { ToastService } from '../../../services/toast.service';
import { TemplateRouterService } from '../../../services/template-router.service';
import { ChartConfiguration, ChartData, ChartType } from 'chart.js';

@Component({
  selector: 'app-document-verification-dashboard',
  templateUrl: './document-verification-dashboard.component.html',
  styleUrls: ['./document-verification-dashboard.component.scss']
})
export class DocumentVerificationDashboardComponent implements OnInit, OnDestroy {
  dashboard: DocumentVerificationDashboard | null = null;
  isLoading = true; // Start with loading true
  institutionId: number | null = null;
  private routeSubscription?: Subscription;
  
  // Initialize with empty dashboard structure
  private getEmptyDashboard(): DocumentVerificationDashboard {
    return {
      totalDocuments: 0,
      verifiedDocuments: 0,
      pendingVerification: 0,
      rejectedDocuments: 0,
      expiredDocuments: 0,
      statusChart: {
        verified: 0,
        pending: 0,
        rejected: 0,
        expired: 0,
        verifiedPercentage: 0,
        pendingPercentage: 0,
        rejectedPercentage: 0,
        expiredPercentage: 0
      },
      documentTypeStats: [],
      pendingDocuments: [],
      departmentStats: [],
      recentVerifications: [],
      weeklyTrends: [],
      monthlyTrends: [],
      expiringSoon: [],
      expiringSoonCount: 0
    };
  }

  // Pie Chart for Document Status
  public statusChartType: ChartType = 'pie';
  public statusChartData: ChartData<'pie'> = {
    labels: ['Verified', 'Pending', 'Rejected', 'Expired'],
    datasets: [{
      data: [0, 0, 0, 0],
      backgroundColor: ['#66BB6A', '#FFA726', '#EF5350', '#9E9E9E'],
      hoverBackgroundColor: ['#4CAF50', '#FF9800', '#F44336', '#757575']
    }]
  };
  public statusChartOptions: ChartConfiguration['options'] = {
    responsive: true,
    maintainAspectRatio: false,
    plugins: {
      legend: {
        position: 'bottom',
      },
      title: {
        display: false
      }
    }
  };

  // Bar Chart for Document Types
  public documentTypeChartType: ChartType = 'bar';
  public documentTypeChartData: ChartData<'bar'> = {
    labels: [],
    datasets: [
      {
        label: 'Total',
        data: [],
        backgroundColor: '#42A5F5'
      },
      {
        label: 'Verified',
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
  public documentTypeChartOptions: ChartConfiguration['options'] = {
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
        display: false
      }
    }
  };

  // Line Chart for Verification Trends
  public trendChartType: ChartType = 'line';
  public trendChartData: ChartData<'line'> = {
    labels: [],
    datasets: [
      {
        label: 'Verified',
        data: [],
        borderColor: '#66BB6A',
        backgroundColor: 'rgba(102, 187, 106, 0.1)',
        fill: true,
        tension: 0.4
      },
      {
        label: 'Pending',
        data: [],
        borderColor: '#FFA726',
        backgroundColor: 'rgba(255, 167, 38, 0.1)',
        fill: true,
        tension: 0.4
      }
    ]
  };
  public trendChartOptions: ChartConfiguration['options'] = {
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
        display: false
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
    console.log('DocumentVerificationDashboardComponent: ngOnInit called');
    
    // Initialize with empty dashboard so component is visible
    this.dashboard = this.getEmptyDashboard();
    
    // Load data immediately on component initialization
    this.loadInstitutionIdAndData();
    
    // Listen for route changes to reload data when component becomes active
    this.routeSubscription = this.templateRouter.route$.subscribe(data => {
      console.log('DocumentVerificationDashboardComponent: Route change detected:', data.templateRoute);
      if (data.templateRoute === 'document-verification-dashboard') {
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
    console.log('Loading document verification dashboard for institution:', this.institutionId);
    
    this.dashboardService.getDocumentVerificationDashboard(this.institutionId).subscribe({
      next: (data) => {
        console.log('Document verification dashboard data received:', data);
        this.dashboard = data;
        this.updateCharts();
        this.isLoading = false;
        this.cdr.detectChanges();
      },
      error: (error) => {
        this.isLoading = false;
        console.error('Error loading document verification dashboard:', error);
        let errorMessage = 'Failed to load document verification dashboard data.';
        if (error?.error?.msg) {
          errorMessage = error.error.msg;
        } else if (error?.message) {
          errorMessage = error.message;
        }
        this.toastService.showError(errorMessage);
        // Set empty dashboard to prevent template errors
        this.dashboard = this.getEmptyDashboard();
        // Update charts with empty data
        this.updateCharts();
        this.cdr.detectChanges();
      }
    });
  }

  updateCharts(): void {
    if (!this.dashboard) return;

    // Update Status Pie Chart
    this.statusChartData = {
      labels: ['Verified', 'Pending', 'Rejected', 'Expired'],
      datasets: [{
        data: [
          this.dashboard.statusChart.verified,
          this.dashboard.statusChart.pending,
          this.dashboard.statusChart.rejected,
          this.dashboard.statusChart.expired
        ],
        backgroundColor: ['#66BB6A', '#FFA726', '#EF5350', '#9E9E9E'],
        hoverBackgroundColor: ['#4CAF50', '#FF9800', '#F44336', '#757575']
      }]
    };

    // Update Document Type Chart
    if (this.dashboard.documentTypeStats && this.dashboard.documentTypeStats.length > 0) {
      this.documentTypeChartData = {
        labels: this.dashboard.documentTypeStats.map(d => d.documentType),
        datasets: [
          {
            label: 'Total',
            data: this.dashboard.documentTypeStats.map(d => d.totalCount),
            backgroundColor: '#42A5F5'
          },
          {
            label: 'Verified',
            data: this.dashboard.documentTypeStats.map(d => d.verifiedCount),
            backgroundColor: '#66BB6A'
          },
          {
            label: 'Pending',
            data: this.dashboard.documentTypeStats.map(d => d.pendingCount),
            backgroundColor: '#FFA726'
          }
        ]
      };
    }

    // Update Trend Chart
    if (this.dashboard.weeklyTrends && this.dashboard.weeklyTrends.length > 0) {
      this.trendChartData = {
        labels: this.dashboard.weeklyTrends.map(t => t.period),
        datasets: [
          {
            label: 'Verified',
            data: this.dashboard.weeklyTrends.map(t => t.verifiedCount),
            borderColor: '#66BB6A',
            backgroundColor: 'rgba(102, 187, 106, 0.1)',
            fill: true,
            tension: 0.4
          },
          {
            label: 'Pending',
            data: this.dashboard.weeklyTrends.map(t => t.pendingCount),
            borderColor: '#FFA726',
            backgroundColor: 'rgba(255, 167, 38, 0.1)',
            fill: true,
            tension: 0.4
          }
        ]
      };
    }
  }

  getDocumentTypeLabel(type: string): string {
    return type.replace(/_/g, ' ').replace(/\b\w/g, l => l.toUpperCase());
  }

  getUrgencyClass(days: number): string {
    if (days <= 7) return 'critical';
    if (days <= 15) return 'warning';
    return 'normal';
  }

  trackByDeptId(index: number, dept: any): any {
    return dept?.departmentId || index;
  }
}
