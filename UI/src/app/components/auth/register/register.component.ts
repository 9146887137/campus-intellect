import { Component, OnInit } from '@angular/core';
import { Router } from '@angular/router';
import { AuthService, RegisterRequest } from '../../../services/auth.service';
import { InstitutionService, InstitutionRegistrationRequest } from '../../../services/institution.service';

@Component({
  selector: 'app-register',
  templateUrl: './register.component.html',
  styleUrls: ['./register.component.scss']
})
export class RegisterComponent implements OnInit {
  registrationType: 'superAdmin' | 'regular' = 'superAdmin';
  
  // Super Admin Registration Data
  institutionData: InstitutionRegistrationRequest = {
    institutionName: '',
    institutionType: 'COLLEGE',
    address: '',
    city: '',
    state: '',
    country: '',
    pincode: '',
    institutionEmail: '',
    phoneNumber: '',
    website: '',
    principalName: '',
    principalEmail: '',
    principalPhone: '',
    description: '',
    status: 'ACTIVE',
    superAdminUsername: '',
    superAdminEmail: '',
    superAdminPassword: '',
    superAdminFirstName: '',
    superAdminLastName: ''
  };

  // Regular User Registration Data
  userData: RegisterRequest = {
    username: '',
    email: '',
    password: '',
    firstName: '',
    lastName: '',
    roles: [],
    userType: 'STUDENT',
    institutionId: undefined,
    dateOfBirth: '',
    gender: '',
    address: '',
    fatherName: '',
    bloodGroup: ''
  };

  institutions: { id: number; name: string }[] = [];
  isLoadingInstitutions = false;
  
  confirmPassword = '';
  isLoading = false;
  errorMessage = '';
  showPassword = false;
  showConfirmPassword = false;
  showInstitutionPassword = false;

  constructor(
    private authService: AuthService,
    private institutionService: InstitutionService,
    private router: Router
  ) {}

  ngOnInit(): void {
    if (this.authService.isAuthenticated()) {
      this.router.navigate(['/dashboard']);
    }
    this.loadInstitutions();
  }

  loadInstitutions(): void {
    this.isLoadingInstitutions = true;
    this.institutionService.listForRegistration().subscribe({
      next: (list) => {
        this.institutions = list || [];
        this.isLoadingInstitutions = false;
      },
      error: () => {
        this.institutions = [];
        this.isLoadingInstitutions = false;
      }
    });
  }

  onSubmit(): void {
    if (this.registrationType === 'superAdmin') {
      this.registerSuperAdmin();
    } else {
      this.registerRegularUser();
    }
  }

  registerSuperAdmin(): void {
    if (!this.validateSuperAdminForm()) {
      return;
    }

    this.isLoading = true;
    this.errorMessage = '';

    this.institutionService.registerInstitutionWithSuperAdmin(this.institutionData).subscribe({
      next: (response) => {
        this.isLoading = false;
        // Auto-login after successful registration
        this.authService.login({
          username: this.institutionData.superAdminUsername,
          password: this.institutionData.superAdminPassword
        }).subscribe({
          next: () => {
            this.router.navigate(['/dashboard']);
          },
          error: () => {
            this.router.navigate(['/login']);
          }
        });
      },
      error: (error) => {
        this.isLoading = false;
        this.errorMessage = error.message || 'Registration failed. Please try again.';
      }
    });
  }

  registerRegularUser(): void {
    if (!this.validateRegularUserForm()) {
      return;
    }

    this.isLoading = true;
    this.errorMessage = '';

    const payload: RegisterRequest = {
      username: this.userData.username,
      email: this.userData.email,
      password: this.userData.password,
      firstName: this.userData.firstName,
      lastName: this.userData.lastName,
      roles: this.userData.roles || [],
      userType: this.userData.userType,
      institutionId: this.userData.userType === 'STUDENT' ? this.userData.institutionId : undefined,
      departmentId: this.userData.departmentId
    };
    if (this.userData.userType === 'STUDENT') {
      payload.dateOfBirth = (this.userData.dateOfBirth as string)?.split('T')[0];
      payload.gender = this.userData.gender;
      payload.address = this.userData.address;
      payload.fatherName = this.userData.fatherName;
      payload.bloodGroup = this.userData.bloodGroup;
    }

    this.authService.register(payload).subscribe({
      next: (response) => {
        this.isLoading = false;
        this.router.navigate(['/login']);
      },
      error: (error) => {
        this.isLoading = false;
        this.errorMessage = error.message || 'Registration failed. Please try again.';
      }
    });
  }

  validateSuperAdminForm(): boolean {
    if (!this.institutionData.institutionName || 
        !this.institutionData.address ||
        !this.institutionData.institutionEmail ||
        !this.institutionData.phoneNumber ||
        !this.institutionData.superAdminUsername ||
        !this.institutionData.superAdminEmail ||
        !this.institutionData.superAdminPassword ||
        !this.institutionData.superAdminFirstName ||
        !this.institutionData.superAdminLastName) {
      this.errorMessage = 'Please fill in all required fields';
      return false;
    }

    if (this.institutionData.superAdminPassword.length < 6) {
      this.errorMessage = 'Password must be at least 6 characters long';
      return false;
    }

    const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
    if (!emailRegex.test(this.institutionData.institutionEmail)) {
      this.errorMessage = 'Please enter a valid institution email address';
      return false;
    }

    if (!emailRegex.test(this.institutionData.superAdminEmail)) {
      this.errorMessage = 'Please enter a valid super admin email address';
      return false;
    }

    return true;
  }

  validateRegularUserForm(): boolean {
    if (!this.userData.username || !this.userData.email || !this.userData.password) {
      this.errorMessage = 'Please fill in all required fields';
      return false;
    }

    if (this.userData.userType === 'STUDENT') {
      if (!this.userData.institutionId) {
        this.errorMessage = 'Please select your institution.';
        return false;
      }
      if (!this.userData.dateOfBirth || !this.userData.gender || !this.userData.address || !this.userData.fatherName || !this.userData.bloodGroup) {
        this.errorMessage = 'Student registration requires: date of birth, address, father\'s name, gender, and blood group.';
        return false;
      }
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

    return true;
  }

  togglePasswordVisibility(): void {
    this.showPassword = !this.showPassword;
  }

  toggleConfirmPasswordVisibility(): void {
    this.showConfirmPassword = !this.showConfirmPassword;
  }

  toggleInstitutionPasswordVisibility(): void {
    this.showInstitutionPassword = !this.showInstitutionPassword;
  }

  switchRegistrationType(type: 'superAdmin' | 'regular'): void {
    this.registrationType = type;
    this.errorMessage = '';
  }
}
