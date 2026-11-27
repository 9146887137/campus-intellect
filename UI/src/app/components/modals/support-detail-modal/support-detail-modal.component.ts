import { Component, Input, OnInit, OnDestroy } from '@angular/core';
import { TemplateRouterService } from '../../../services/template-router.service';
import { EmergencySupportService, EmergencySupport } from '../../../services/emergency-support.service';
import { AuthService } from '../../../services/auth.service';
import { ToastService } from '../../../services/toast.service';

@Component({
  selector: 'app-support-detail-modal',
  templateUrl: './support-detail-modal.component.html',
  styleUrls: ['./support-detail-modal.component.scss']
})
export class SupportDetailModalComponent implements OnInit, OnDestroy {
  @Input() bindingData: any;

  item: EmergencySupport | null = null;
  loading = true;
  actionLoading = false;
  isStudent = false;
  isAdminOrStaff = false;

  readonly emergencyTypeLabels: Record<string, string> = {
    MEDICAL: 'Medical Emergency',
    SAFETY: 'Safety / Security',
    TRANSPORT: 'Transport Issue',
    OTHER: 'Other'
  };

  constructor(
    private templateRouter: TemplateRouterService,
    private supportService: EmergencySupportService,
    private authService: AuthService,
    private toastService: ToastService
  ) {}

  ngOnInit(): void {
    document.body.style.overflow = 'hidden';
    this.isStudent = this.authService.isStudent();
    this.computeAdminOrStaff();
    const id = this.bindingData?.item?.id ?? this.bindingData?.id;
    if (id) {
      this.supportService.getById(id).subscribe({
        next: (data) => {
          this.item = data;
          this.loading = false;
        },
        error: (err) => {
          this.toastService.showError(err?.message || 'Failed to load details');
          this.loading = false;
        }
      });
    } else {
      this.item = this.bindingData?.item ?? null;
      this.loading = false;
    }
  }

  ngOnDestroy(): void {
    document.body.style.overflow = '';
  }

  private computeAdminOrStaff(): void {
    const roles = this.authService.getInstitutionInfo()?.roles || [];
    this.isAdminOrStaff = roles.some((r: string) =>
      ['ADMIN', 'SUPER_ADMIN', 'INSTITUTION_ADMIN', 'DEPARTMENT_ADMIN', 'HOD', 'TEACHER', 'PROFESSOR'].includes(r)
    );
  }

  canWithdraw(): boolean {
    if (!this.isStudent || !this.item || this.item.status !== 'OPEN') return false;
    if (this.item.isOwner === true) return true;
    const studentId = this.authService.getCurrentStudentId();
    return studentId != null && this.item.studentId === studentId;
  }

  canResolve(): boolean {
    return this.isAdminOrStaff && this.item != null && this.item.status === 'OPEN';
  }

  canSetInProgress(): boolean {
    return this.isAdminOrStaff && this.item != null && this.item.status === 'OPEN';
  }

  withdraw(): void {
    if (!this.item || !this.canWithdraw()) return;
    this.actionLoading = true;
    this.supportService.updateStatus(this.item.id, 'WITHDRAWN').subscribe({
      next: (updated) => {
        this.item = updated;
        this.actionLoading = false;
        this.toastService.showSuccess('Support request withdrawn');
        this.bindingData?.onSuccess?.();
      },
      error: (err) => {
        this.actionLoading = false;
        this.toastService.showError(err?.message || 'Failed to withdraw');
      }
    });
  }

  resolve(): void {
    if (!this.item || !this.canResolve()) return;
    this.actionLoading = true;
    this.supportService.updateStatus(this.item.id, 'RESOLVED').subscribe({
      next: (updated) => {
        this.item = updated;
        this.actionLoading = false;
        this.toastService.showSuccess('Support request marked as resolved');
        this.bindingData?.onSuccess?.();
      },
      error: (err) => {
        this.actionLoading = false;
        this.toastService.showError(err?.message || 'Failed to resolve');
      }
    });
  }

  setInProgress(): void {
    if (!this.item || !this.canSetInProgress()) return;
    this.actionLoading = true;
    this.supportService.updateStatus(this.item.id, 'IN_PROGRESS').subscribe({
      next: (updated) => {
        this.item = updated;
        this.actionLoading = false;
        this.toastService.showSuccess('Status updated to In Progress');
        this.bindingData?.onSuccess?.();
      },
      error: (err) => {
        this.actionLoading = false;
        this.toastService.showError(err?.message || 'Failed to update');
      }
    });
  }

  close(): void {
    this.templateRouter.close('support-detail-modal');
  }

  formatDate(d: string | undefined): string {
    if (!d) return '—';
    try {
      const date = new Date(d);
      return date.toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' });
    } catch {
      return String(d);
    }
  }

  formatDateTime(d: string | undefined): string {
    if (!d) return '—';
    try {
      const date = new Date(d);
      return date.toLocaleString('en-IN', {
        day: '2-digit', month: 'short', year: 'numeric',
        hour: '2-digit', minute: '2-digit'
      });
    } catch {
      return String(d);
    }
  }

  getPriorityClass(priority: string): string {
    const p = (priority || '').toUpperCase();
    if (p === 'CRITICAL') return 'badge-critical';
    if (p === 'HIGH') return 'badge-high';
    if (p === 'MEDIUM') return 'badge-medium';
    return 'badge-low';
  }

  getStatusClass(status: string): string {
    const s = (status || '').toUpperCase();
    if (s === 'OPEN') return 'status-open';
    if (s === 'IN_PROGRESS') return 'status-progress';
    if (s === 'RESOLVED' || s === 'CLOSED') return 'status-resolved';
    if (s === 'WITHDRAWN') return 'status-withdrawn';
    return '';
  }

  hasStudentLocation(): boolean {
    return this.item != null && this.item.latitude != null && this.item.longitude != null;
  }

  getMapUrl(): string {
    if (this.item?.latitude == null || this.item?.longitude == null) return '';
    const lat = this.item.latitude!;
    const lon = this.item.longitude!;
    const instLat = this.item.institutionLatitude;
    const instLon = this.item.institutionLongitude;
    const pad = 0.02;
    let minLat = lat - pad, maxLat = lat + pad, minLon = lon - pad, maxLon = lon + pad;
    if (instLat != null && instLon != null) {
      minLat = Math.min(lat, instLat) - pad;
      maxLat = Math.max(lat, instLat) + pad;
      minLon = Math.min(lon, instLon) - pad;
      maxLon = Math.max(lon, instLon) + pad;
    }
    const bbox = [minLon, minLat, maxLon, maxLat].join(',');
    return `https://www.openstreetmap.org/export/embed.html?bbox=${bbox}&layer=mapnik&marker=${lat},${lon}`;
  }

  getRouteUrl(): string {
    if (!this.item || this.item.latitude == null || this.item.longitude == null) return '';
    if (this.item.institutionLatitude == null || this.item.institutionLongitude == null) return '';
    return `https://www.google.com/maps/dir/${this.item.latitude},${this.item.longitude}/${this.item.institutionLatitude},${this.item.institutionLongitude}`;
  }
}
