import { Component, Input, OnInit, OnDestroy, HostListener, ViewChild, ElementRef } from '@angular/core';
import { TemplateRouterService } from '../../../services/template-router.service';
import { MeetingEvent } from '../../../services/meeting-event.service';
import { CommentService, Comment } from '../../../services/comment.service';
import { AuthService } from '../../../services/auth.service';
import { MeetingEventService } from '../../../services/meeting-event.service';
import { ToastService } from '../../../services/toast.service';
import { WorkGroupService, WorkGroup } from '../../../services/work-group.service';
import { ContentGenerationService } from '../../../services/content-generation.service';

@Component({
  selector: 'app-event-detail-modal',
  templateUrl: './event-detail-modal.component.html',
  styleUrls: ['./event-detail-modal.component.scss']
})
export class EventDetailModalComponent implements OnInit, OnDestroy {
  @Input() bindingData: any;

  event!: MeetingEvent;
  editForm: {
    title: string;
    eventDate: string;
    startTime: string;
    endTime: string;
    location: string;
    expectedAttendees: string;
    description: string;
  } = {
    title: '', eventDate: '', startTime: '', endTime: '',
    location: '', expectedAttendees: '', description: ''
  };
  comments: Comment[] = [];
  newComment = '';
  activeTab: 'agenda' | 'participants' | 'comments' | 'attachments' = 'agenda';
  saving = false;
  openMenuCommentId: number | null = null;
  editingCommentId: number | null = null;
  editCommentText = '';
  replyToPlaceholder = '';
  replyToComment: Comment | null = null;

  @ViewChild('commentInput') commentInput?: ElementRef<HTMLInputElement>;

  readonly monthNames = ['Jan','Feb','Mar','Apr','May','Jun','Jul','Aug','Sep','Oct','Nov','Dec'];
  readonly fullMonthNames = ['January','February','March','April','May','June','July','August','September','October','November','December'];

  readonly statusConfig: Record<string, { label: string; cls: string; icon: string }> = {
    DRAFT:       { label: 'Draft',     cls: 'status--draft',       icon: 'edit_note'      },
    SCHEDULED:   { label: 'Scheduled', cls: 'status--scheduled',   icon: 'event'          },
    PUBLISHED:   { label: 'Published', cls: 'status--published',   icon: 'check_circle'   },
    UPDATED:     { label: 'Updated',   cls: 'status--updated',    icon: 'edit'          },
    CANCELLED:   { label: 'Cancelled', cls: 'status--cancelled',   icon: 'cancel'         },
    COMPLETED:   { label: 'Completed', cls: 'status--completed',   icon: 'task_alt'       },
    IN_PROGRESS: { label: 'Live Now',  cls: 'status--live',        icon: 'radio_button_checked' },
  };

  savingEvent = false;
  teacherGroups: WorkGroup[] = [];
  selectedGroupIds: number[] = [];
  isLoadingGroups = false;
  isGeneratingAgenda = false;
  isGroupDropdownOpen = false;
  isEditMode = false;

  constructor(
    private templateRouter: TemplateRouterService,
    private commentService: CommentService,
    private authService: AuthService,
    private meetingEventService: MeetingEventService,
    private toastService: ToastService,
    private workGroupService: WorkGroupService,
    private contentGenerationService: ContentGenerationService,
    private elRef: ElementRef
  ) {}

  ngOnInit(): void {
    document.body.style.overflow = 'hidden';
    this.event = this.bindingData?.event;
    if (this.event) {
      this.resetEditForm();
      this.selectedGroupIds = (this.event.invitedTeacherGroups || []).map(g => g.id);
    }
    if (this.event?.id) {
      this.loadComments();
    }
    if (this.event && !this.isEventPast() && this.event.status !== 'CANCELLED') {
      this.loadTeacherGroups();
    }
  }

  loadTeacherGroups(): void {
    const institutionId = this.authService.getCurrentInstitutionId();
    if (!institutionId) return;
    this.isLoadingGroups = true;
    this.workGroupService.getAllTeacherGroups(institutionId).subscribe({
      next: (groups) => {
        this.teacherGroups = groups || [];
        this.isLoadingGroups = false;
      },
      error: () => { this.isLoadingGroups = false; }
    });
  }

  toggleGroupDropdown(): void {
    this.isGroupDropdownOpen = !this.isGroupDropdownOpen;
  }

