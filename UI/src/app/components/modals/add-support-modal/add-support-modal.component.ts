import { Component, OnInit, OnChanges, SimpleChanges, Input } from '@angular/core';
import { firstAiScalar } from '../../../utils/ai-binding-prefill';
import { EmergencySupportService, EmergencySupportRequest } from '../../../services/emergency-support.service';
import { TemplateRouterService } from '../../../services/template-router.service';
import { ToastService } from '../../../services/toast.service';

@Component({
  selector: 'app-add-support-modal',
  templateUrl: './add-support-modal.component.html',
  styleUrls: ['./add-support-modal.component.scss']
})
export class AddSupportModalComponent implements OnInit, OnChanges {
  @Input() bindingData: any;
  @Input() hideCloseButton = false;

  formData: any = {
    title: '',
    description: '',
    emergencyType: 'OTHER',
    category: 'SUPPORT_NEEDED',
    priority: 'HIGH',
    status: 'OPEN',
    commentText: '',
    locationAddress: ''
  };

  latitude: number | null = null;
  longitude: number | null = null;
  mapUrl = '';
  isGettingLocation = false;
  locationError = '';
  isLoading = false;
  selectedFiles: File[] = [];

  emergencyTypes = [
    { value: 'MEDICAL', label: 'Medical Emergency' },
    { value: 'SAFETY', label: 'Safety / Security' },
    { value: 'TRANSPORT', label: 'Transport Issue' },
    { value: 'OTHER', label: 'Other' }
  ];

  priorities = [
    { value: 'CRITICAL', label: 'Critical' },
    { value: 'HIGH', label: 'High' },
    { value: 'MEDIUM', label: 'Medium' },
    { value: 'LOW', label: 'Low' }
  ];

  constructor(
    private supportService: EmergencySupportService,
    private templateRouter: TemplateRouterService,
    private toastService: ToastService
  ) {}

  ngOnInit(): void {
    this.applyAiBindingPrefill();
    this.requestCurrentLocation();
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['bindingData']) {
      this.applyAiBindingPrefill();
    }
  }

  private applyAiBindingPrefill(): void {
    const b = this.bindingData;
    if (!b || typeof b !== 'object') return;
    const title = firstAiScalar(b, 'title');
    if (title !== null) this.formData.title = String(title);
    const desc = firstAiScalar(b, 'description');
    if (desc !== null) this.formData.description = String(desc);
    const pr = firstAiScalar(b, 'priority');
    if (pr !== null) {
      const p = String(pr).toUpperCase();
      if (this.priorities.some((x) => x.value === p)) {
        this.formData.priority = p;
      }
    }
    const cat = firstAiScalar(b, 'category');
    if (cat !== null) this.formData.category = String(cat);
    const et = firstAiScalar(b, 'emergencyType');
    if (et !== null) {
      const e = String(et).toUpperCase();
      if (this.emergencyTypes.some((x) => x.value === e)) {
        this.formData.emergencyType = e;
      }
    }
  }

  requestCurrentLocation(): void {
    this.isGettingLocation = true;
    this.locationError = '';
    if (!navigator.geolocation) {
      this.locationError = 'Geolocation is not supported by your browser.';
      this.isGettingLocation = false;
      return;
    }
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        this.latitude = pos.coords.latitude;
        this.longitude = pos.coords.longitude;
        this.updateMapUrl();
        this.isGettingLocation = false;
      },
      (err) => {
        const msg = err.code === 1 ? 'Location access was denied.' : (err.message || 'Could not get your location.');
        this.locationError = msg + ' You can still submit—use the address field below or try again.';
        this.isGettingLocation = false;
      },
      { enableHighAccuracy: true, timeout: 10000, maximumAge: 0 }
    );
  }

  updateMapUrl(): void {
    if (this.latitude != null && this.longitude != null) {
      const pad = 0.01;
      const bbox = [
        this.longitude - pad,
        this.latitude - pad,
        this.longitude + pad,
        this.latitude + pad
      ].join(',');
      this.mapUrl = `https://www.openstreetmap.org/export/embed.html?bbox=${bbox}&layer=mapnik&marker=${this.latitude},${this.longitude}`;
    }
  }

  onSubmit(): void {
    const title = (this.formData.title || '').trim();
    if (!title || title.length < 2) {
      this.toastService.showError('Please enter a title (at least 2 characters).');
      return;
    }
    if (!this.formData.emergencyType) {
      this.toastService.showError('Please select an emergency type.');
      return;
    }

    this.isLoading = true;
    const request: EmergencySupportRequest = {
      title,
      description: this.formData.description || undefined,
      emergencyType: this.formData.emergencyType,
      category: this.formData.category || 'SUPPORT_NEEDED',
      priority: this.formData.priority || 'HIGH',
      status: this.formData.status || 'OPEN',
      latitude: this.latitude ?? undefined,
      longitude: this.longitude ?? undefined,
      locationAddress: this.formData.locationAddress || undefined,
      commentText: this.formData.commentText || undefined
    };

    this.supportService.create(request).subscribe({
      next: () => {
        this.isLoading = false;
        this.toastService.showSuccess('Emergency support request submitted. HOD and Class Teacher have been notified.');
        this.bindingData?.onSuccess?.();
        this.close();
      },
      error: (err) => {
        this.isLoading = false;
        this.toastService.showError(err?.message || 'Failed to submit support request.');
      }
    });
  }

  close(): void {
    this.templateRouter.close('add-support');
  }

  triggerFileSelect(): void {
    document.getElementById('support-docs-input')?.click();
  }

  onFilesSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const files = input?.files;
    if (!files?.length) return;
    const allowed = ['image/svg+xml', 'image/png', 'image/jpeg', 'image/jpg', 'image/gif'];
    for (let i = 0; i < files.length; i++) {
      const f = files[i];
      if (allowed.includes(f.type)) {
        this.selectedFiles.push(f);
      } else {
        this.toastService.showError(`${f.name}: Please use SVG, PNG, JPG or GIF.`);
      }
    }
    input.value = '';
  }

  removeFile(index: number): void {
    this.selectedFiles.splice(index, 1);
  }
}
