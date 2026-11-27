import { Component, OnInit, OnDestroy, OnChanges, SimpleChanges, Input, Output, EventEmitter } from '@angular/core';
import { patchFormScalarsFromAiBinding } from '../../../utils/ai-binding-prefill';
import { AuthService, RegisterRequest } from '../../../services/auth.service';
import { DepartmentService, Department } from '../../../services/department.service';
import { TemplateRouterService } from '../../../services/template-router.service';
import { Subject } from 'rxjs';
import { takeUntil } from 'rxjs/operators';

@Component({
  selector: 'app-create-subuser-modal',
  templateUrl: './create-subuser-modal.component.html',
  styleUrls: ['./create-subuser-modal.component.scss']
})
export class CreateSubuserModalComponent implements OnInit, OnDestroy, OnChanges {
  @Input() institutionId?: number;
  @Input() isOpen: boolean = false;
  @Input() bindingData: any;
  @Output() close = new EventEmitter<void>();
  @Output() userCreated = new EventEmitter<any>();

  private destroy$ = new Subject<void>();

  userData: RegisterRequest = {
    username: '',
    email: '',
    password: '',
    firstName: '',
    lastName: '',
    roles: [],
    userType: 'STUDENT',
    institutionId: undefined,
    departmentId: undefined
  };

  confirmPassword = '';
  departments: Department[] = [];
  isLoading = false;
  errorMessage = '';
  showPassword = false;
  showConfirmPassword = false;

  constructor(
    private authService: AuthService,
    private departmentService: DepartmentService,
    private templateRouter: TemplateRouterService
  ) {}

  ngOnInit(): void {
    document.body.style.overflow = 'hidden';
    if (this.bindingData?.institutionId) {
      this.institutionId = this.bindingData.institutionId;
    }
    if (this.institutionId) {
      this.loadDepartments();
      this.userData.institutionId = this.institutionId;
    }
    this.applyAiBindingPrefill();
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['bindingData']) {
      this.applyAiBindingPrefill();
    }
  }

  private applyAiBindingPrefill(): void {
    patchFormScalarsFromAiBinding(this.bindingData, this.userData as any, [
      ['username', 'username'],
      ['email', 'email'],
      ['firstName', 'firstName'],
      ['lastName', 'lastName'],
      ['userType', 'userType'],
    ]);
    const did = this.bindingData?.departmentId;
    if (did != null && did !== '' && !Number.isNaN(Number(did))) {
      this.userData.departmentId = Number(did);
    }
  }

  ngOnDestroy(): void {
    document.body.style.overflow = '';
    this.destroy$.next();
    this.destroy$.complete();
  }

  onClose(): void {
    this.resetForm();
    this.close.emit();
    this.templateRouter.close();
  }

  loadDepartments(): void {
    if (!this.institutionId) return;

    this.departmentService.getAllByInstitutionId(this.institutionId)
      .pipe(takeUntil(this.destroy$))
      .subscribe({
        next: (depts) => {
          this.departments = depts;
        },
        error: (error) => {
          console.error('Error loading departments:', error);
        }
      });
  }

  onSubmit(): void {
    if (!this.validateForm()) {
      return;
    }

    this.isLoading = true;
    this.errorMessage = '';

    this.authService.register(this.userData).subscribe({
      next: (response) => {
        this.isLoading = false;
        this.userCreated.emit(response);
        this.resetForm();
        this.onClose();
      },
      error: (error) => {
        this.isLoading = false;
        this.errorMessage = error.message || 'Failed to create user. Please try again.';
      }
    });
  }

  validateForm(): boolean {
    if (!this.userData.username || 
        !this.userData.email || 
        !this.userData.password ||
        !this.userData.firstName ||
        !this.userData.lastName) {
      this.errorMessage = 'Please fill in all required fields';
      return false;
    }

    if (this.userData.password !== this.confirmPassword) {
      this.errorMessage = 'Passwords do not match';
      return false;
    }

    if (this.userData.password.length < 6) {
      this.errorMessage = 'Password must be at least 6 characters long';
      return false;
    }

    const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
    if (!emailRegex.test(this.userData.email)) {
      this.errorMessage = 'Please enter a valid email address';
      return false;
    }

    // Set roles based on user type
    if (this.userData.userType === 'TEACHER') {
      this.userData.roles = ['TEACHER'];
    } else if (this.userData.userType === 'STUDENT') {
      this.userData.roles = ['STUDENT'];
    } else if (this.userData.userType === 'ADMIN') {
      this.userData.roles = ['INSTITUTION_ADMIN'];
    }

    return true;
  }

  resetForm(): void {
    this.userData = {
      username: '',
      email: '',
      password: '',
      firstName: '',
      lastName: '',
      roles: [],
      userType: 'STUDENT',
      institutionId: this.institutionId,
      departmentId: undefined
    };
    this.confirmPassword = '';
    this.errorMessage = '';
    this.showPassword = false;
    this.showConfirmPassword = false;
  }

  togglePasswordVisibility(): void {
    this.showPassword = !this.showPassword;
  }

  toggleConfirmPasswordVisibility(): void {
    this.showConfirmPassword = !this.showConfirmPassword;
  }

  onUserTypeChange(): void {
    // Reset department when user type changes
    if (this.userData.userType === 'STUDENT') {
      // Students might not need department initially
    }
  }
}