  getSelectedGroupsLabel(): string {
    if (this.selectedGroupIds.length === 0) return 'Select teacher groups…';
    if (this.selectedGroupIds.length === 1) {
      const g = this.getGroupById(this.selectedGroupIds[0]);
      return g ? g.groupName : '1 group selected';
    }
    return `${this.selectedGroupIds.length} groups selected`;
  }

  /** Resolve group by id from teacherGroups or event.invitedTeacherGroups */
  getGroupById(id: number): { id: number; groupName: string; memberCount: number } | undefined {
    const fromList = this.teacherGroups.find(g => g.id === id);
    if (fromList) return fromList;
    return this.event?.invitedTeacherGroups?.find(g => g.id === id);
  }

  /** All selected/invited groups for display (each shown separately) */
  getInvitedGroupsForDisplay(): { id: number; groupName: string; memberCount: number }[] {
    const ids = this.isEditing() ? this.selectedGroupIds : (this.event?.invitedTeacherGroups || []).map(g => g.id);
    return ids
      .map(id => this.getGroupById(id))
      .filter((g): g is { id: number; groupName: string; memberCount: number } => !!g);
  }

  toggleGroup(groupId: number): void {
    const idx = this.selectedGroupIds.indexOf(groupId);
    if (idx >= 0) this.selectedGroupIds.splice(idx, 1);
    else this.selectedGroupIds.push(groupId);
  }

  removeGroup(groupId: number): void {
    const idx = this.selectedGroupIds.indexOf(groupId);
    if (idx >= 0) this.selectedGroupIds.splice(idx, 1);
  }

  isGroupSelected(groupId: number): boolean {
    return this.selectedGroupIds.includes(groupId);
  }

  generateAgenda(): void {
    const title = this.editForm.title?.trim();
    if (!title) {
      this.toastService.showError('Enter event title first');
      return;
    }
    this.isGeneratingAgenda = true;
    this.contentGenerationService.generateEventAgenda(title).subscribe({
      next: (text) => {
        this.isGeneratingAgenda = false;
        if (text) {
          this.editForm.description = text;
          this.toastService.showSuccess('Agenda generated');
        } else {
          this.toastService.showError('Could not generate agenda');
        }
      },
      error: () => {
        this.isGeneratingAgenda = false;
        this.toastService.showError('Failed to generate agenda');
      }
    });
  }

  private resetEditForm(): void {
    this.editForm = {
      title: this.event.title || '',
      eventDate: (this.event.eventDate || '').split('T')[0] || '',
      startTime: this.event.startTime || '',
      endTime: this.event.endTime || '',
      location: this.event.location || '',
      expectedAttendees: this.event.expectedAttendees?.toString() || '',
      description: this.event.description || ''
    };
  }

  isEventPast(): boolean {
    if (!this.event?.eventDate) return false;
    const eventDate = new Date(this.event.eventDate);
    const endTime = this.event.endTime;
    if (endTime) {
      const [h, m] = endTime.split(':').map(Number);
      eventDate.setHours(h, m, 0, 0);
    } else {
      eventDate.setHours(23, 59, 59, 999);
    }
    return eventDate.getTime() < Date.now();
  }

  canEditEvent(): boolean {
    if (!this.event) return false;
    if (this.event.status === 'CANCELLED') return false;
    return !this.isEventPast();
  }

  /** True when event is editable (future, not cancelled) - used to show Edit button. Hidden when readOnly (e.g. from dashboard). */
  canShowEditButton(): boolean {
    if (this.bindingData?.readOnly) return false;
    return this.canEditEvent();
  }

  /** True when in edit mode - shows edit form, Save, Cancel, etc. */
  isEditing(): boolean {
    return this.canEditEvent() && this.isEditMode;
  }

  enterEditMode(): void {
    this.isEditMode = true;
    this.resetEditForm();
    this.selectedGroupIds = (this.event?.invitedTeacherGroups || []).map(g => g.id);
  }

  exitEditMode(): void {
    this.isEditMode = false;
  }

  showPublishButton(): boolean {
    return this.canEditEvent() && this.event?.status === 'DRAFT';
  }

  showCancelButton(): boolean {
    return this.canEditEvent() && this.event?.status !== 'CANCELLED';
  }

