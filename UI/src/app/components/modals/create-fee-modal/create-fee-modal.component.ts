import { Component, OnInit, OnChanges, SimpleChanges, Input } from '@angular/core';
import { firstAiScalar } from '../../../utils/ai-binding-prefill';
import { StudentFeesService, CreateFeeRequest } from '../../../services/student-fees.service';
import { DepartmentService, Department } from '../../../services/department.service';
import { ClassService, ClassInfo } from '../../../services/class.service';
import { TemplateRouterService } from '../../../services/template-router.service';
import { ToastService } from '../../../services/toast.service';
import { AuthService } from '../../../services/auth.service';

const FEE_TYPES = [
  { value: 'ADMISSION', label: 'Admission' },
  { value: 'TUITION', label: 'Tuition' },
  { value: 'EXAM', label: 'Exam' },
  { value: 'LIBRARY', label: 'Library' },
  { value: 'LAB', label: 'Lab' },
  { value: 'HOSTEL', label: 'Hostel' },
  { value: 'TRANSPORT', label: 'Transport' },
  { value: 'SPORTS', label: 'Sports' },
  { value: 'DEVELOPMENT', label: 'Development' },
  { value: 'SECURITY', label: 'Security' },
  { value: 'OTHER', label: 'Other' }
];

@Component({
  selector: 'app-create-fee-modal',
  templateUrl: './create-fee-modal.component.html',
  styleUrls: ['./create-fee-modal.component.scss']
})
export class CreateFeeModalComponent implements OnInit, OnChanges {
  @Input() bindingData: any;
  @Input() hideCloseButton = false;

  departments: Department[] = [];
  classes: ClassInfo[] = [];
  institutionId: number | null = null;
  isLoadingDepts = true;
  isLoadingClasses = false;
  isSubmitting = false;

  form: Partial<CreateFeeRequest> = {
    departmentId: 0,
    classId: null,
    feeType: 'EXAM',
    feeName: '',
    amount: 0,
    dueDate: this.getTodayDate(),
    academicYear: new Date().getFullYear(),
    sendReminder: true
  };

  feeTypes = FEE_TYPES;

  constructor(
    private studentFeesService: StudentFeesService,
    private departmentService: DepartmentService,
    private classService: ClassService,
    private templateRouter: TemplateRouterService,
    private toastService: ToastService,
    private authService: AuthService
  ) {}

  private getTodayDate(): string {
    return new Date().toISOString().slice(0, 10);
  }

  ngOnInit(): void {
    this.institutionId = this.authService.getCurrentInstitutionId();
    if (!this.institutionId) {
      this.toastService.showError('Institution not found. Please login again.');
      this.isLoadingDepts = false;
      return;
    }
    (this.form as any).institutionId = this.institutionId;
    this.loadDepartments();
    this.form.dueDate = this.form.dueDate || this.getTodayDate();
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
    const feeName = firstAiScalar(b, 'feeName', 'name', 'title');
    if (feeName !== null) this.form.feeName = String(feeName);
    const feeType = firstAiScalar(b, 'feeType');
    if (feeType !== null) {
      const ft = String(feeType).toUpperCase();
      if (this.feeTypes.some((x) => x.value === ft)) {
        this.form.feeType = ft as any;
      }
    }
    const amt = firstAiScalar(b, 'amount');
    if (amt !== null && !Number.isNaN(Number(amt))) this.form.amount = Number(amt);
    const due = firstAiScalar(b, 'dueDate');
    if (due !== null && /^\d{4}-\d{2}-\d{2}$/.test(String(due))) this.form.dueDate = String(due);
    const ay = firstAiScalar(b, 'academicYear');
    if (ay !== null && !Number.isNaN(Number(ay))) this.form.academicYear = Number(ay);
    const sem = firstAiScalar(b, 'semester');
    if (sem !== null) (this.form as any).semester = String(sem);
    const did = firstAiScalar(b, 'departmentId');
    if (did !== null && !Number.isNaN(Number(did))) this.form.departmentId = Number(did);
    const cid = firstAiScalar(b, 'classId');
    if (cid !== null && !Number.isNaN(Number(cid))) this.form.classId = Number(cid);
  }

  loadDepartments(): void {
    if (!this.institutionId) return;
    this.isLoadingDepts = true;
    this.departmentService.getAllByInstitutionId(this.institutionId).subscribe({
      next: (depts) => {
        this.departments = depts || [];
        this.isLoadingDepts = false;
        if (this.departments.length > 0 && !this.form.departmentId) {
          this.form.departmentId = this.departments[0].id;
          this.onDepartmentChange();
        }
      },
      error: () => {
        this.isLoadingDepts = false;
        this.departments = [];
      }
    });
  }

  onDepartmentChange(): void {
    const deptId = this.form.departmentId;
    this.form.classId = null;
    this.classes = [];
    if (!deptId) return;
    this.isLoadingClasses = true;
    this.classService.getAllByDepartmentId(deptId).subscribe({
      next: (cls) => {
        this.classes = cls || [];
        this.isLoadingClasses = false;
      },
      error: () => {
        this.isLoadingClasses = false;
        this.classes = [];
      }
    });
  }

  onSubmit(): void {
    if (!this.form.feeName?.trim()) {
      this.toastService.showError('Fee name is required');
      return;
    }
    if (!this.form.amount || this.form.amount <= 0) {
      this.toastService.showError('Amount must be greater than 0');
      return;
    }
    if (!this.form.departmentId) {
      this.toastService.showError('Please select a department');
      return;
    }
    if (!this.institutionId) {
      this.toastService.showError('Institution not found');
      return;
    }

    this.isSubmitting = true;
    const request: CreateFeeRequest = {
      institutionId: this.institutionId,
      departmentId: this.form.departmentId!,
      classId: this.form.classId || null,
      feeType: this.form.feeType!,
      feeName: this.form.feeName!.trim(),
      amount: Number(this.form.amount),
      dueDate: this.form.dueDate || null,
      academicYear: this.form.academicYear || new Date().getFullYear(),
      semester: this.form.semester || null,
      sendReminder: this.form.sendReminder !== false
    };

    this.studentFeesService.createFeeForDeptAndClass(request).subscribe({
      next: (res) => {
        this.isSubmitting = false;
        this.toastService.showSuccess(
          `Fees created for ${res.feesCreated} students. ${res.studentsNotified} notified.`
        );
        this.close();
        if (typeof this.bindingData?.onSuccess === 'function') {
          this.bindingData.onSuccess();
        }
      },
      error: (err) => {
        this.isSubmitting = false;
        this.toastService.showError(err?.message || 'Failed to create fees');
      }
    });
  }

  close(): void {
    this.templateRouter.close('create-fee');
  }

  formatCurrency(num: number): string {
    return new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 0 }).format(num);
  }
}
