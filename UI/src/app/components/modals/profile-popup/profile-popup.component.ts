import { Component, OnInit, OnDestroy, Input } from '@angular/core';
import { AuthService } from '../../../services/auth.service';
import { TemplateRouterService } from '../../../services/template-router.service';
import { ToastService } from '../../../services/toast.service';
import { InstitutionService } from '../../../services/institution.service';
import { StudentService, StudentResponse } from '../../../services/student.service';

@Component({
  selector: 'app-profile-popup',
  templateUrl: './profile-popup.component.html',
  styleUrls: ['./profile-popup.component.scss']
})
export class ProfilePopupComponent implements OnInit, OnDestroy {
  @Input() bindingData: any;
  
  user: any = {
    firstName: '',
    lastName: '',
    email: '',
    username: '',
    roles: []
  };

  studentProfile: StudentResponse | null = null;
  
  institute: any = {
    id: null,
    uniqueId: '',
    name: '',
    address: '',
    city: '',
    state: '',
    email: '',
    phoneNumber: '',
    status: 'ACTIVE'
  };
  
  selectedLanguage: string = 'English';
  languages = [
    { code: 'en', name: 'English', flag: '🇬🇧' },
    { code: 'hi', name: 'हिन्दी', flag: '🇮🇳' },
    { code: 'mr', name: 'मराठी', flag: '🇮🇳' }
  ];
  
  isEditMode = false;
  isLoading = false;
  isSaving = false;
  isStudent = false;
  institutionId: number | null = null;
  private readonly LANGUAGE_KEY = 'campus_intellect_language';

  constructor(
    private authService: AuthService,
    private templateRouter: TemplateRouterService,
    private toastService: ToastService,
    private institutionService: InstitutionService,
    private studentService: StudentService
  ) {}

  ngOnInit(): void {
    document.body.style.overflow = 'hidden';
    this.loadUserData();
    if (this.isStudent) {
      this.loadStudentProfile();
    } else {
      this.loadInstitutionData();
    }
    this.loadLanguagePreference();
  }

  private loadLanguagePreference(): void {
    const saved = localStorage.getItem(this.LANGUAGE_KEY);
    if (saved) {
      const lang = this.languages.find(l => l.code === saved || l.name === saved);
      if (lang) this.selectedLanguage = lang.name;
    }
  }

  ngOnDestroy(): void {
    document.body.style.overflow = '';
  }

  loadUserData(): void {
    const info = this.authService.getInstitutionInfo();
    if (info) {
      this.user.email = info.institutionName || '';
    }

    const token = this.authService.getToken();
    if (token) {
      try {
        const payload = JSON.parse(atob(token.split('.')[1]));
        this.user.username = payload.username || payload.sub || '';
        this.user.email = payload.username || payload.email || payload.sub || this.user.email;
        if (payload.name) {
          const parts = String(payload.name).trim().split(/\s+/);
          this.user.firstName = parts[0] || '';
          this.user.lastName = parts.slice(1).join(' ') || '';
        }
        if (!this.user.firstName && !this.user.lastName && this.user.username) {
          this.user.firstName = this.user.username.split('@')[0] || 'User';
        }
        // Check if user is a student
        if (payload.roles && Array.isArray(payload.roles)) {
          this.user.roles = payload.roles;
          this.isStudent = payload.roles.includes('STUDENT') || payload.roles.includes('ROLE_STUDENT');
        } else if (payload.authorities && Array.isArray(payload.authorities)) {
          // Check authorities (Spring Security format)
          const roles = payload.authorities.map((auth: string) => auth.replace('ROLE_', ''));
          this.user.roles = roles;
          this.isStudent = roles.includes('STUDENT');
        }
      } catch (e) {
        console.error('Error parsing token:', e);
      }
    }
  }

  loadStudentProfile(): void {
    this.isLoading = true;
    this.studentService.getCurrentProfile().subscribe({
      next: (student) => {
        this.studentProfile = student;
        this.user.firstName = student.firstName || '';
        this.user.lastName = student.lastName || '';
        this.user.email = student.email || this.user.email;
        this.loadInstitutionData();
        this.isLoading = false;
      },
      error: (err) => {
        console.error('Error loading student profile:', err);
        this.loadInstitutionData();
        this.isLoading = false;
      }
    });
  }

