import { Component, OnInit, OnDestroy, OnChanges, SimpleChanges, Input, HostListener } from '@angular/core';
import { firstAiScalar, normalizeNoticePriority } from '../../../utils/ai-binding-prefill';
import { TemplateRouterService } from '../../../services/template-router.service';
import { ToastService } from '../../../services/toast.service';

@Component({
  selector: 'app-publish-notice-modal',
  templateUrl: './publish-notice-modal.component.html',
  styleUrls: ['./publish-notice-modal.component.scss']
})
export class PublishNoticeModalComponent implements OnInit, OnDestroy, OnChanges {
  @Input() bindingData: any;
  /** When true, hides the header (e.g. when embedded in a panel that already has one) */
  @Input() hideCloseButton = false;
  
  formData: any = {
    title: '',
    priority: 'Normal',
    category: '',
    content: ''
  };
  
  isLoading = false;
  priorities = ['Low', 'Normal', 'High', 'Urgent'];
  categories = ['General', 'Academic', 'Event', 'Announcement', 'Emergency'];

  constructor(
    private templateRouter: TemplateRouterService,
    private toastService: ToastService
  ) {}

  ngOnInit(): void {
    document.body.style.overflow = 'hidden';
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
    const title = firstAiScalar(b, 'title');
    if (title !== null) this.formData.title = String(title);
    const content = firstAiScalar(b, 'content', 'body');
    if (content !== null) this.formData.content = String(content);
    const cat = firstAiScalar(b, 'category', 'audience');
    if (cat !== null) {
      const c = String(cat);
      const match = this.categories.find((x) => x.toLowerCase() === c.toLowerCase());
      this.formData.category = match || c;
    }
    const pr = firstAiScalar(b, 'priority');
    if (pr !== null) {
      const norm = normalizeNoticePriority(String(pr));
      if (norm) this.formData.priority = norm;
    }
  }

  ngOnDestroy(): void {
    document.body.style.overflow = '';
  }

  @HostListener('document:keydown.escape', ['$event'])
  onEscapeKey(event: KeyboardEvent): void {
    this.close();
  }

  onSubmit(): void {
    if (!this.formData.title || !this.formData.content) {
      this.toastService.showError('Please fill in all required fields.');
      return;
    }

    this.isLoading = true;
    
    // TODO: Implement notice publishing API call
    setTimeout(() => {
      this.isLoading = false;
      this.toastService.showSuccess('Notice published successfully!');
      this.close();
    }, 1000);
  }

  close(): void {
    this.templateRouter.close('publish-notice');
  }
}
