import { Component, OnInit, OnChanges, SimpleChanges, Input } from '@angular/core';
import { firstAiScalar } from '../../../utils/ai-binding-prefill';
import { StudentFeesService, StudentFeeItem, RecordPaymentRequest } from '../../../services/student-fees.service';
import { TemplateRouterService } from '../../../services/template-router.service';
import { ToastService } from '../../../services/toast.service';
import { AuthService } from '../../../services/auth.service';

@Component({
  selector: 'app-create-payment-modal',
  templateUrl: './create-payment-modal.component.html',
  styleUrls: ['./create-payment-modal.component.scss']
})
export class CreatePaymentModalComponent implements OnInit, OnChanges {
  @Input() bindingData: any;
  @Input() hideCloseButton = false;

  payableFees: StudentFeeItem[] = [];
  selectedFee: StudentFeeItem | null = null;
  isLoadingFees = true;
  isSubmitting = false;
  institutionId: number | null = null;

  formData: Partial<RecordPaymentRequest> = {
    paidAmount: 0,
    paymentDate: this.getTodayDate(),
    paymentMode: 'CASH',
    transactionId: '',
    receiptNumber: '',
    remarks: '',
    nextDueDate: ''
  };

  paymentModes = [
    { value: 'CASH', label: 'Cash' },
    { value: 'CHEQUE', label: 'Cheque' },
    { value: 'ONLINE', label: 'Online' },
    { value: 'UPI', label: 'UPI' },
    { value: 'CARD', label: 'Card' },
    { value: 'BANK_TRANSFER', label: 'Bank Transfer' }
  ];

  constructor(
    private studentFeesService: StudentFeesService,
    private templateRouter: TemplateRouterService,
    private toastService: ToastService,
    private authService: AuthService
  ) {}

  private getTodayDate(): string {
    const d = new Date();
    return d.toISOString().slice(0, 10);
  }

  isStudentMode = false;

