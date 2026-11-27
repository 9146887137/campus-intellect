import { Component, OnInit, OnDestroy, OnChanges, SimpleChanges, Input, HostListener, ElementRef } from '@angular/core';
import { firstAiScalar } from '../../../utils/ai-binding-prefill';
import { TemplateRouterService } from '../../../services/template-router.service';
import { ToastService } from '../../../services/toast.service';
import { AuthService } from '../../../services/auth.service';
import { MeetingEventService, CreateMeetingEventRequest } from '../../../services/meeting-event.service';
import { WorkGroupService, WorkGroup } from '../../../services/work-group.service';
import { MeetingEvent } from '../../../services/meeting-event.service';
import { ContentGenerationService } from '../../../services/content-generation.service';

@Component({
  selector: 'app-create-event-modal',
  templateUrl: './create-event-modal.component.html',
  styleUrls: ['./create-event-modal.component.scss']
})
export class CreateEventModalComponent implements OnInit, OnDestroy, OnChanges {
  @Input() bindingData: any;
  /** When true, hides the header (e.g. when embedded in a panel that already has one) */
  @Input() hideCloseButton = false;

  isEditMode = false;
  eventId: number | null = null;

  formData: any = {
    title: '',
    date: '',
    startTime: '',
    endTime: '',
    location: '',
    expectedAttendees: '',
    description: '',
    publishNow: false
  };

  teacherGroups: WorkGroup[] = [];
  selectedGroupIds: number[] = [];
  isLoading = false;
  isLoadingGroups = false;
  isGeneratingAgenda = false;
  institutionId: number | null = null;
  isGroupDropdownOpen = false;

  constructor(
    private templateRouter: TemplateRouterService,
    private toastService: ToastService,
    private authService: AuthService,
    private meetingEventService: MeetingEventService,
    private workGroupService: WorkGroupService,
    private contentGenerationService: ContentGenerationService,
    private elRef: ElementRef
  ) {}