  loadInstitutionData(): void {
    this.institutionId = this.authService.getCurrentInstitutionId() ?? this.studentProfile?.institutionId ?? null;
    if (!this.institutionId) {
      // Fallback to stored institution name
      const info = this.authService.getInstitutionInfo();
      if (info && info.institutionName) {
        this.institute.name = info.institutionName;
      }
      return;
    }

    this.isLoading = true;
    // Use dashboard endpoint to get institution data
    this.institutionService.getInstitutionById(this.institutionId).subscribe({
      next: (institution) => {
        this.institute = {
          id: institution.id || this.institutionId,
          uniqueId: institution.uniqueId || '',
          name: institution.name || '',
          address: institution.address || '',
          city: institution.city || '',
          state: institution.state || '',
          email: institution.email || '',
          phoneNumber: institution.phoneNumber || '',
          status: institution.status || 'ACTIVE',
          pincode: institution.pincode || '',
          website: institution.website || '',
          principalName: institution.principalName || '',
          principalEmail: institution.principalEmail || '',
          principalPhone: institution.principalPhone || ''
        };
        this.isLoading = false;
      },
      error: (error) => {
        console.error('Error loading institution data:', error);
        // Fallback to stored institution name
        const info = this.authService.getInstitutionInfo();
        if (info && info.institutionName) {
          this.institute.name = info.institutionName;
        }
        this.isLoading = false;
      }
    });
  }

  close(): void {
    this.templateRouter.close('profile-popup');
  }

  toggleEditMode(): void {
    this.isEditMode = !this.isEditMode;
  }

  updateProfile(): void {
    this.isLoading = true;
    setTimeout(() => {
      this.isLoading = false;
      this.isEditMode = false;
      this.toastService.showSuccess('Profile updated successfully!');
    }, 1000);
  }

  updateInstitute(): void {
    if (!this.institute.uniqueId) {
      this.toastService.showError('Institution unique ID is required for update.');
      return;
    }

    this.isLoading = true;
    this.institutionService.updateInstitution(this.institute.uniqueId, {
      name: this.institute.name,
      address: this.institute.address,
      city: this.institute.city,
      state: this.institute.state,
      email: this.institute.email,
      phoneNumber: this.institute.phoneNumber,
      pincode: this.institute.pincode,
      website: this.institute.website,
      principalName: this.institute.principalName,
      principalEmail: this.institute.principalEmail,
      principalPhone: this.institute.principalPhone
    }).subscribe({
      next: (updatedInstitution) => {
        this.institute = {
          ...this.institute,
          ...updatedInstitution
        };
        this.isLoading = false;
        this.isEditMode = false;
        this.toastService.showSuccess('Institute information updated successfully!');
      },
      error: (error) => {
        console.error('Error updating institution:', error);
        this.isLoading = false;
        const errorMessage = error.error?.msg || error.message || 'Failed to update institution. Please try again.';
        this.toastService.showError(errorMessage);
      }
    });
  }

  selectLanguage(language: string): void {
    this.selectedLanguage = language;
  }

  saveProfile(): void {
    this.isSaving = true;
    const lang = this.languages.find(l => l.name === this.selectedLanguage);
    if (lang) {
      localStorage.setItem(this.LANGUAGE_KEY, lang.code);
    }
    setTimeout(() => {
      this.isSaving = false;
      this.toastService.showSuccess('Profile saved successfully!');
    }, 500);
  }

  logout(): void {
    this.authService.logout();
    window.location.href = '/login';
  }

  getInitials(): string {
    const first = this.user.firstName?.charAt(0) || '';
    const last = this.user.lastName?.charAt(0) || '';
    if (first || last) return (first + last).toUpperCase();
    const u = this.user.username || this.user.email || '';
    return u ? u.substring(0, 2).toUpperCase() : 'U';
  }

  getUserDisplayName(): string {
    const name = [this.user.firstName, this.user.lastName].filter(Boolean).join(' ').trim();
    if (name) return name;
    return this.user.email || this.user.username || 'User';
  }
}
