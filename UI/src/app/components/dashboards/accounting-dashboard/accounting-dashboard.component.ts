import { Component, OnInit, OnDestroy, ChangeDetectorRef } from '@angular/core';
import { Subscription } from 'rxjs';
import { DepartmentDashboardService, AccountingDashboard } from '../../../services/department-dashboard.service';
import { AuthService } from '../../../services/auth.service';
import { StudentFeesService, StudentFeeItem, PaymentOrderResponse } from '../../../services/student-fees.service';
import { NotificationService } from '../../../services/notification.service';
import { ToastService } from '../../../services/toast.service';
import { TemplateRouterService } from '../../../services/template-router.service';
import { ChartConfiguration, ChartData, ChartType } from 'chart.js';

@Component({
  selector: 'app-accounting-dashboard',
  templateUrl: './accounting-dashboard.component.html',
  styleUrls: ['./accounting-dashboard.component.scss']
})
export class AccountingDashboardComponent implements OnInit, OnDestroy {
  dashboard: AccountingDashboard | null = null;
  isLoading = true; // Start with loading true
  institutionId: number | null = null;
  private routeSubscription?: Subscription;
  isStudent = false;
  myFees: StudentFeeItem[] = [];
  studentFeeSummary = { totalAmount: 0, paidAmount: 0, pendingAmount: 0, overdueAmount: 0 };
  feesByYear: { year: number | string; total: number; fees: StudentFeeItem[] }[] = [];
  myTransactions: StudentFeeItem[] = [];
  payableFees: StudentFeeItem[] = [];
  payableFeesCount = 0;
  studentFeeTab: 'overview' | 'pending' | 'transactions' | 'all-fees' = 'overview';

  // Fee status pie chart (student)
  feeStatusChartType: ChartType = 'pie';
  feeStatusChartData: ChartData<'pie'> = {
    labels: ['Paid', 'Pending', 'Partial'],
    datasets: [{
      data: [0, 0, 0],
      backgroundColor: ['#10b981', '#f59e0b', '#3b82f6'],
      hoverBackgroundColor: ['#059669', '#d97706', '#2563eb']
    }]
  };
  feeStatusChartOptions: ChartConfiguration['options'] = {
    responsive: true,
    maintainAspectRatio: false,
    plugins: {
      legend: { position: 'bottom' },
      title: { display: false }
    }
  };

  // Monthly payment bar chart (student)
  monthlyPaymentChartType: ChartType = 'bar';
  monthlyPaymentChartData: ChartData<'bar'> = {
    labels: [],
    datasets: [{
      label: 'Amount Paid',
      data: [],
      backgroundColor: 'rgba(16, 185, 129, 0.85)',
      hoverBackgroundColor: 'rgba(5, 150, 105, 0.9)',
      borderRadius: 6
    }]
  };
  monthlyPaymentChartOptions: ChartConfiguration['options'] = {
    responsive: true,
    maintainAspectRatio: false,
    scales: {
      y: { beginAtZero: true },
      x: { grid: { display: false } }
    },
    plugins: {
      legend: { display: false },
      title: { display: false }
    }
  };
  
  // Initialize with empty dashboard structure
  private getEmptyDashboard(): AccountingDashboard {
    return {
      totalFeesAmount: 0,
      collectedFeesAmount: 0,
      pendingFeesAmount: 0,
      partialFeesAmount: 0,
      refundedFeesAmount: 0,
      totalFeeRecords: 0,
      paidFeeRecords: 0,
      pendingFeeRecords: 0,
      partialFeeRecords: 0,
      collectionPercentage: 0,
      pendingPercentage: 0,
      paymentModeStats: [],
      feeTypeStats: [],
      departmentFeesStats: [],
      recentTransactions: [],
      monthlyCollectionTrends: [],
      weeklyCollectionTrends: [],
      overdueFees: [],
      totalOverdueAmount: 0,
      overdueCount: 0
    };
  }