  onPublish(): void {
    if (!this.event?.id || this.savingEvent) return;
    this.savingEvent = true;
    this.meetingEventService.publish(this.event.id).subscribe({
      next: (updated) => {
        this.event = updated;
        this.savingEvent = false;
        this.toastService.showSuccess('Event published');
        this.bindingData?.onEventChange?.(updated);
      },
      error: (err) => {
        this.savingEvent = false;
        this.toastService.showError(err?.message || 'Failed to publish');
      }
    });
  }

  onCancelEvent(): void {
    if (!this.event || !confirm(`Cancel event "${this.event.title}"?`)) return;
    if (this.savingEvent) return;
    this.savingEvent = true;
    this.meetingEventService.cancel(this.event.id).subscribe({
      next: (updated) => {
        this.event = updated;
        this.savingEvent = false;
        this.toastService.showSuccess('Event cancelled');
        this.bindingData?.onEventChange?.(updated);
      },
      error: (err) => {
        this.savingEvent = false;
        this.toastService.showError(err?.message || 'Failed to cancel');
      }
    });
  }

  onSaveChanges(): void {
    if (!this.event?.id || this.savingEvent) return;
    const title = (this.editForm.title || '').trim();
    const date = (this.editForm.eventDate || '').trim();
    const startTime = (this.editForm.startTime || '').trim();
    const location = (this.editForm.location || '').trim();
    if (!title || title.length < 2) {
      this.toastService.showError('Title must be at least 2 characters');
      return;
    }
    if (!date) {
      this.toastService.showError('Date is required');
      return;
    }
    if (!startTime) {
      this.toastService.showError('Start time is required');
      return;
    }
    if (!location || location.length < 2) {
      this.toastService.showError('Location must be at least 2 characters');
      return;
    }
    this.savingEvent = true;
    const req = {
      title,
      description: this.editForm.description || undefined,
      eventDate: date,
      startTime,
      endTime: this.editForm.endTime || undefined,
      location,
      expectedAttendees: this.editForm.expectedAttendees ? parseInt(this.editForm.expectedAttendees, 10) : undefined,
      institutionId: this.event.institutionId,
      teacherGroupIds: [...this.selectedGroupIds],
      publishNow: this.event.status === 'PUBLISHED'
    };
    this.meetingEventService.update(this.event.id, req).subscribe({
      next: (updated) => {
        this.event = updated;
        this.resetEditForm();
        this.isEditMode = false;
        this.savingEvent = false;
        this.toastService.showSuccess('Event updated');
        this.bindingData?.onEventChange?.(updated);
      },
      error: (err) => {
        this.savingEvent = false;
        this.toastService.showError(err?.message || 'Failed to save');
      }
    });
  }

  loadComments(): void {
    this.commentService.getComments('EVENT', this.event.id).subscribe({
      next: (list) => (this.comments = list),
      error: () => (this.comments = [])
    });
  }

  onCommentChange(value: string): void {
    this.newComment = value;
  }

  addComment(): void {
    const text = this.newComment.trim();
    if (!text || this.saving || !this.event?.id) return;
    this.saving = true;
    const commentText = this.replyToComment
      ? `@${this.replyToComment.authorDisplayName || 'Unknown'} ${text}`.trim()
      : text;
    this.commentService.addComment('EVENT', this.event.id, { commentText }).subscribe({
      next: (c) => {
        this.comments = [...this.comments, c];
        this.newComment = '';
        this.replyToComment = null;
        this.replyToPlaceholder = '';
        this.saving = false;
      },
      error: () => (this.saving = false)
    });
  }

  isCommentCreator(c: Comment): boolean {
    const currentUserId = this.authService.getCurrentUserId();
    return currentUserId != null && c.authorId === currentUserId;
  }

  toggleCommentMenu(commentId: number): void {
    this.openMenuCommentId = this.openMenuCommentId === commentId ? null : commentId;
  }

  closeCommentMenu(): void {
    this.openMenuCommentId = null;
  }

  isLastComment(c: Comment): boolean {
    return this.comments?.length ? this.comments[this.comments.length - 1]?.id === c.id : false;
  }

  onAddReply(c: Comment): void {
    this.replyToComment = c;
    this.replyToPlaceholder = `Reply to ${c.authorDisplayName || 'Unknown'}...`;
    setTimeout(() => this.commentInput?.nativeElement?.focus(), 0);
  }

