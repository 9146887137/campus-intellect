import { Component, OnInit, OnDestroy, OnChanges, SimpleChanges, Input, HostListener } from '@angular/core';
import { patchFormScalarsFromAiBinding } from '../../../utils/ai-binding-prefill';
import { TemplateRouterService } from '../../../services/template-router.service';
import { TeacherService, TeacherRequest } from '../../../services/teacher.service';
import { ToastService } from '../../../services/toast.service';
import { AuthService } from '../../../services/auth.service';

@Component({
  selector: 'app-add-teacher-modal',
  templateUrl: './add-teacher-modal.component.html',
  styleUrls: ['./add-teacher-modal.component.scss']
})
export class AddTeacherModalComponent implements OnInit, OnDestroy, OnChanges {
  @Input() bindingData: any;
  /** When true, hides the header (e.g. when embedded in a panel that already has one) */
  @Input() hideCloseButton = false;

  formData: any = {
    firstName: '',
    lastName: '',
    middleName: '',
    email: '',
    phoneNumber: 0,
    dateOfBirth: '',
    gender: 'MALE',
    address: '',
    city: '',
    state: '',
    pincode: '',
    status: 'ACTIVE',
    type: 'LECTURER',
    qualification: '',
    specialization: '',
    experience: '',
      institutionId: 0
  };

  isLoading = false;
  institutionId: number | null = null;

  // Form sections
  sections: { [key: string]: any[] } = {
    personal: [],
    contact: [],
    address: [],
    professional: []
  };

  constructor(
    private templateRouter: TemplateRouterService,
    private teacherService: TeacherService,
    private toastService: ToastService,
    private authService: AuthService
  ) {}