  // Pie Chart for Payment Modes
  public paymentModeChartType: ChartType = 'pie';
  public paymentModeChartData: ChartData<'pie'> = {
    labels: [],
    datasets: [{
      data: [],
      backgroundColor: ['#42A5F5', '#66BB6A', '#FFA726', '#EF5350', '#AB47BC', '#26A69A'],
      hoverBackgroundColor: ['#2196F3', '#4CAF50', '#FF9800', '#F44336', '#9C27B0', '#00897B']
    }]
  };
  public paymentModeChartOptions: ChartConfiguration['options'] = {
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

  // Bar Chart for Fee Types
  public feeTypeChartType: ChartType = 'bar';
  public feeTypeChartData: ChartData<'bar'> = {
    labels: [],
    datasets: [
      {
        label: 'Total Amount',
        data: [],
        backgroundColor: '#42A5F5'
      },
      {
        label: 'Collected',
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
  public feeTypeChartOptions: ChartConfiguration['options'] = {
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

  // Line Chart for Collection Trends
  public trendChartType: ChartType = 'line';
  public trendChartData: ChartData<'line'> = {
    labels: [],
    datasets: [
      {
        label: 'Collected',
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
    private studentFeesService: StudentFeesService,
    private toastService: ToastService,
    private templateRouter: TemplateRouterService,
    private notificationService: NotificationService,
    private cdr: ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    console.log('AccountingDashboardComponent: ngOnInit called');
    
    // Initialize with empty dashboard so component is visible
    this.dashboard = this.getEmptyDashboard();
    
    // Load data immediately on component initialization
    this.loadInstitutionIdAndData();
    
    // Listen for route changes to reload data when component becomes active
    this.routeSubscription = this.templateRouter.route$.subscribe(data => {
      console.log('AccountingDashboardComponent: Route change detected:', data.templateRoute);
      if (data.templateRoute === 'accounting-dashboard') {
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
    this.isStudent = this.authService.isStudent();
    if (this.isStudent) {
      this.loadMyFees();
      return;
    }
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

  loadMyFees(): void {
    this.isLoading = true;
    this.studentFeesService.getMyFees().subscribe({
      next: (fees) => {
        this.myFees = fees || [];
        this.computeStudentFeeSummary();
        this.computeFeesByYear();
        this.computeMyTransactions();
        this.payableFees = this.myFees.filter(f =>
          f.paymentStatus === 'PENDING' || f.paymentStatus === 'PARTIAL'
        );
        this.payableFeesCount = this.payableFees.length;
        this.updateStudentCharts();
        this.isLoading = false;
        this.cdr.detectChanges();
      },
      error: () => {
        this.myFees = [];
        this.payableFeesCount = 0;
        this.isLoading = false;
        this.cdr.detectChanges();
      }
    });
  }

  private computeStudentFeeSummary(): void {
    let totalAmount = 0, paidAmount = 0, pendingAmount = 0, overdueAmount = 0;
    const today = new Date();
    today.setHours(0, 0, 0, 0);
    this.myFees.forEach(f => {
      const amt = f.amount || 0;
      const paid = f.paidAmount || 0;
      const due = f.dueAmount || 0;
      totalAmount += amt;
      paidAmount += paid;
      if (f.paymentStatus === 'PENDING' || f.paymentStatus === 'PARTIAL') {
        pendingAmount += due;
        if (f.dueDate && new Date(f.dueDate) < today && due > 0) {
          overdueAmount += due;
        }
      }
    });
    this.studentFeeSummary = { totalAmount, paidAmount, pendingAmount, overdueAmount };
  }

  private computeFeesByYear(): void {
    const byYear = new Map<number | string, StudentFeeItem[]>();
    this.myFees.forEach(f => {
      const key = f.academicYear ?? 'Other';
      if (!byYear.has(key)) byYear.set(key, []);
      byYear.get(key)!.push(f);
    });
    this.feesByYear = Array.from(byYear.entries())
      .map(([year, fees]) => ({
        year,
        total: fees.reduce((s, f) => s + (f.amount || 0), 0),
        fees
      }))
      .sort((a, b) => Number(b.year) - Number(a.year));
  }

  private computeMyTransactions(): void {
    this.myTransactions = this.myFees
      .filter(f => f.paymentDate && (f.paidAmount || 0) > 0)
      .sort((a, b) => (b.paymentDate || '').localeCompare(a.paymentDate || ''));
  }

  openStudentPayFee(): void {
    this.templateRouter.navigate('create-payment', {
      isStudent: true,
      totalPendingAmount: this.studentFeeSummary.pendingAmount,
      onSuccess: () => this.loadMyFees()
    });
  }

  openPayForFee(fee: StudentFeeItem): void {
    this.openPaymentModal(fee);
  }

  private updateStudentCharts(): void {
    this.updateFeeStatusChart();
    this.updateMonthlyPaymentChart();
  }

  private updateFeeStatusChart(): void {
    let paidAmt = 0, pendingAmt = 0, partialAmt = 0;
    this.myFees.forEach(f => {
      const paid = f.paidAmount || 0;
      const due = f.dueAmount ?? f.amount ?? 0;
      if (f.paymentStatus === 'PAID') paidAmt += paid;
      else if (f.paymentStatus === 'PENDING') pendingAmt += due;
      else if (f.paymentStatus === 'PARTIAL') partialAmt += due;
    });
    this.feeStatusChartData = {
      labels: ['Paid', 'Pending', 'Partial'],
      datasets: [{
        data: [paidAmt, pendingAmt, partialAmt],
        backgroundColor: ['#10b981', '#f59e0b', '#3b82f6'],
        hoverBackgroundColor: ['#059669', '#d97706', '#2563eb']
      }]
    };
  }

  private updateMonthlyPaymentChart(): void {
    const byMonth = new Map<string, number>();
    const now = new Date();
    for (let i = 5; i >= 0; i--) {
      const d = new Date(now.getFullYear(), now.getMonth() - i, 1);
      const key = `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`;
      byMonth.set(key, 0);
    }
    this.myTransactions.forEach(t => {
      if (t.paymentDate && (t.paidAmount || 0) > 0) {
        const d = new Date(t.paymentDate);
        const key = `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`;
        byMonth.set(key, (byMonth.get(key) || 0) + (t.paidAmount || 0));
      }
    });
    const labels = Array.from(byMonth.keys()).map(k => {
      const [y, m] = k.split('-');
      const dt = new Date(parseInt(y, 10), parseInt(m, 10) - 1);
      return dt.toLocaleDateString('en-IN', { month: 'short', year: '2-digit' });
    });
    const data = Array.from(byMonth.values());
    this.monthlyPaymentChartData = {
      labels,
      datasets: [{
        label: 'Amount Paid',
        data,
        backgroundColor: 'rgba(16, 185, 129, 0.85)',
        hoverBackgroundColor: 'rgba(5, 150, 105, 0.9)',
        borderRadius: 6
      }]
    };
  }

  downloadReceipt(t: StudentFeeItem): void {
    const receiptHtml = `
<!DOCTYPE html>
<html><head><meta charset="utf-8"><title>Fee Receipt</title>
<style>
body{font-family:Arial,sans-serif;max-width:400px;margin:40px auto;padding:24px;border:1px solid #e5e7eb;border-radius:12px;}
h2{color:#7c3aed;margin:0 0 20px 0;font-size:20px;}
.row{display:flex;justify-content:space-between;padding:8px 0;border-bottom:1px solid #f3f4f6;}
.label{color:#6b7280;}.value{font-weight:600;}
.amount{font-size:24px;color:#10b981;margin:16px 0;}
.footer{margin-top:24px;font-size:12px;color:#9ca3af;}
</style></head><body>
<h2>Fee Payment Receipt</h2>
<div class="row"><span class="label">Date</span><span class="value">${t.paymentDate ? new Date(t.paymentDate).toLocaleDateString('en-IN') : '—'}</span></div>
<div class="row"><span class="label">Fee</span><span class="value">${t.feeName || '—'} (${t.feeType || ''})</span></div>
<div class="row"><span class="label">Amount Paid</span><span class="value amount">${this.formatCurrency(t.paidAmount || 0)}</span></div>
<div class="row"><span class="label">Payment Mode</span><span class="value">${t.paymentMode || 'N/A'}</span></div>
<div class="row"><span class="label">Receipt / Ref</span><span class="value">${t.receiptNumber || t.transactionId || '—'}</span></div>
<div class="footer">Generated from Campus Intellect • ${new Date().toLocaleString()}</div>
</body></html>`;
    const blob = new Blob([receiptHtml], { type: 'text/html' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `receipt-${t.feeName || 'fee'}-${t.paymentDate || 'receipt'}.html`;
    a.click();
    URL.revokeObjectURL(url);
  }

  loadDashboard(): void {
    if (!this.institutionId) {
      console.error('Cannot load dashboard: Institution ID is null');
      return;
    }

    this.isLoading = true;
    console.log('Loading accounting dashboard for institution:', this.institutionId);
    
    this.dashboardService.getAccountingDashboard(this.institutionId).subscribe({
      next: (data) => {
        console.log('Accounting dashboard data received:', data);
        this.dashboard = data;
        this.updateCharts();
        this.isLoading = false;
        this.cdr.detectChanges();
      },
      error: (error) => {
        this.isLoading = false;
        console.error('Error loading accounting dashboard:', error);
        let errorMessage = 'Failed to load accounting dashboard data.';
        if (error?.error?.msg) {
          errorMessage = error.error.msg;
        } else if (error?.message) {
          errorMessage = error.message;
        }
        this.toastService.showError(errorMessage);
        // Set empty dashboard to prevent template errors
        this.dashboard = {
          totalFeesAmount: 0,
          collectedFeesAmount: 0,
          pendingFeesAmount: 0,
          partialFeesAmount: 0,
          refundedFeesAmount: 0,
          totalFeeRecords: 0,
          paidFeeRecords: 0,
          pendingFeeRecords: 0,
          partialFeeRecords: 0,
          collectionPercentage: 0,
          pendingPercentage: 0,
          paymentModeStats: [],
          feeTypeStats: [],
          departmentFeesStats: [],
          recentTransactions: [],
          monthlyCollectionTrends: [],
          weeklyCollectionTrends: [],
          overdueFees: [],
          totalOverdueAmount: 0,
          overdueCount: 0
        };
        // Update charts with empty data
        this.updateCharts();
        this.cdr.detectChanges();
      }
    });
  }

  updateCharts(): void {
    if (!this.dashboard) return;

    // Update Payment Mode Chart
    if (this.dashboard.paymentModeStats && this.dashboard.paymentModeStats.length > 0) {
      this.paymentModeChartData = {
        labels: this.dashboard.paymentModeStats.map(p => p.paymentMode),
        datasets: [{
          data: this.dashboard.paymentModeStats.map(p => p.totalAmount),
          backgroundColor: ['#42A5F5', '#66BB6A', '#FFA726', '#EF5350', '#AB47BC', '#26A69A'],
          hoverBackgroundColor: ['#2196F3', '#4CAF50', '#FF9800', '#F44336', '#9C27B0', '#00897B']
        }]
      };
    }

    // Update Fee Type Chart
    if (this.dashboard.feeTypeStats && this.dashboard.feeTypeStats.length > 0) {
      this.feeTypeChartData = {
        labels: this.dashboard.feeTypeStats.map(f => f.feeType),
        datasets: [
          {
            label: 'Total Amount',
            data: this.dashboard.feeTypeStats.map(f => f.totalAmount),
            backgroundColor: '#42A5F5'
          },
          {
            label: 'Collected',
            data: this.dashboard.feeTypeStats.map(f => f.collectedAmount),
            backgroundColor: '#66BB6A'
          },
          {
            label: 'Pending',
            data: this.dashboard.feeTypeStats.map(f => f.pendingAmount),
            backgroundColor: '#FFA726'
          }
        ]
      };
    }

    // Update Trend Chart
    if (this.dashboard.monthlyCollectionTrends && this.dashboard.monthlyCollectionTrends.length > 0) {
      this.trendChartData = {
        labels: this.dashboard.monthlyCollectionTrends.map(t => t.period),
        datasets: [
          {
            label: 'Collected',
            data: this.dashboard.monthlyCollectionTrends.map(t => t.collectedAmount),
            borderColor: '#66BB6A',
            backgroundColor: 'rgba(102, 187, 106, 0.1)',
            fill: true,
            tension: 0.4
          },
          {
            label: 'Pending',
            data: this.dashboard.monthlyCollectionTrends.map(t => t.pendingAmount),
            borderColor: '#FFA726',
            backgroundColor: 'rgba(255, 167, 38, 0.1)',
            fill: true,
            tension: 0.4
          }
        ]
      };
    }
  }

  formatCurrency(amount: number): string {
    if (!amount && amount !== 0) return '₹0';
    return new Intl.NumberFormat('en-IN', {
      style: 'currency',
      currency: 'INR',
      maximumFractionDigits: 0
    }).format(amount);
  }

  trackByDeptId(index: number, dept: any): any {
    return dept?.departmentId || index;
  }

  notifyingStudentId: number | null = null;

  // ── Payment modal state ──────────────────────────────────────────
  paymentModalOpen = false;
  selectedFeeForPayment: StudentFeeItem | null = null;
  paymentProcessing = false;
  paymentSuccess = false;
  paymentStatusMessage = '';

  // Form fields
  paymentAmount = 0;
  paymentDate = '';
  nextDueDate = '';
  paymentMode: 'UPI' | 'CASH' | 'CARD' | 'BANK_TRANSFER' = 'UPI';
  selectedUpiApp: 'gpay' | 'phonepe' | 'paytm' | 'upi' = 'gpay';
  payTransactionId = '';

  openPaymentModal(fee: StudentFeeItem): void {
    this.selectedFeeForPayment = fee;
    this.paymentAmount = fee.dueAmount || 0;
    this.paymentDate = new Date().toISOString().split('T')[0];
    this.nextDueDate = '';
    this.paymentMode = 'UPI';
    this.selectedUpiApp = 'gpay';
    this.payTransactionId = '';
    this.paymentModalOpen = true;
    this.paymentProcessing = false;
    this.paymentSuccess = false;
    this.paymentStatusMessage = '';
  }

  closePaymentModal(): void {
    if (this.paymentProcessing) return;
    const wasSuccess = this.paymentSuccess;
    this.paymentModalOpen = false;
    this.selectedFeeForPayment = null;
    this.paymentSuccess = false;
    if (wasSuccess) { this.loadMyFees(); }
  }

  isPartialPaymentSelected(): boolean {
    return !!this.selectedFeeForPayment &&
           this.paymentAmount > 0 &&
           this.paymentAmount < (this.selectedFeeForPayment.dueAmount || 0);
  }

  onPaymentAmountChange(): void {
    if (!this.isPartialPaymentSelected()) { this.nextDueDate = ''; }
  }

  getTomorrowDate(): string {
    const d = new Date();
    d.setDate(d.getDate() + 1);
    return d.toISOString().split('T')[0];
  }

  submitPayment(): void {
    if (!this.selectedFeeForPayment || !this.paymentAmount) return;
    if (this.paymentMode === 'UPI') {
      this.initiateUpiPayment(this.selectedUpiApp);
    } else {
      this.recordDirectPayment();
    }
  }

  private recordDirectPayment(): void {
    if (!this.selectedFeeForPayment) return;
    this.paymentProcessing = true;
    this.paymentStatusMessage = 'Recording payment…';

    this.studentFeesService.recordPayment(this.selectedFeeForPayment.id, {
      paidAmount: this.paymentAmount,
      paymentDate: this.paymentDate,
      paymentMode: this.paymentMode,
      transactionId: this.payTransactionId || undefined,
      nextDueDate: this.isPartialPaymentSelected() ? this.nextDueDate || undefined : undefined
    }).subscribe({
      next: () => {
        this.paymentProcessing = false;
        this.paymentSuccess = true;
        this.toastService.showSuccess('Payment recorded successfully!');
        this.loadMyFees();
        this.cdr.detectChanges();
      },
      error: (err) => {
        this.paymentProcessing = false;
        this.toastService.showError(err?.message || 'Failed to record payment.');
        this.cdr.detectChanges();
      }
    });
  }

  initiateUpiPayment(method: 'gpay' | 'phonepe' | 'paytm' | 'upi'): void {
    if (!this.selectedFeeForPayment) return;
    this.paymentProcessing = true;
    this.paymentStatusMessage = 'Creating payment order…';

    this.studentFeesService.createPaymentOrder(this.selectedFeeForPayment.id).subscribe({
      next: (order: PaymentOrderResponse) => {
        this.paymentStatusMessage = 'Opening payment gateway…';
        this.openRazorpayCheckout(order, method);
      },
      error: (err) => {
        this.paymentProcessing = false;
        this.toastService.showError(err?.message || 'Failed to create payment order. Please try again.');
        this.cdr.detectChanges();
      }
    });
  }

  // Keep old method name for backward compat
  initiatePayment(method: 'gpay' | 'phonepe' | 'paytm' | 'upi'): void {
    this.initiateUpiPayment(method);
  }

  private openRazorpayCheckout(order: PaymentOrderResponse, method: string): void {
    const methodMap: Record<string, object> = {
      gpay:    { upi: true, upi_intent: { google_pay: true } },
      phonepe: { upi: true, upi_intent: { phonepe: true } },
      paytm:   { upi: true, wallet: true },
      upi:     { upi: true }
    };

    const options: any = {
      key: order.keyId,
      amount: order.amountInPaise,
      currency: order.currency || 'INR',
      name: order.institutionName || 'Campus Intellect',
      description: order.feeName,
      order_id: order.razorpayOrderId,
      prefill: { name: order.studentName },
      method: methodMap[method] || { upi: true },
      theme: { color: '#7c3aed' },
      modal: {
        ondismiss: () => {
          this.paymentProcessing = false;
          this.paymentStatusMessage = '';
          this.cdr.detectChanges();
        }
      },
      handler: (response: any) => {
        this.paymentStatusMessage = 'Verifying payment…';
        this.cdr.detectChanges();
        this.verifyAndFinalise(order.feeId, response);
      }
    };

    const rzp = new (window as any).Razorpay(options);
    rzp.on('payment.failed', (resp: any) => {
      this.paymentProcessing = false;
      this.toastService.showError('Payment failed: ' + (resp?.error?.description || 'Unknown error'));
      this.cdr.detectChanges();
    });
    rzp.open();
  }

  private verifyAndFinalise(feeId: number, razorpayResponse: any): void {
    this.studentFeesService.verifyPayment(feeId, {
      razorpayOrderId: razorpayResponse.razorpay_order_id,
      razorpayPaymentId: razorpayResponse.razorpay_payment_id,
      razorpaySignature: razorpayResponse.razorpay_signature
    }).subscribe({
      next: () => {
        this.paymentProcessing = false;
        this.paymentSuccess = true;
        this.toastService.showSuccess('Payment verified and fee updated successfully!');
        this.loadMyFees();
        this.cdr.detectChanges();
      },
      error: (err) => {
        this.paymentProcessing = false;
        this.toastService.showError(err?.message || 'Payment verification failed. Please contact support.');
        this.cdr.detectChanges();
      }
    });
  }
  // ── End Payment modal ────────────────────────────────────────────

  openCreateFee(): void {
    this.templateRouter.navigate('create-fee', {
      onSuccess: () => this.loadDashboard()
    });
  }

  openCreatePayment(): void {
    this.templateRouter.navigate('create-payment', {
      institutionId: this.institutionId,
      onSuccess: () => this.loadDashboard()
    });
  }

  notifyStudent(fee: any): void {
    if (!this.institutionId || !fee?.studentId) {
      this.toastService.showError('Unable to send reminder. Missing data.');
      return;
    }
    if (this.notifyingStudentId === fee.studentId) return;
    this.notifyingStudentId = fee.studentId;

    this.notificationService.notifyStudentOverdueFee({
      studentId: fee.studentId,
      institutionId: this.institutionId,
      feeType: fee.feeType,
      feeName: fee.feeName,
      dueAmount: fee.dueAmount,
      dueDate: fee.dueDate,
      daysOverdue: fee.daysOverdue
    }).subscribe({
      next: () => {
        this.toastService.showSuccess(`Reminder sent via email and in-app notification to ${fee.studentName || 'student'}`);
        this.notifyingStudentId = null;
        this.cdr.detectChanges();
      },
      error: (err) => {
        this.notifyingStudentId = null;
        this.toastService.showError(err?.message || 'Failed to send reminder');
        this.cdr.detectChanges();
      }
    });
  }
}