  onEditComment(c: Comment): void {
    this.editingCommentId = c.id;
    this.editCommentText = c.commentText;
  }

  cancelEdit(): void {
    this.editingCommentId = null;
    this.editCommentText = '';
  }

  saveEdit(): void {
    const text = this.editCommentText.trim();
    if (!text || this.saving || !this.editingCommentId) return;
    this.saving = true;
    this.commentService.updateComment(this.editingCommentId, { commentText: text }).subscribe({
      next: (updated) => {
        this.comments = this.comments.map(c => c.id === updated.id ? updated : c);
        this.editingCommentId = null;
        this.editCommentText = '';
        this.saving = false;
      },
      error: () => (this.saving = false)
    });
  }

  onDeleteComment(c: Comment): void {
    if (!confirm('Delete this comment?')) return;
    this.saving = true;
    this.commentService.deleteComment(c.id).subscribe({
      next: () => {
        this.comments = this.comments.filter(x => x.id !== c.id);
        this.saving = false;
      },
      error: () => (this.saving = false)
    });
  }

  formatCommentTime(createdTime: string): string {
    if (!createdTime) return '';
    const d = new Date(createdTime);
    const now = new Date();
    const diff = now.getTime() - d.getTime();
    if (diff < 60000) return 'Just now';
    if (diff < 3600000) return `${Math.floor(diff / 60000)}m ago`;
    if (diff < 86400000) return `${Math.floor(diff / 3600000)}h ago`;
    return d.toLocaleDateString();
  }

  ngOnDestroy(): void {
    document.body.style.overflow = '';
  }

  @HostListener('document:keydown.escape')
  close(): void {
    if (this.editingCommentId) {
      this.cancelEdit();
    } else if (this.openMenuCommentId) {
      this.closeCommentMenu();
    } else {
      this.templateRouter.close('event-detail');
    }
  }

  @HostListener('document:click', ['$event'])
  onDocumentClick(e: MouseEvent): void {
    const t = e.target as HTMLElement;
    if (!t?.closest('.ed-groups-dropdown')) this.isGroupDropdownOpen = false;
    this.closeCommentMenu();
  }

  getStatusCfg(status: string) {
    return this.statusConfig[status] ?? { label: status, cls: 'status--scheduled', icon: 'event' };
  }

  getDay(dateStr: string): string {
    return new Date(dateStr).getDate().toString().padStart(2, '0');
  }

  getMonth(dateStr: string): string {
    return this.monthNames[new Date(dateStr).getMonth()];
  }

  getFullMonth(dateStr: string): string {
    return this.fullMonthNames[new Date(dateStr).getMonth()];
  }

  getYear(dateStr: string): string {
    return new Date(dateStr).getFullYear().toString();
  }

  getDayName(dateStr: string): string {
    return new Date(dateStr).toLocaleDateString('en-US', { weekday: 'long' });
  }

  formatTime(time: string): string {
    if (!time) return '';
    const [h, m] = time.split(':').map(Number);
    const period = h >= 12 ? 'PM' : 'AM';
    return `${h % 12 || 12}:${String(m).padStart(2, '0')} ${period}`;
  }

  isToday(dateStr: string): boolean {
    const d = new Date(dateStr), t = new Date();
    return d.getDate() === t.getDate() && d.getMonth() === t.getMonth() && d.getFullYear() === t.getFullYear();
  }

  isTomorrow(dateStr: string): boolean {
    const d = new Date(dateStr), t = new Date();
    t.setDate(t.getDate() + 1);
    return d.getDate() === t.getDate() && d.getMonth() === t.getMonth() && d.getFullYear() === t.getFullYear();
  }

  getDaysUntil(dateStr: string): number {
    const today = new Date(); today.setHours(0,0,0,0);
    const event = new Date(dateStr); event.setHours(0,0,0,0);
    return Math.round((event.getTime() - today.getTime()) / 86400000);
  }

  getCountdownLabel(dateStr: string): string {
    if (this.isToday(dateStr)) return 'Today';
    if (this.isTomorrow(dateStr)) return 'Tomorrow';
    const d = this.getDaysUntil(dateStr);
    if (d < 0) return `${Math.abs(d)} days ago`;
    return d <= 7 ? `In ${d} days` : `In ${Math.ceil(d / 7)} week${Math.ceil(d / 7) > 1 ? 's' : ''}`;
  }
}
