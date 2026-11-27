import { Component, OnInit, OnDestroy, OnChanges, SimpleChanges, Input, HostListener } from '@angular/core';
import { firstAiScalar, patchFormScalarsFromAiBinding } from '../../../utils/ai-binding-prefill';
import { TemplateRouterService } from '../../../services/template-router.service';
import { StudentService, StudentRequest } from '../../../services/student.service';
import { StudentEnrollmentService } from '../../../services/student-enrollment.service';
import { ToastService } from '../../../services/toast.service';
import { DepartmentService, Department } from '../../../services/department.service';
import { ClassService, ClassInfo } from '../../../services/class.service';
import { AuthService } from '../../../services/auth.service';

interface StepStatus {
  completed: boolean;
  pending: boolean;
  current: boolean;
}

interface EducationRecord {
  id?: number;
  educationType: string;
  boardUniversity: string;
  institutionName: string;
  passingYear?: number;
  percentage?: number;
  cgpa?: number;
  marksObtained?: number;
  totalMarks?: number;
  rollNumber?: string;
  certificateNumber?: string;
  subjects?: string;
  remarks?: string;
}

interface DocumentRecord {
  id?: number;
  documentType: string;
  documentName: string;
  file?: File;
  filePath?: string;
  remarks?: string;
  expiryDate?: string;
}

interface FeesRecord {
  id?: number;
  feeType: string;
  feeName: string;
  amount: number;
  discountAmount?: number;
  discountPercentage?: number;
  finalAmount: number;
  paymentStatus: string;
  paidAmount?: number;
  dueAmount?: number;
  dueDate?: string;
  paymentDate?: string;
  paymentMode?: string; // CASH, CHEQUE, ONLINE, UPI, CARD, BANK_TRANSFER
  transactionId?: string;
  receiptNumber?: string;
  academicYear?: number;
  semester?: string;
  remarks?: string;
}

@Component({
  selector: 'app-enroll-student-modal',
  templateUrl: './enroll-student-modal.component.html',
  styleUrls: ['./enroll-student-modal.component.scss']
})
export class EnrollStudentModalComponent implements OnInit, OnDestroy, OnChanges {
  @Input() bindingData: any;
  /** When true, hides the close button (e.g. when embedded in a panel that already has one) */
  @Input() hideCloseButton = false;

  // Multi-step form state
  currentStep: number = 1;
  totalSteps: number = 4;
  steps: StepStatus[] = [
    { completed: false, pending: false, current: true },  // Step 1: Personal Details + Aadhar
    { completed: false, pending: true, current: false },   // Step 2: Education Details
    { completed: false, pending: true, current: false },   // Step 3: Documents
    { completed: false, pending: true, current: false }    // Step 4: Fees
  ];

  // Form data
  personalDetails: any = {
    institutionId: null,
    departmentId: null,
    classId: null,
    studentId: '',
    firstName: '',
    lastName: '',
    middleName: '',
    email: '',
    phoneNumber: '',
    dateOfBirth: '',
    gender: '',
    address: '',
    city: '',
    state: '',
    pincode: '',
    fatherName: '',
    motherName: '',
    fatherPhone: '',
    bloodGroup: '',
    status: 'ACTIVE',
    // Aadhar Details
    aadharNumber: '',
    aadharName: '',
    aadharDateOfBirth: '',
    aadharAddress: ''
  };

  educationDetails: EducationRecord[] = [];
  newEducation: EducationRecord = this.getEmptyEducation();
  editingEducationIndex: number | null = null;
  documentDetails: DocumentRecord[] = [];
  feesDetails: FeesRecord[] = [];

  // UI State
  isLoading = false;
  departments: Department[] = [];
  classes: ClassInfo[] = [];
  isLoadingDepartments = false;
  isLoadingClasses = false;

  // Education types
  educationTypes = ['TENTH', 'TWELFTH', 'GRADUATION', 'POST_GRADUATION', 'DIPLOMA', 'CERTIFICATE', 'OTHER'];