  ngOnInit(): void {
    document.body.style.overflow = 'hidden';
    this.institutionId = this.authService.getCurrentInstitutionId() ?? this.bindingData?.institutionId ?? null;
    
    if (!this.institutionId) {
      this.toastService.showError('No institution ID available. Please login again.');
      this.close();
      return;
    }

    this.formData.institutionId = this.institutionId;
    this.initializeFormFields();
    this.applyAiBindingPrefill();
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['bindingData']) {
      this.applyAiBindingPrefill();
    }
  }

  private applyAiBindingPrefill(): void {
    patchFormScalarsFromAiBinding(this.bindingData, this.formData, [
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
      ['status', 'status'],
      ['type', 'type'],
      ['qualification', 'qualification'],
      ['specialization', 'specialization'],
      ['experience', 'experience'],
    ]);
    const phone = this.bindingData?.phoneNumber;
    if (phone !== undefined && phone !== null && String(phone).trim() !== '') {
      const n = Number(String(phone).replace(/\D/g, ''));
      if (!Number.isNaN(n)) this.formData.phoneNumber = n;
    }
  }

  ngOnDestroy(): void {
    document.body.style.overflow = '';
  }

  @HostListener('document:keydown.escape', ['$event'])
  onEscapeKey(event: KeyboardEvent): void {
    this.close();
  }

  initializeFormFields(): void {
    this.sections = {
      personal: [
        { name: 'firstName', label: 'First Name', type: 'text', required: true, section: 'personal' },
        { name: 'middleName', label: 'Middle Name', type: 'text', required: false, section: 'personal' },
        { name: 'lastName', label: 'Last Name', type: 'text', required: true, section: 'personal' },
        { name: 'dateOfBirth', label: 'Date of Birth', type: 'date', required: true, section: 'personal' },
        { name: 'gender', label: 'Gender', type: 'select', required: true, options: ['MALE', 'FEMALE', 'OTHER'], section: 'personal' }
      ],
      contact: [
        { name: 'email', label: 'Email', type: 'email', required: true, section: 'contact' },
        { name: 'phoneNumber', label: 'Phone Number', type: 'tel', required: true, pattern: '^[0-9]{10}$', hint: '10 digits only', section: 'contact' }
      ],
      address: [
        { name: 'address', label: 'Address', type: 'text', required: true, section: 'address' },
        { name: 'city', label: 'City', type: 'text', required: false, section: 'address' },
        { name: 'state', label: 'State', type: 'text', required: false, section: 'address' },
        { name: 'pincode', label: 'Pincode', type: 'text', required: false, section: 'address' }
      ],
      professional: [
        { name: 'status', label: 'Status', type: 'select', required: true, options: ['ACTIVE', 'INACTIVE', 'RETIRED', 'RESIGNED', 'SUSPENDED'], section: 'professional' },
        { name: 'type', label: 'Teacher Type', type: 'select', required: true, options: ['HOD', 'PROFESSOR', 'LECTURER', 'OTHER'], section: 'professional' },
        { name: 'qualification', label: 'Qualification', type: 'text', required: false, section: 'professional' },
        { name: 'specialization', label: 'Specialization', type: 'text', required: false, section: 'professional' },
        { name: 'experience', label: 'Experience', type: 'text', required: false, section: 'professional' }
      ]
    };
  }


  getSectionIcon(section: string): string {
    const icons: { [key: string]: string } = {
      personal: 'person',
      contact: 'contact_mail',
      address: 'home',
      professional: 'work'
    };
    return icons[section] || 'info';
  }

  getSectionTitle(section: string): string {
    const titles: { [key: string]: string } = {
      personal: 'Personal Information',
      contact: 'Contact Information',
      address: 'Address',
      professional: 'Professional Details'
    };
    return titles[section] || section;
  }

  getFieldIcon(fieldName: string): string {
    const icons: { [key: string]: string } = {
      firstName: 'badge',
      middleName: 'badge',
      lastName: 'badge',
      dateOfBirth: 'calendar_today',
      gender: 'wc',
      email: 'email',
      phoneNumber: 'phone',
      address: 'home',
      city: 'location_city',
      state: 'map',
      pincode: 'markunread_mailbox',
      status: 'check_circle',
      type: 'work',
      qualification: 'school',
      specialization: 'science',
      experience: 'history',
      departmentId: 'business'
    };
    return icons[fieldName] || 'info';
  }

  getMaxDate(): string {
    const today = new Date();
    today.setFullYear(today.getFullYear() - 18); // Minimum 18 years old
    return today.toISOString().split('T')[0];
  }

  onSubmit(): void {
    // Validate required fields
    if (!this.formData.firstName || !this.formData.lastName) {
      this.toastService.showError('First name and last name are required');
      return;
    }

    if (!this.formData.email) {
      this.toastService.showError('Email is required');
      return;
    }

    if (!this.formData.phoneNumber || this.formData.phoneNumber.toString().length !== 10) {
      this.toastService.showError('Valid 10-digit phone number is required');
      return;
    }

    if (!this.formData.dateOfBirth) {
      this.toastService.showError('Date of birth is required');
      return;
    }

    if (!this.formData.address) {
      this.toastService.showError('Address is required');
      return;
    }

    if (!this.formData.institutionId) {
      this.toastService.showError('Institution ID is missing');
      return;
    }

    // Convert phone number to number if it's a string
    if (typeof this.formData.phoneNumber === 'string') {
      this.formData.phoneNumber = parseInt(this.formData.phoneNumber, 10);
    }

    // Format date to ISO string (YYYY-MM-DD format for backend)
    if (this.formData.dateOfBirth) {
      // Date input already provides YYYY-MM-DD format, but ensure it's correct
      const date = new Date(this.formData.dateOfBirth);
      if (isNaN(date.getTime())) {
        this.toastService.showError('Invalid date of birth');
        this.isLoading = false;
        return;
      }
      // Keep as YYYY-MM-DD string format (backend expects LocalDate)
      this.formData.dateOfBirth = this.formData.dateOfBirth;
    }

    this.isLoading = true;

    // Create TeacherRequest object with proper typing
    const teacherRequest: TeacherRequest = {
      firstName: this.formData.firstName,
      lastName: this.formData.lastName,
      middleName: this.formData.middleName || undefined,
      email: this.formData.email,
      phoneNumber: this.formData.phoneNumber,
      dateOfBirth: this.formData.dateOfBirth,
      gender: this.formData.gender,
      address: this.formData.address,
      city: this.formData.city || undefined,
      state: this.formData.state || undefined,
      pincode: this.formData.pincode || undefined,
      status: this.formData.status,
      type: this.formData.type,
      qualification: this.formData.qualification || undefined,
      specialization: this.formData.specialization || undefined,
      experience: this.formData.experience || undefined,
      institutionId: this.formData.institutionId
    };

    this.teacherService.create(teacherRequest).subscribe({
      next: (teacher) => {
        this.toastService.showSuccess('Teacher added successfully!');
        this.isLoading = false;
        this.close();
        // Optionally refresh teacher list if callback provided
        if (this.bindingData?.onSuccess) {
          this.bindingData.onSuccess(teacher);
        }
      },
      error: (error) => {
        console.error('Error creating teacher:', error);
        this.toastService.showError(error.message || 'Failed to add teacher. Please try again.');
        this.isLoading = false;
      }
    });
  }

  close(): void {
    this.templateRouter.close('add-teacher');
  }
}