  ngOnInit(): void {
    document.body.style.overflow = 'hidden';
    this.institutionId = this.authService.getCurrentInstitutionId();

    if (this.bindingData?.event) {
      this.loadEventForEdit(this.bindingData.event);
    } else if (this.bindingData?.eventId) {
      this.meetingEventService.getById(this.bindingData.eventId).subscribe({
        next: (e) => this.loadEventForEdit(e),
        error: () => this.toastService.showError('Failed to load event')
      });
    } else {
      if (this.bindingData?.initialDate || this.bindingData?.initialTime) {
        this.applyInitialDateTime();
      }
      this.applyAiBindingPrefill();
    }

    this.loadTeacherGroups();
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['bindingData']) {
      // If we switched from edit payload to create payload on same mounted component, reset edit state.
      if (!this.bindingData?.event && !this.bindingData?.eventId && this.isEditMode) {
        this.resetToCreateMode();
      }
      if (!this.bindingData?.event && !this.bindingData?.eventId) {
        if (this.bindingData?.initialDate || this.bindingData?.initialTime) {
          this.applyInitialDateTime();
        }
        this.applyAiBindingPrefill();
      }
    }
  }

  /** Prefill from AI slot-filling (keys may differ from legacy initialDate / initialTime). */
  private applyAiBindingPrefill(): void {
    const b = this.bindingData;
    if (!b || typeof b !== 'object' || this.bindingData?.event || this.bindingData?.eventId) return;
    const title = firstAiScalar(b, 'title');
    if (title !== null) this.formData.title = String(title);
    const dateVal = firstAiScalar(b, 'startDate', 'date', 'eventDate');
    if (dateVal !== null) {
      const s = String(dateVal);
      if (/^\d{4}-\d{2}-\d{2}$/.test(s)) {
        this.formData.date = s;
      }
    }
    if (!this.formData.date) {
      const endDate = firstAiScalar(b, 'endDate');
      if (endDate !== null) {
        const s = String(endDate);
        if (/^\d{4}-\d{2}-\d{2}$/.test(s)) {
          this.formData.date = s;
        }
      }
    }
    const st = firstAiScalar(b, 'startTime');
    if (st !== null) this.formData.startTime = this.formatTimeForInput(st as string | number);
    const et = firstAiScalar(b, 'endTime');
    if (et !== null) this.formData.endTime = this.formatTimeForInput(et as string | number);
    const loc = firstAiScalar(b, 'venue', 'location');
    if (loc !== null) this.formData.location = String(loc);
    const desc = firstAiScalar(b, 'agenda', 'description');
    if (desc !== null) this.formData.description = String(desc);
    const part = firstAiScalar(b, 'participants', 'expectedAttendees');
    if (part !== null) this.formData.expectedAttendees = String(part);
  }

  private resetToCreateMode(): void {
    this.isEditMode = false;
    this.eventId = null;
    this.selectedGroupIds = [];
    this.formData = {
      title: '',
      date: '',
      startTime: '',
      endTime: '',
      location: '',
      expectedAttendees: '',
      description: '',
      publishNow: false
    };
  }

  private applyInitialDateTime(): void {
    if (this.bindingData?.initialDate) {
      const d = this.bindingData.initialDate;
      this.formData.date = typeof d === 'string' && /^\d{4}-\d{2}-\d{2}$/.test(d)
        ? d
        : (d instanceof Date ? this.formatDateForInput(d) : String(d));
    }
    if (this.bindingData?.initialTime) {
      this.formData.startTime = this.formatTimeForInput(this.bindingData.initialTime);
    }
    if (this.bindingData?.initialEndTime) {
      this.formData.endTime = this.formatTimeForInput(this.bindingData.initialEndTime);
    }
  }

  private formatDateForInput(d: Date): string {
    const y = d.getFullYear();
    const m = String(d.getMonth() + 1).padStart(2, '0');
    const day = String(d.getDate()).padStart(2, '0');
    return `${y}-${m}-${day}`;
  }

  private formatTimeForInput(v: string | number): string {
    const s = String(v);
    if (/^\d{1,2}:\d{2}(:\d{2})?$/.test(s)) return s;
    const h = typeof v === 'number' ? v : parseInt(s, 10);
    if (!isNaN(h)) return `${String(h).padStart(2, '0')}:00`;
    return '09:00';
  }

  loadEventForEdit(event: MeetingEvent): void {
    this.isEditMode = true;
    this.eventId = event.id;
    this.formData = {
      title: event.title,
      date: event.eventDate,
      startTime: event.startTime,
      endTime: event.endTime || '',
      location: event.location,
      expectedAttendees: event.expectedAttendees?.toString() || '',
      description: event.description || '',
      publishNow: event.status === 'PUBLISHED'
    };
    this.selectedGroupIds = (event.invitedTeacherGroups || []).map(g => g.id);
  }

  loadTeacherGroups(): void {
    if (!this.institutionId) {
      this.toastService.showError('No institution ID available. Please login again.');
      return;
    }
    this.isLoadingGroups = true;
    this.workGroupService.getAllTeacherGroups(this.institutionId).subscribe({
      next: (groups) => {
        this.teacherGroups = groups;
        this.isLoadingGroups = false;
      },
      error: () => {
        this.isLoadingGroups = false;
        this.teacherGroups = [];
      }
    });
  }

  ngOnDestroy(): void {
    document.body.style.overflow = '';
  }

  @HostListener('document:keydown.escape', ['$event'])
  onEscapeKey(_event: KeyboardEvent): void {
    if (this.isGroupDropdownOpen) {
      this.isGroupDropdownOpen = false;
    } else {
      this.close();
    }
  }

  @HostListener('document:click', ['$event'])
  onDocumentClick(event: MouseEvent): void {
    const dropdown = this.elRef.nativeElement.querySelector('.groups-dropdown');
    if (dropdown && !dropdown.contains(event.target as Node)) {
      this.isGroupDropdownOpen = false;
    }
  }

  toggleGroupDropdown(): void {
    this.isGroupDropdownOpen = !this.isGroupDropdownOpen;
  }

  getSelectedGroupsLabel(): string {
    if (this.selectedGroupIds.length === 0) return 'Select teacher groups…';
    if (this.selectedGroupIds.length === 1) {
      const g = this.teacherGroups.find(g => g.id === this.selectedGroupIds[0]);
      return g ? g.groupName : '1 group selected';
    }
    return `${this.selectedGroupIds.length} groups selected`;
  }

  getGroupName(id: number): string {
    return this.teacherGroups.find(g => g.id === id)?.groupName ?? '';
  }

  toggleGroup(groupId: number): void {
    const idx = this.selectedGroupIds.indexOf(groupId);
    if (idx >= 0) {
      this.selectedGroupIds.splice(idx, 1);
    } else {
      this.selectedGroupIds.push(groupId);
    }
  }

  isGroupSelected(groupId: number): boolean {
    return this.selectedGroupIds.includes(groupId);
  }

  generateAgenda(): void {
    const title = this.formData.title?.trim();
    if (!title) {
      this.toastService.showError('Please enter event title first');
      return;
    }
    this.isGeneratingAgenda = true;
    this.contentGenerationService.generateEventAgenda(title).subscribe({
      next: (text) => {
        this.isGeneratingAgenda = false;
        if (text) {
          this.formData.description = text;
          this.toastService.showSuccess('Agenda generated');
        } else {
          this.toastService.showError('Could not generate agenda. Please try again.');
        }
      },
      error: () => {
        this.isGeneratingAgenda = false;
        this.toastService.showError('Failed to generate agenda');
      }
    });
  }

  onSubmit(): void {
    const title = (this.formData.title || '').trim();
    const date = (this.formData.date || '').trim();
    const startTime = (this.formData.startTime || '').trim();
    const location = (this.formData.location || '').trim();

    if (!title) {
      this.toastService.showError('Event title is required.');
      return;
    }
    if (title.length < 2) {
      this.toastService.showError('Event title must be at least 2 characters.');
      return;
    }
    if (!date) {
      this.toastService.showError('Event date is required.');
      return;
    }
    if (!startTime) {
      this.toastService.showError('Start time is required.');
      return;
    }
    if (!location) {
      this.toastService.showError('Location is required.');
      return;
    }
    if (location.length < 2) {
      this.toastService.showError('Location must be at least 2 characters.');
      return;
    }
    if (this.formData.endTime) {
      const start = this.formData.startTime;
      const end = this.formData.endTime;
      if (end <= start) {
        this.toastService.showError('End time must be after start time.');
        return;
      }
    }
    const expectedAttendees = this.formData.expectedAttendees ? parseInt(String(this.formData.expectedAttendees), 10) : undefined;
    if (expectedAttendees !== undefined && (isNaN(expectedAttendees) || expectedAttendees < 1 || expectedAttendees > 99999)) {
      this.toastService.showError('Expected attendees must be between 1 and 99999.');
      return;
    }
    if (!this.institutionId) {
      this.toastService.showError('No institution ID available. Please login again.');
      return;
    }

    this.isLoading = true;

    const request: CreateMeetingEventRequest = {
      title: title,
      description: this.formData.description || undefined,
      eventDate: this.formData.date,
      startTime: this.formData.startTime,
      endTime: this.formData.endTime || undefined,
      location: location,
      expectedAttendees,
      institutionId: this.institutionId,
      teacherGroupIds: [...this.selectedGroupIds],
      publishNow: !!this.formData.publishNow
    };

    const obs = this.isEditMode && this.eventId
      ? this.meetingEventService.update(this.eventId, request)
      : this.meetingEventService.create(request);

    obs.subscribe({
      next: () => {
        this.isLoading = false;
        this.toastService.showSuccess(this.isEditMode ? 'Event updated successfully!' : 'Event created successfully!');
        this.bindingData?.onSuccess?.();
        this.close();
      },
      error: (err) => {
        this.isLoading = false;
        this.toastService.showError(err.message || 'Failed to save event');
      }
    });
  }

  close(): void {
    this.templateRouter.close('create-event');
  }
}