  // Document types
  documentTypes = [
    'AADHAR', 'TENTH_MARKSHEET', 'TWELFTH_MARKSHEET', 'GRADUATION_CERTIFICATE',
    'GRADUATION_MARKSHEET', 'PHOTO', 'SIGNATURE', 'CASTE_CERTIFICATE',
    'INCOME_CERTIFICATE', 'MEDICAL_CERTIFICATE', 'TRANSFER_CERTIFICATE', 'OTHER'
  ];

  // Fee types
  feeTypes = ['ADMISSION', 'TUITION', 'EXAM', 'LIBRARY', 'LAB', 'HOSTEL', 'TRANSPORT', 'OTHER'];
  paymentStatuses = ['PENDING', 'PARTIAL', 'PAID'];
  paymentModes = ['CASH', 'CHEQUE', 'ONLINE', 'UPI', 'CARD', 'BANK_TRANSFER'];
  
  // Stage save tracking
  canProceedToNext: boolean = false;
  isSavingStage: boolean = false;

  isEditMode = false;
  studentId: number | null = null;
  institutionId: number | null = null;
  registrationComplete = false;
  currentYear: number = new Date().getFullYear();
  maxYear: number = new Date().getFullYear() + 5;

  constructor(
    private templateRouter: TemplateRouterService,
    private studentService: StudentService,
    private enrollmentService: StudentEnrollmentService,
    private toastService: ToastService,
    private departmentService: DepartmentService,
    private classService: ClassService,
    private authService: AuthService
  ) { }

