import { Component, OnInit, OnDestroy, OnChanges, SimpleChanges, Input } from '@angular/core';
import { firstAiScalar } from '../../../utils/ai-binding-prefill';
import { TemplateRouterService } from '../../../services/template-router.service';
import { DocumentService } from '../../../services/document.service';
import { AuthService } from '../../../services/auth.service';
import { ToastService } from '../../../services/toast.service';

@Component({
  selector: 'app-request-document-modal',
  templateUrl: './request-document-modal.component.html',
  styleUrls: ['./request-document-modal.component.scss']
})
export class RequestDocumentModalComponent implements OnInit, OnDestroy, OnChanges {
  @Input() bindingData: any;
  /** When true, hides the header (e.g. when embedded in a panel that already has one) */
  @Input() hideCloseButton = false;
  
  formData: any = {
    documentType: '',
    remarks: ''
  };
  fields: any[] = [];
  isLoading = false;
  documentTypes = [
    { value: 'LC', label: 'Leaving Certificate (LC)' },
    { value: 'BONAFIDE', label: 'Bonafide Certificate' },
    { value: 'TC', label: 'Transfer Certificate (TC)' },
    { value: 'MARKSHEET', label: 'Marksheet' },
    { value: 'CERTIFICATE', label: 'Other Certificate' }
  ];

  constructor(
    private templateRouter: TemplateRouterService,
    private documentService: DocumentService,
    private authService: AuthService,
    private toastService: ToastService
  ) {}

  ngOnInit(): void {
    document.body.style.overflow = 'hidden'; // Prevent body scroll
    if (this.bindingData && this.bindingData.fields) {
      this.fields = this.bindingData.fields;
      this.fields.forEach((field: any) => {
        this.formData[field.name] = '';
      });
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
    const dt = firstAiScalar(b, 'documentType');
    if (dt !== null) this.formData.documentType = String(dt);
    const rem = firstAiScalar(b, 'remarks', 'purpose');
    if (rem !== null) this.formData.remarks = String(rem);
    if (this.fields?.length && b) {
      for (const f of this.fields) {
        const name = f?.name;
        if (!name || typeof name !== 'string') continue;
        const v = firstAiScalar(b, name);
        if (v !== null) this.formData[name] = v;
      }
    }
  }

  ngOnDestroy(): void {
    document.body.style.overflow = ''; // Restore body scroll
  }

  close(): void {
    this.templateRouter.close('request-document');
  }

  onSubmit(): void {
    const docType = (this.formData.documentType || '').trim();
    if (!docType) {
      this.toastService.showError('Please select a document type.');
      return;
    }

    const studentId = this.authService.getCurrentStudentId();
    if (!studentId) {
      this.toastService.showError('Student profile not found. Please login again.');
      return;
    }

    this.isLoading = true;
    this.documentService.create({
      studentId,
      documentType: docType,
      remarks: (this.formData.remarks || '').trim() || undefined
    }).subscribe({
      next: () => {
        this.isLoading = false;
        this.toastService.showSuccess('Document request submitted successfully! HOD has been notified.');
        this.bindingData?.onSuccess?.();
        this.close();
      },
      error: (err) => {
        this.isLoading = false;
        this.toastService.showError(err?.message || 'Failed to submit document request.');
      }
    });
  }

  getDocumentTypeLabel(value: string): string {
    const docType = this.documentTypes.find(dt => dt.value === value);
    return docType ? docType.label : value;
  }
}