  ngOnInit(): void {
    this.isStudentMode = !!this.bindingData?.isStudent;
    this.institutionId = this.bindingData?.institutionId ?? this.authService.getCurrentInstitutionId();
    if (this.isStudentMode) {
      this.loadMyPayableFees();
    } else if (this.institutionId) {
      this.loadPayableFees();
    } else {
      this.toastService.showError('Institution not found. Please login again.');
      this.isLoadingFees = false;
    }
    if (!this.formData.paymentDate) {
      this.formData.paymentDate = this.getTodayDate();
    }
    this.applyAiBindingPrefill();
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['bindingData']) {
      this.applyAiBindingPrefill();
    }
  }

  private applyAiBindingPrefill(): void {
    const b = this.bindingData;
    if (!b || typeof b !== 'object') return;
    const remarks = firstAiScalar(b, 'remarks', 'description', 'note');
    if (remarks !== null) this.formData.remarks = String(remarks);
    const pd = firstAiScalar(b, 'paymentDate');
    if (pd !== null && /^\d{4}-\d{2}-\d{2}$/.test(String(pd))) {
      this.formData.paymentDate = String(pd);
    }
    const pm = firstAiScalar(b, 'paymentMode');
    if (pm !== null) {
      const m = String(pm).toUpperCase();
      if (this.paymentModes.some((x) => x.value === m)) {
        this.formData.paymentMode = m as any;
      }
    }
    const paid = firstAiScalar(b, 'paidAmount');
    if (paid !== null && !Number.isNaN(Number(paid))) {
      this.formData.paidAmount = Number(paid);
    }
    const tx = firstAiScalar(b, 'transactionId');
    if (tx !== null) this.formData.transactionId = String(tx);
    const rc = firstAiScalar(b, 'receiptNumber');
    if (rc !== null) this.formData.receiptNumber = String(rc);
  }

  loadMyPayableFees(): void {
    this.isLoadingFees = true;
    const preselectedId = this.bindingData?.preselectedFeeId;
    this.studentFeesService.getMyFees().subscribe({
      next: (fees) => {
        this.payableFees = (fees || []).filter(
          f => f.paymentStatus === 'PENDING' || f.paymentStatus === 'PARTIAL'
        );
        this.isLoadingFees = false;
        if (this.payableFees.length > 0 && !this.selectedFee) {
          const preselect = preselectedId
            ? this.payableFees.find(f => f.id === preselectedId)
            : null;
          this.selectFee(preselect || this.payableFees[0]);
        }
      },
      error: () => {
        this.isLoadingFees = false;
        this.payableFees = [];
      }
    });
  }

  loadPayableFees(): void {
    if (!this.institutionId) return;
    this.isLoadingFees = true;
    this.studentFeesService.getPayableFees(this.institutionId).subscribe({
      next: (fees) => {
        this.payableFees = fees || [];
        this.isLoadingFees = false;
        if (this.payableFees.length > 0 && !this.selectedFee) {
          this.selectFee(this.payableFees[0]);
        }
      },
      error: () => {
        this.isLoadingFees = false;
        this.payableFees = [];
      }
    });
  }

  selectFee(fee: StudentFeeItem | null): void {
    this.selectedFee = fee;
    this.formData.paidAmount = fee ? fee.dueAmount : 0;
    this.formData.nextDueDate = '';
  }

  isPayingPartial(): boolean {
    if (!this.selectedFee || !this.formData.paidAmount) return false;
    const paid = Number(this.formData.paidAmount);
    const due = Number(this.selectedFee.dueAmount) || 0;
    return due > 0 && paid > 0 && paid < due;
  }

  getTomorrowDate(): string {
    const d = new Date();
    d.setDate(d.getDate() + 1);
    return d.toISOString().slice(0, 10);
  }

  onSubmit(): void {
    if (!this.selectedFee) {
      this.toastService.showError('Please select a fee to pay.');
      return;
    }
    const amount = this.formData.paidAmount;
    if (!amount || amount <= 0) {
      this.toastService.showError('Please enter a valid payment amount.');
      return;
    }
    if (amount > (this.selectedFee.dueAmount || 0)) {
      this.toastService.showError('Payment amount cannot exceed due amount.');
      return;
    }
    if (!this.formData.paymentDate) {
      this.toastService.showError('Please select payment date.');
      return;
    }

    this.isSubmitting = true;
    const request: RecordPaymentRequest = {
      paidAmount: amount,
      paymentDate: this.formData.paymentDate,
      paymentMode: this.formData.paymentMode,
      transactionId: this.formData.transactionId || undefined,
      receiptNumber: this.formData.receiptNumber || undefined,
      remarks: this.formData.remarks || undefined,
      nextDueDate: this.formData.nextDueDate || undefined
    };

    this.studentFeesService.recordPayment(this.selectedFee.id, request).subscribe({
      next: () => {
        this.isSubmitting = false;
        this.toastService.showSuccess('Payment recorded successfully!');
        this.bindingData?.onSuccess?.();
        this.close();
      },
      error: (err) => {
        this.isSubmitting = false;
        this.toastService.showError(err?.message || 'Failed to record payment.');
      }
    });
  }

  close(): void {
    this.templateRouter.close('create-payment');
  }

  formatCurrency(amount: number): string {
    if (!amount && amount !== 0) return '₹0';
    return new Intl.NumberFormat('en-IN', {
      style: 'currency',
      currency: 'INR',
      maximumFractionDigits: 0
    }).format(amount);
  }

  getFeeDisplayLabel(fee: StudentFeeItem): string {
    if (this.isStudentMode) {
      return `${fee.feeName} (${fee.feeType}) - Due: ${this.formatCurrency(fee.dueAmount)}${fee.academicYear ? ' - ' + fee.academicYear : ''}`;
    }
    return `${fee.studentName} (${fee.studentCode}) - ${fee.feeName} - Due: ${this.formatCurrency(fee.dueAmount)}`;
  }
}