  ngOnInit(): void {
    document.body.style.overflow = 'hidden';

    this.institutionId = this.authService.getCurrentInstitutionId();

    if (this.bindingData?.institutionId) {
      this.institutionId = this.bindingData.institutionId;
    } else if (this.bindingData?.student?.institutionId) {
      this.institutionId = this.bindingData.student.institutionId;
    }

    if (!this.institutionId) {
      console.error('No institution ID available');
      return;
    }

    this.personalDetails.institutionId = this.institutionId;
    this.loadDepartments();
    this.loadClasses();

    if (this.bindingData?.student) {
      this.isEditMode = true;
      this.studentId = this.bindingData.student.id;
      this.loadStudentData(this.bindingData.student);
      // Load enrollment progress to resume from correct stage
      this.loadEnrollmentProgress();
    } else if (this.bindingData?.studentId) {
      // Resume enrollment from student ID
      this.studentId = this.bindingData.studentId;
      this.isEditMode = true;
      this.loadEnrollmentProgress();
    } else {
      this.applyAiPersonalScalarsFromBinding();
    }
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['bindingData'] && !this.isEditMode) {
      this.applyAiPersonalScalarsFromBinding();
      this.tryApplyAiDepartmentMatch();
      this.tryApplyAiClassMatch();
    }
  }

  private applyAiPersonalScalarsFromBinding(): void {
    const b = this.bindingData;
    if (!b || typeof b !== 'object' || this.isEditMode) return;
    patchFormScalarsFromAiBinding(b, this.personalDetails, [
      ['firstName', 'firstName'],
      ['lastName', 'lastName'],
      ['middleName', 'middleName'],
      ['email', 'email'],
      ['phoneNumber', 'phoneNumber'],
      ['dateOfBirth', 'dateOfBirth'],
      ['gender', 'gender'],
      ['address', 'address'],
      ['city', 'city'],
      ['state', 'state'],
      ['pincode', 'pincode'],
      ['fatherName', 'fatherName'],
      ['motherName', 'motherName'],
      ['fatherPhone', 'fatherPhone'],
      ['bloodGroup', 'bloodGroup'],
      ['status', 'status'],
    ]);
  }

  private tryApplyAiDepartmentMatch(): void {
    const b = this.bindingData;
    if (!b || this.isEditMode || !this.departments?.length) return;
    if (this.personalDetails.departmentId) return;
    const hint = firstAiScalar(b, 'department', 'departmentCode', 'departmentName');
    if (hint === null) return;
    const h = String(hint).toLowerCase();
    const d = this.departments.find(
      (x) =>
        (x.name || '').toLowerCase() === h ||
        (x.departmentCode || '').toLowerCase() === h ||
        (x.name || '').toLowerCase().includes(h) ||
        (x.departmentCode || '').toLowerCase().includes(h)
    );
    if (d) {
      this.personalDetails.departmentId = d.id;
      this.loadClasses(d.id);
    }
  }

  private tryApplyAiClassMatch(): void {
    const b = this.bindingData;
    if (!b || this.isEditMode || !this.classes?.length) return;
    if (this.personalDetails.classId) return;
    const hint = firstAiScalar(b, 'classInfo', 'className', 'class');
    if (hint === null) return;
    const h = String(hint).toLowerCase();
    const c = this.classes.find(
      (x) =>
        `${x.className || ''} ${x.section || ''}`.toLowerCase().includes(h) ||
        (x.className || '').toLowerCase().includes(h)
    );
    if (c) {
      this.personalDetails.classId = c.id;
    }
  }

  ngOnDestroy(): void {
    document.body.style.overflow = '';
  }

  @HostListener('wheel', ['$event'])
  @HostListener('touchmove', ['$event'])
  preventScroll(event: Event): void {
    const target = event.target as HTMLElement;
    const modalContent = target.closest('.modal-content');
    const modalBody = target.closest('.modal-body');

    if (!modalContent && !modalBody) {
      event.preventDefault();
    }
  }

  loadDepartments(): void {
    if (!this.institutionId) return;

    this.isLoadingDepartments = true;
    this.departmentService.getAllByInstitutionId(this.institutionId).subscribe({
      next: (departments) => {
        this.departments = departments;
        this.isLoadingDepartments = false;
        this.tryApplyAiDepartmentMatch();
      },
      error: (error) => {
        console.error('Error loading departments:', error);
        this.isLoadingDepartments = false;
      }
    });
  }

  loadClasses(departmentId?: number): void {
    if (!this.institutionId) return;

    this.isLoadingClasses = true;
    const observable = departmentId
      ? this.classService.getAllByDepartmentId(departmentId)
      : this.classService.getAllByInstitutionId(this.institutionId);

    observable.subscribe({
      next: (classes) => {
        this.classes = classes;
        this.isLoadingClasses = false;
        this.tryApplyAiClassMatch();
      },
      error: (error) => {
        console.error('Error loading classes:', error);
        this.isLoadingClasses = false;
      }
    });
  }

  onDepartmentChange(departmentId: number): void {
    this.personalDetails.departmentId = departmentId;
    this.personalDetails.classId = null;
    if (departmentId) {
      this.loadClasses(departmentId);
    } else {
      this.loadClasses();
    }
  }

  loadStudentData(student: any): void {
    this.personalDetails = {
      institutionId: student.institutionId || this.institutionId,
      departmentId: student.departmentId,
      classId: student.classId,
      studentId: student.studentId || '',
      firstName: student.firstName || '',
      lastName: student.lastName || '',
      middleName: student.middleName || '',
      email: student.email || '',
      phoneNumber: student.phoneNumber || '',
      dateOfBirth: student.dateOfBirth || '',
      gender: student.gender || '',
      address: student.address || '',
      city: student.city || '',
      state: student.state || '',
      pincode: student.pincode || '',
      fatherName: student.fatherName || '',
      motherName: student.motherName || '',
      fatherPhone: student.fatherPhone || '',
      bloodGroup: student.bloodGroup || '',
      status: student.status || 'ACTIVE',
      aadharNumber: student.aadharNumber || '',
      aadharName: student.aadharName || '',
      aadharDateOfBirth: student.aadharDateOfBirth || '',
      aadharAddress: student.aadharAddress || ''
    };

    // Load education, documents, fees if available
    if (student.educations) {
      this.educationDetails = student.educations;
      this.steps[1].completed = true;
    }
    if (student.documents) {
      this.documentDetails = student.documents;
      this.steps[2].completed = true;
    }
    if (student.fees) {
      this.feesDetails = student.fees;
      this.steps[3].completed = true;
    }
  }

  // Step Navigation
  goToStep(step: number): void {
    if (step < 1 || step > this.totalSteps) return;

    // Can only go to next step if current step is valid
    if (step > this.currentStep && !this.isStepValid(this.currentStep)) {
      this.toastService.showError('Please complete the current step before proceeding.');
      return;
    }

    this.steps[this.currentStep - 1].current = false;
    this.currentStep = step;
    this.steps[step - 1].current = true;
  }

  // Save current step (called by Save button)
  saveCurrentStep(): void {
    if (!this.isStepValid(this.currentStep)) {
      this.toastService.showError('Please fill in all required fields.');
      return;
    }

    if (this.currentStep === 2) {
      this.saveAcademicDetails();
    } else if (this.currentStep === 3) {
      this.saveDocumentDetails();
    } else if (this.currentStep === 4) {
      this.saveFeesDetails();
    }
  }

  moveToNextStep(): void {
    if (this.currentStep < this.totalSteps) {
      this.steps[this.currentStep - 1].completed = true;
      this.steps[this.currentStep - 1].current = false;
      this.currentStep++;
      this.steps[this.currentStep - 1].current = true;
      this.steps[this.currentStep - 1].pending = false;
      this.canProceedToNext = false;
    }
  }

  previousStep(): void {
    if (this.currentStep > 1) {
      this.steps[this.currentStep - 1].current = false;
      this.currentStep--;
      this.steps[this.currentStep - 1].current = true;
    }
  }

  isStepValid(step: number): boolean {
    switch (step) {
      case 1:
        return !!(
          this.personalDetails.firstName &&
          this.personalDetails.lastName &&
          this.personalDetails.dateOfBirth &&
          this.personalDetails.gender &&
          this.personalDetails.address &&
          this.personalDetails.fatherName &&
          this.personalDetails.bloodGroup &&
          this.personalDetails.departmentId &&
          this.personalDetails.classId &&
          this.personalDetails.aadharNumber &&
          this.personalDetails.aadharNumber.length === 12
        );
      case 2:
        // Education details are optional. Ignore empty rows.
        // If a row has partial data, it must be complete.
        return this.educationDetails.every(edu => {
          const hasData = edu.educationType || edu.boardUniversity || edu.institutionName;
          if (!hasData) return true; // Ignore empty row
          return !!(edu.educationType && edu.boardUniversity && edu.institutionName);
        });
      case 3:
        // Documents are optional
        return true;
      case 4:
        // Fees are optional
        return true;
      default:
        return false;
    }
  }

  // Education Management - one form at top, records below with Edit/Delete
  private getEmptyEducation(): EducationRecord {
    return {
      educationType: '',
      boardUniversity: '',
      institutionName: '',
      passingYear: undefined,
      percentage: undefined,
      cgpa: undefined,
      marksObtained: undefined,
      totalMarks: undefined,
      rollNumber: '',
      certificateNumber: '',
      subjects: '',
      remarks: ''
    };
  }

  saveAddEducation(): void {
    const e = this.newEducation;
    if (!e.educationType || !e.boardUniversity || !e.institutionName) {
      this.toastService.showError('Education Type, Board/University, and Institution Name are required.');
      return;
    }
    if (this.editingEducationIndex !== null) {
      this.educationDetails[this.editingEducationIndex] = { ...e };
      this.editingEducationIndex = null;
      this.toastService.showSuccess('Education record updated.');
    } else {
      this.educationDetails.push({ ...e });
      this.toastService.showSuccess('Education record added.');
    }
    this.newEducation = this.getEmptyEducation();
  }

  editEducation(index: number): void {
    this.newEducation = { ...this.educationDetails[index] };
    this.editingEducationIndex = index;
  }

  cancelEditEducation(): void {
    this.newEducation = this.getEmptyEducation();
    this.editingEducationIndex = null;
  }

  removeEducation(index: number): void {
    this.educationDetails.splice(index, 1);
    if (this.editingEducationIndex === index) {
      this.cancelEditEducation();
    } else if (this.editingEducationIndex !== null && this.editingEducationIndex > index) {
      this.editingEducationIndex--;
    }
  }

  getEducationSummary(edu: EducationRecord): string {
    const parts: string[] = [];
    if (edu.educationType) parts.push(this.formatEnumValue(edu.educationType));
    if (edu.boardUniversity) parts.push(edu.boardUniversity);
    if (edu.institutionName) parts.push(edu.institutionName);
    if (edu.passingYear) parts.push(String(edu.passingYear));
    if (edu.percentage != null) parts.push(edu.percentage + '%');
    return parts.length > 0 ? parts.join(' • ') : 'Education record';
  }

  getEducationTypeBadgeClass(eduType: string): string {
    const map: { [key: string]: string } = {
      TENTH: 'badge-tenth',
      TWELFTH: 'badge-twelfth',
      GRADUATION: 'badge-graduation',
      POST_GRADUATION: 'badge-postgrad',
      DIPLOMA: 'badge-diploma',
      CERTIFICATE: 'badge-certificate',
      OTHER: 'badge-other'
    };
    return map[eduType] || 'badge-other';
  }

  getDocumentTypeBadgeClass(docType: string): string {
    const map: { [key: string]: string } = {
      AADHAR: 'badge-aadhar',
      TENTH_MARKSHEET: 'badge-tenth',
      TWELFTH_MARKSHEET: 'badge-twelfth',
      GRADUATION_CERTIFICATE: 'badge-graduation',
      GRADUATION_MARKSHEET: 'badge-graduation',
      PHOTO: 'badge-photo',
      SIGNATURE: 'badge-signature',
      CASTE_CERTIFICATE: 'badge-caste',
      INCOME_CERTIFICATE: 'badge-income',
      MEDICAL_CERTIFICATE: 'badge-medical',
      TRANSFER_CERTIFICATE: 'badge-transfer',
      OTHER: 'badge-other'
    };
    return map[docType] || 'badge-other';
  }

  getEducationScoreDisplay(edu: EducationRecord): string {
    if (edu.percentage != null && edu.percentage !== undefined) return edu.percentage + '%';
    if (edu.cgpa != null && edu.cgpa !== undefined) return edu.cgpa + ' CGPA';
    if (edu.marksObtained != null && edu.totalMarks != null) return edu.marksObtained + '/' + edu.totalMarks;
    return '';
  }

  // Document Management
  addDocument(): void {
    this.documentDetails.push({
      documentType: '',
      documentName: '',
      file: undefined,
      remarks: ''
    });
  }

  removeDocument(index: number): void {
    this.documentDetails.splice(index, 1);
  }

  onFileSelected(event: any, index: number): void {
    const file = event.target.files[0];
    if (file) {
      this.documentDetails[index].file = file;
      this.documentDetails[index].documentName = file.name;
    }
  }

  // Fees Management
  addFee(): void {
    this.feesDetails.push({
      feeType: '',
      feeName: '',
      amount: 0,
      discountAmount: 0,
      discountPercentage: 0,
      finalAmount: 0,
      paymentStatus: 'PENDING',
      paidAmount: 0,
      paymentMode: '',
      academicYear: new Date().getFullYear(),
      semester: '',
      remarks: ''
    });
  }

  removeFee(index: number): void {
    this.feesDetails.splice(index, 1);
  }

  calculateFinalAmount(index: number): void {
    const fee = this.feesDetails[index];
    if (fee.amount) {
      let discount = 0;
      if (fee.discountAmount) {
        discount = fee.discountAmount;
      } else if (fee.discountPercentage) {
        discount = (fee.amount * fee.discountPercentage) / 100;
      }
      fee.finalAmount = fee.amount - discount;
      
      // Calculate due amount
      const paid = fee.paidAmount || 0;
      fee.dueAmount = fee.finalAmount - paid;
    } else {
      fee.finalAmount = fee.amount || 0;
      fee.dueAmount = fee.finalAmount;
    }
  }

  // Submit - Save Personal Details (Step 1)
  onSubmit(): void {
    if (!this.isStepValid(1)) {
      this.toastService.showError('Please complete all required fields in Step 1.');
      return;
    }

    this.isLoading = true;

    const studentRequest: StudentRequest = {
      institutionId: this.personalDetails.institutionId,
      departmentId: this.personalDetails.departmentId ? Number(this.personalDetails.departmentId) : undefined,
      classId: this.personalDetails.classId ? Number(this.personalDetails.classId) : undefined,
      studentId: this.personalDetails.studentId,
      firstName: this.personalDetails.firstName,
      lastName: this.personalDetails.lastName,
      middleName: this.personalDetails.middleName,
      email: this.personalDetails.email,
      phoneNumber: this.personalDetails.phoneNumber,
      dateOfBirth: this.personalDetails.dateOfBirth,
      gender: this.personalDetails.gender,
      address: this.personalDetails.address,
      city: this.personalDetails.city,
      state: this.personalDetails.state,
      pincode: this.personalDetails.pincode,
      fatherName: this.personalDetails.fatherName,
      motherName: this.personalDetails.motherName,
      fatherPhone: this.personalDetails.fatherPhone,
      bloodGroup: this.personalDetails.bloodGroup,
      status: this.personalDetails.status || 'ACTIVE',
      aadharNumber: this.personalDetails.aadharNumber,
      aadharName: this.personalDetails.aadharName,
      aadharDateOfBirth: this.personalDetails.aadharDateOfBirth,
      aadharAddress: this.personalDetails.aadharAddress
    };

    if (this.isEditMode && this.studentId) {
      this.studentService.update(this.studentId, studentRequest).subscribe({
        next: (response) => {
          this.isLoading = false;
          this.toastService.showSuccess('Personal details updated successfully!');
          this.registrationComplete = true;
          this.steps[0].completed = true;
          this.canProceedToNext = true;
        },
        error: (error) => {
          this.isLoading = false;
          const errorMessage = error.error?.msg || error.message || 'Failed to update student.';
          this.toastService.showError(errorMessage);
        }
      });
    } else {
      this.studentService.create(studentRequest).subscribe({
        next: (response) => {
          this.isLoading = false;
          this.toastService.showSuccess('Student registered successfully! You can complete other details now.');
          this.registrationComplete = true;
          this.steps[0].completed = true;
          this.studentId = response.id;
          this.canProceedToNext = true;
        },
        error: (error) => {
          this.isLoading = false;
          const errorMessage = error.error?.msg || error.message || 'Failed to register student.';
          this.toastService.showError(errorMessage);
        }
      });
    }
  }

  // Save Academic Details (Step 2)
  saveAcademicDetails(): void {
    if (!this.studentId) {
      this.toastService.showError('Student ID is required. Please complete Step 1 first.');
      return;
    }

    // Filter out empty education records
    const validEducationDetails = this.educationDetails.filter(edu => 
      edu.educationType && edu.boardUniversity && edu.institutionName
    );

    if (validEducationDetails.length === 0 && this.educationDetails.length > 0) {
      this.toastService.showError('Please complete at least one education record or remove empty records.');
      return;
    }

    this.isSavingStage = true;
    this.enrollmentService.saveAcademicDetails(this.studentId, validEducationDetails).subscribe({
      next: (response) => {
        this.isSavingStage = false;
        this.steps[1].completed = true;
        this.canProceedToNext = true;
        this.toastService.showSuccess('Academic details saved successfully!');
        // Don't move to next step automatically - user clicks Next button
      },
      error: (error) => {
        this.isSavingStage = false;
        const errorMessage = error.error?.msg || error.message || 'Failed to save academic details.';
        this.toastService.showError(errorMessage);
      }
    });
  }

  // Save Document Details (Step 3)
  saveDocumentDetails(): void {
    if (!this.studentId) {
      this.toastService.showError('Student ID is required.');
      return;
    }

    // Filter documents with file paths (uploaded files)
    const validDocuments = this.documentDetails.filter(doc => 
      doc.filePath || (doc.documentType && doc.documentName)
    );

    // TODO: Upload files first, then save document details
    // For now, we'll save document metadata (file upload should be handled separately)
    const documentDetailsToSave = validDocuments.map(doc => ({
      documentType: doc.documentType,
      documentName: doc.documentName,
      filePath: doc.filePath || '', // Should be set after file upload
      fileSize: doc.file?.size,
      mimeType: doc.file?.type,
      originalFileName: doc.file?.name,
      remarks: doc.remarks,
      expiryDate: doc.expiryDate
    }));

    this.isSavingStage = true;
    this.enrollmentService.saveDocumentDetails(this.studentId, documentDetailsToSave).subscribe({
      next: (response) => {
        this.isSavingStage = false;
        this.steps[2].completed = true;
        this.canProceedToNext = true;
        this.toastService.showSuccess('Document details saved successfully!');
        // Don't move to next step automatically - user clicks Next button
      },
      error: (error) => {
        this.isSavingStage = false;
        const errorMessage = error.error?.msg || error.message || 'Failed to save document details.';
        this.toastService.showError(errorMessage);
      }
    });
  }

  // Save Fees Details (Step 4)
  saveFeesDetails(): void {
    if (!this.studentId) {
      this.toastService.showError('Student ID is required.');
      return;
    }

    // Filter out empty fee records
    const validFeesDetails = this.feesDetails.filter(fee => 
      fee.feeType && fee.feeName && fee.amount && fee.finalAmount
    );

    if (validFeesDetails.length === 0 && this.feesDetails.length > 0) {
      this.toastService.showError('Please complete at least one fee record or remove empty records.');
      return;
    }

    const feesDetailsToSave = validFeesDetails.map(fee => ({
      feeType: fee.feeType,
      feeName: fee.feeName,
      amount: fee.amount,
      discountAmount: fee.discountAmount || 0,
      discountPercentage: fee.discountPercentage,
      finalAmount: fee.finalAmount,
      paymentStatus: fee.paymentStatus || 'PENDING',
      paidAmount: fee.paidAmount || 0,
      dueAmount: fee.dueAmount,
      dueDate: fee.dueDate,
      paymentDate: fee.paymentDate,
      paymentMode: fee.paymentMode, // Payment mode included
      transactionId: fee.transactionId,
      receiptNumber: fee.receiptNumber,
      academicYear: fee.academicYear,
      semester: fee.semester,
      remarks: fee.remarks,
      isRefundable: false
    }));

    this.isSavingStage = true;
    this.enrollmentService.saveFeesDetails(this.studentId, feesDetailsToSave).subscribe({
      next: (response) => {
        this.isSavingStage = false;
        this.steps[3].completed = true;
        this.canProceedToNext = true;
        this.toastService.showSuccess('Fees details saved successfully!');
        // Don't move to next step or complete automatically - user clicks Complete Enrollment button
      },
      error: (error) => {
        this.isSavingStage = false;
        const errorMessage = error.error?.msg || error.message || 'Failed to save fees details.';
        this.toastService.showError(errorMessage);
      }
    });
  }

  // Complete Enrollment
  completeEnrollment(): void {
    if (!this.studentId) return;

    this.enrollmentService.completeEnrollment(this.studentId).subscribe({
      next: (response) => {
        this.toastService.showSuccess('Enrollment completed successfully!');
        setTimeout(() => this.close(), 2000);
      },
      error: (error) => {
        const errorMessage = error.error?.msg || error.message || 'Failed to complete enrollment.';
        this.toastService.showError(errorMessage);
      }
    });
  }

  // Load Enrollment Progress
  loadEnrollmentProgress(): void {
    if (!this.studentId) return;

    this.enrollmentService.getEnrollmentProgress(this.studentId).subscribe({
      next: (response) => {
        // Update step completion status
        if (response.personalDetailsComplete) {
          this.steps[0].completed = true;
        }
        if (response.educationDetailsComplete) {
          this.steps[1].completed = true;
          if (response.educationDetails) {
            this.educationDetails = response.educationDetails;
          }
        }
        if (response.documentDetailsComplete) {
          this.steps[2].completed = true;
          if (response.documentDetails) {
            this.documentDetails = response.documentDetails.map(doc => ({
              id: doc.id,
              documentType: doc.documentType,
              documentName: doc.documentName,
              filePath: doc.filePath,
              remarks: doc.remarks,
              expiryDate: doc.expiryDate
            }));
          }
        }
        if (response.feesDetailsComplete) {
          this.steps[3].completed = true;
          if (response.feesDetails) {
            this.feesDetails = response.feesDetails.map(fee => ({
              id: fee.id,
              feeType: fee.feeType,
              feeName: fee.feeName,
              amount: fee.amount,
              discountAmount: fee.discountAmount,
              discountPercentage: fee.discountPercentage,
              finalAmount: fee.finalAmount,
              paymentStatus: fee.paymentStatus || 'PENDING',
              paidAmount: fee.paidAmount,
              dueAmount: fee.dueAmount,
              dueDate: fee.dueDate,
              paymentDate: fee.paymentDate,
              paymentMode: fee.paymentMode, // Payment mode
              transactionId: fee.transactionId,
              receiptNumber: fee.receiptNumber,
              academicYear: fee.academicYear,
              semester: fee.semester,
              remarks: fee.remarks
            }));
          }
        }

        // Navigate to next incomplete stage
        const studentId = this.studentId;
        if (studentId) {
          this.enrollmentService.getNextIncompleteStage(studentId).subscribe({
            next: (nextStage) => {
              switch(nextStage) {
                case 'ACADEMIC_DETAILS':
                  this.currentStep = 2;
                  break;
                case 'DOCUMENT_DETAILS':
                  this.currentStep = 3;
                  break;
                case 'FEES_DETAILS':
                  this.currentStep = 4;
                  break;
                case 'COMPLETED':
                  this.toastService.showSuccess('Enrollment is already completed.');
                  break;
              }
              // Update step indicators
              this.updateStepIndicators();
            },
            error: (error) => {
              console.error('Error getting next incomplete stage:', error);
            }
          });
        }
      },
      error: (error) => {
        console.error('Error loading enrollment progress:', error);
      }
    });
  }

  private updateStepIndicators(): void {
    this.steps.forEach((step, index) => {
      step.current = index + 1 === this.currentStep;
      step.pending = index + 1 > this.currentStep && !step.completed;
    });
  }

  close(): void {
    this.templateRouter.close('enroll-student');
  }

  formatEnumValue(value: string): string {
    return value.replace(/_/g, ' ').replace(/\b\w/g, (l) => l.toUpperCase());
  }

  getStepTitle(step: number): string {
    const titles = ['Personal Details', 'Education Details', 'Documents', 'Fees'];
    return titles[step - 1] || '';
  }

  getFieldIcon(fieldName: string): string {
    const icons: { [key: string]: string } = {
      firstName: 'badge',
      middleName: 'badge',
      lastName: 'badge',
      dateOfBirth: 'calendar_today',
      gender: 'wc',
      bloodGroup: 'bloodtype',
      email: 'email',
      phoneNumber: 'phone',
      address: 'home',
      city: 'location_city',
      state: 'map',
      pincode: 'markunread_mailbox',
      fatherName: 'person',
      motherName: 'person',
      fatherPhone: 'phone',
      departmentId: 'business',
      classId: 'class',
      aadharNumber: 'badge',
      aadharName: 'badge',
      aadharDateOfBirth: 'calendar_today',
      aadharAddress: 'home',
      status: 'check_circle',
      // Education fields
      educationType: 'school',
      boardUniversity: 'account_balance',
      institutionName: 'business',
      passingYear: 'calendar_today',
      percentage: 'percent',
      cgpa: 'calculate',
      marksObtained: 'edit_note',
      totalMarks: 'summarize',
      rollNumber: 'badge',
      certificateNumber: 'verified',
      subjects: 'menu_book',
      remarks: 'note'
    };
    return icons[fieldName] || 'info';
  }

  getProgressWidth(): number {
    // Calculate based on completed steps
    const completedCount = this.steps.filter(step => step.completed).length;
    return (completedCount / this.totalSteps) * 100;
  }
}
