import { Component, OnInit, OnDestroy, ViewChild, ElementRef, AfterViewChecked, Input } from '@angular/core';
import { Router } from '@angular/router';
import { ChatService } from '../../services/chat.service';
import { TemplateRouterService } from '../../services/template-router.service';
import { ChatOpenService } from '../../services/chat-open.service';
import { AiWebSocketService } from '../../services/ai-websocket.service';
import { AuthService } from '../../services/auth.service';
import { ChatMessage, ChatResponse, ActionMetadata } from '../../models/chat.model';
import { Subscription } from 'rxjs';

@Component({
  selector: 'app-chat',
  templateUrl: './chat.component.html',
  styleUrls: ['./chat.component.scss']
})
export class ChatComponent implements OnInit, OnDestroy, AfterViewChecked {
  @Input() embedded: boolean = false;
  @Input() narrowMode: boolean = false;

  @ViewChild('messagesContainer') private messagesContainer!: ElementRef;
  @ViewChild('messageInput') private messageInput!: ElementRef;

  messages: ChatMessage[] = [];
  inputMessage: string = '';
  isLoading: boolean = false;
  isOpen: boolean = false;
  isFullscreen: boolean = true; // Open in fullscreen by default
  isRecording: boolean = false;
  copiedMessageId: string | null = null;
  showQuickActions: boolean = false; // Control Quick Actions sidebar visibility
  showResponseMetadata: boolean = false; // Toggle for entity, intent, templateRoute, description panel
  lastActionMetadata: ActionMetadata | null = null; // Store last API response metadata
  wsConnected: boolean = false;
  wsConnecting: boolean = false;
  wsConnectionError: string | null = null;
  pendingFollowupRoute: string | null = null;
  transferringTo: { route: string; displayName: string; bindingData?: any } | null = null;
  private pendingTransferAssistantMessage: { text: string; actionMetadata?: ActionMetadata } | null = null;
  private transferTimer: any = null;
  private chatOpenSub?: Subscription;
  private wsStatusSub?: Subscription;
  private readonly ttsSupported: boolean = typeof window !== 'undefined' && 'speechSynthesis' in window;
  private recognition: any = null;
  private voiceAutoListenEnabled: boolean = true;
  isSpeaking: boolean = false;
  speakingText: string = '';
  displayedGreeting = '';
  displayedSubtitle = '';
  displayedInputPlaceholder = '';
  showAnimatedInput = false;
  private typingTimer: any = null;
  private subtitleTimer: any = null;
  private placeholderTimer: any = null;

  constructor(
    private chatService: ChatService,
    private templateRouter: TemplateRouterService,
    private chatOpenService: ChatOpenService,
    private aiWebSocket: AiWebSocketService,
    private authService: AuthService,
    private router: Router
  ) {}

  /** Show error only for real failures (hide during reconnecting or when using REST fallback) */
  get showConnectionError(): boolean {
    if (!this.wsConnectionError) return false;
    if (this.wsConnectionError.includes('direct connection')) return false;
    if (this.wsConnectionError.includes('Reconnecting')) return false;
    return true;
  }

  getConnectionLabel(): string {
    if (this.wsConnected) return 'AI Assistant Active';
    return 'AI Assistant Inactive';
  }

  getUserName(): string {
    return this.authService.getUserDisplayName();
  }

  /** Dynamic greeting based on time of day */
  getGreeting(): string {
    // Use Indian timezone explicitly so greeting stays correct regardless of client locale.
    const istHour = Number(
      new Intl.DateTimeFormat('en-IN', {
        hour: '2-digit',
        hour12: false,
        timeZone: 'Asia/Kolkata'
      }).format(new Date())
    );

    if (istHour >= 5 && istHour < 12) return 'Good morning';
    if (istHour >= 12 && istHour < 17) return 'Good afternoon';
    if (istHour >= 17 && istHour < 21) return 'Good evening';
    return 'Good night';
  }

  get hasConversationStarted(): boolean {
    return this.messages.some((m) => !m.isWelcomeMessage);
  }

  ngOnInit(): void {
    this.messages = this.chatService.getMessages();
    this.ensureWelcomeMessage();
    // Hide Quick Actions by default - show when plus icon is clicked
    this.showQuickActions = false;
    if (this.embedded) {
      this.isOpen = true;
      this.aiWebSocket.connect();
      this.speakWelcomeMessage();
      this.startContinuousListening();
      this.startIntroTypingAnimation();
    } else {
      // Subscribe to open chat from nav menu (floating mode)
      this.chatOpenSub = this.chatOpenService.open$.subscribe(() => {
        if (!this.isOpen) this.toggleChat();
      });
    }
    // Subscribe to WebSocket connection status
    this.wsStatusSub = this.aiWebSocket.connectionStatus$.subscribe((status) => {
      this.wsConnected = status.state === 'connected';
      this.wsConnecting = status.state === 'connecting';
      this.wsConnectionError = status.error || null;
    });
  }

  ngOnDestroy(): void {
    this.chatOpenSub?.unsubscribe();
    this.wsStatusSub?.unsubscribe();
    this.clearTransferTimer();
    this.stopContinuousListening(false);
    this.stopSpeaking();
    if (this.embedded) {
      this.aiWebSocket.disconnect();
    }
    this.clearIntroTimers();
  }

  onOptionClick(option: string): void {
    // Map option text to command for chat service
    const commandMap: { [key: string]: string } = {
      'Create Department': 'create department',
      'Enroll Student': 'enroll student',
      'Publish Notice': 'publish notice',
      'Create Event': 'create event',
      'List Students': 'list students',
      'List Teachers': 'list teachers',
      'View Groups': 'view groups',
      'Upload Files': 'upload',
      'Today\'s Tasks': 'today tasks'
    };
    
    const command = commandMap[option] || option.toLowerCase();
    this.inputMessage = command;
    this.sendMessage();
  }

  ngAfterViewChecked(): void {
    this.scrollToBottom();
  }

  closeEmbedded(): void {
    this.templateRouter.closeAll();
    this.router.navigateByUrl('/dashboard').catch(() => {});
  }

  /** Add welcome message when chat opens with no messages */
  private ensureWelcomeMessage(): void {
    this.messages = this.chatService.getMessages();
    if (this.messages.length === 0) {
      const displayName = this.getUserName();
      const welcomeMessage: ChatMessage = {
        id: this.generateId(),
        text: `Hi ${displayName}! Welcome to Campus Intellect. How can I assist you with campus operations today?`,
        sender: 'assistant',
        timestamp: new Date(),
        isWelcomeMessage: true
      };
      this.chatService.addMessage(welcomeMessage);
      this.messages = this.chatService.getMessages();
    }
  }

  private speakWelcomeMessage(): void {
    const welcome = this.messages.find(m => m.isWelcomeMessage && m.sender === 'assistant');
    if (!welcome) return;
    this.speakText(welcome.text);
  }

  toggleChat(): void {
    this.isOpen = !this.isOpen;
    if (this.isOpen) {
      this.isFullscreen = true;
      this.showQuickActions = false;
      this.aiWebSocket.connect();
      // Ensure welcome message when opening chat with no messages
      this.ensureWelcomeMessage();
      this.speakWelcomeMessage();
      this.startContinuousListening();
    } else {
      this.isFullscreen = false;
      this.showQuickActions = false;
      this.aiWebSocket.disconnect();
      this.stopContinuousListening(false);
      this.stopSpeaking();
    }
  }

  toggleQuickActions(): void {
    this.showQuickActions = !this.showQuickActions;
  }

  toggleResponseMetadata(): void {
    this.showResponseMetadata = !this.showResponseMetadata;
  }

  hasBindingData(data: any): boolean {
    if (!data || typeof data !== 'object') return false;
    return Object.keys(data).length > 0;
  }

  toggleFullscreen(): void {
    this.isFullscreen = !this.isFullscreen;
  }

  sendMessage(): void {
    if (!this.inputMessage.trim() || this.isLoading) {
      return;
    }

    const messageText = this.inputMessage.trim();
    if (this.handleFollowupConfirmation(messageText)) {
      this.inputMessage = '';
      return;
    }

    this.inputMessage = '';
    this.isLoading = true;

    // The service will add the user message automatically
    this.chatService.sendMessage(messageText).subscribe({
      next: (response: ChatResponse) => {
        // Update messages list after service adds user message
        this.messages = this.chatService.getMessages();
        
        this.lastActionMetadata = response.actionMetadata || null;
        const responseActionRoute = response.actionMetadata?.templateRoute || '';
        const isTeacherLecturePlannerRestricted =
          responseActionRoute === 'lecture-planner' &&
          this.authService.isTeacher() &&
          !this.authService.isInstituteAdmin() &&
          !this.authService.isHod();
        if (isTeacherLecturePlannerRestricted) {
          this.addAssistantMessage('Department HOD can create only Lecture plans.');
          this.isLoading = false;
          return;
        }
        // During route opening flow, keep chat clean until component is opened.
        if (!response.templateRoute) {
          this.addAssistantMessage(response.message, response.actionMetadata);
        }
        
        // If template route is provided, show transfer state first and render AI output after open.
        if (response.templateRoute) {
          const targetRoute = this.resolveRouteForCurrentUser(response.templateRoute);
          this.pendingTransferAssistantMessage = {
            text: response.message,
            actionMetadata: response.actionMetadata
          };
          const desc = response.actionMetadata?.description;
          const displayName = (desc && desc.length < 50 && !desc.includes('.'))
            ? desc.replace(/^Opening\s+/i, '').trim()
            : this.getRouteDisplayName(targetRoute);
          this.startTransfer(targetRoute, displayName, response.bindingData);
        }
        
        this.isLoading = false;
      },
      error: (error) => {
        console.error('Error sending message:', error);
        this.addAssistantMessage('Sorry, I encountered an error. Please try again.');
        this.isLoading = false;
      }
    });
  }

  private readonly ROUTE_DISPLAY_NAMES: Record<string, string> = {
    'uploads': 'Upload Files',
    'schedule-meeting': 'Meeting Manager',
    'lecture-planner': 'Lecture Planner',
    'meeting-events-calendar': 'Meeting Events Calendar',
    'enroll-student': 'Student Enrollment',
    'create-department': 'Create Department',
    'work-group-modal': 'Work Group',
    'groups-list': 'Groups List',
    'students-list': 'Students List',
    'teachers-list': 'Teachers List',
    'departments-list': 'Departments List',
    'support-list': 'Support Requests',
    'create-event': 'Create Event',
    'publish-notice': 'Publish Notice',
    'admission-dashboard': 'Admission Dashboard',
    'accounting-dashboard': 'Accounting Dashboard',
    'document-verification-dashboard': 'Document Verification'
  };

  private getRouteDisplayName(route: string): string {
    return this.ROUTE_DISPLAY_NAMES[route] || route.split('-').map(w => w.charAt(0).toUpperCase() + w.slice(1)).join(' ');
  }

  private resolveRouteForCurrentUser(route: string): string {
    // Students should open their dedicated calendar screen, not staff events calendar.
    if (route === 'meeting-events-calendar' && this.authService.isStudent()) {
      return 'student-calendar';
    }
    return route;
  }

  private startTransfer(route: string, displayName: string, bindingData?: any): void {
    this.clearTransferTimer();
    this.transferringTo = {
      route,
      displayName,
      bindingData: this.resolveRouteBindingData(route, bindingData)
    };
    this.transferTimer = setTimeout(() => {
      this.completeTransfer();
    }, 1500); // Snappy open - same as forms
  }

  private resolveRouteBindingData(route: string, bindingData?: any): any {
    const institutionId = this.authService.getCurrentInstitutionId();
    const userId = this.authService.getCurrentUserId();
    const defaultsByRoute: Record<string, any> = {
      'create-department': { institutionId, creatorId: userId },
      'create-event': { institutionId, creatorId: userId },
      'publish-notice': { institutionId, creatorId: userId },
      'lecture-planner': { institutionId, creatorId: userId },
      'work-group-modal': { type: 'TEACHER', institutionId, creatorId: userId },
      'groups-list': { type: 'TEACHER', institutionId, currentUserId: userId, isStudent: false },
      'meeting-events-calendar': { viewMode: 'calendar' },
      'tasks-list': { department: 'CSE' },
      'department-academics': { institutionId },
      'enroll-student': {}
    };
    const defaults = defaultsByRoute[route] || {};
    return {
      ...(defaults && typeof defaults === 'object' ? defaults : {}),
      ...(bindingData && typeof bindingData === 'object' ? bindingData : {})
    };
  }

  cancelTransfer(): void {
    this.clearTransferTimer();
    this.transferringTo = null;
    this.pendingTransferAssistantMessage = null;
  }

  private completeTransfer(): void {
    if (!this.transferringTo) return;
    const { route, bindingData } = this.transferringTo;
    // Always open Campus Agent first so the target component
    // appears alongside the embedded chat (right panel layout)
    this.templateRouter.navigate('campus-agent');
    this.templateRouter.navigate(route, bindingData);
    const targetUrl = this.getUrlForTemplateRoute(route);
    if (targetUrl) {
      this.router.navigateByUrl(targetUrl).catch(() => {});
    }
    const transferMessage = this.pendingTransferAssistantMessage;
    this.transferringTo = null;
    this.pendingTransferAssistantMessage = null;
    this.transferTimer = null;
    if (transferMessage?.text?.trim()) {
      this.addAssistantMessage(transferMessage.text, transferMessage.actionMetadata);
    }
  }

  private getUrlForTemplateRoute(route: string): string | null {
    const routeMap: Record<string, string> = {
      'campus-agent': '/agent',
      'students-list': '/students/list',
      'teachers-list': '/teachers/list',
      'groups-list': '/teachers/groups',
      'departments-list': '/departments/list',
      'meeting-events-calendar': '/events/calendar',
      'tasks-list': '/tasks/list',
      'student-calendar': '/calendar',
      'lecture-planner': '/lectures/open-scheduling-form',
      'create-event': '/events/create',
      'schedule-meeting': '/meetings/schedule',
      'notifications': '/notices/list',
      'support-list': '/support/list',
      'document-request-list': '/documents/my-requests',
      'document-management': '/documents/management'
    };
    return routeMap[route] || null;
  }

  private clearTransferTimer(): void {
    if (this.transferTimer) {
      clearTimeout(this.transferTimer);
      this.transferTimer = null;
    }
  }

  private addAssistantMessage(text: string, actionMetadata?: ActionMetadata): void {
    const message: ChatMessage = {
      id: this.generateId(),
      text,
      sender: 'assistant',
      timestamp: new Date(),
      actionMetadata
    };
    this.chatService.addMessage(message);
    this.messages = this.chatService.getMessages();
    this.trackFollowupPrompt(text);
    this.speakText(text);
  }

  onKeyPress(event: KeyboardEvent): void {
    if (event.key === 'Enter' && !event.shiftKey) {
      event.preventDefault();
      this.sendMessage();
    }
  }

  formatTime(date: Date): string {
    return new Date(date).toLocaleTimeString('en-US', { 
      hour: '2-digit', 
      minute: '2-digit' 
    });
  }

  private scrollToBottom(): void {
    try {
      if (this.messagesContainer) {
        this.messagesContainer.nativeElement.scrollTop = 
          this.messagesContainer.nativeElement.scrollHeight;
      }
    } catch (err) {
      console.error('Error scrolling:', err);
    }
  }

  private generateId(): string {
    return Date.now().toString(36) + Math.random().toString(36).substr(2);
  }

  private startIntroTypingAnimation(): void {
    const greeting = `${this.getGreeting()}, ${this.getUserName()}`;
    const subtitle = 'Ask me anything about Campus Intellect operations';
    const fieldPrompt = 'Ask Campus Agent';
    this.displayedGreeting = '';
    this.displayedSubtitle = '';
    this.displayedInputPlaceholder = '';
    this.showAnimatedInput = false;
    this.clearIntroTimers();

    let i = 0;
    this.typingTimer = setInterval(() => {
      this.displayedGreeting = greeting.slice(0, i + 1);
      i++;
      if (i >= greeting.length) {
        clearInterval(this.typingTimer);
        this.typingTimer = null;
        let j = 0;
        this.subtitleTimer = setInterval(() => {
          this.displayedSubtitle = subtitle.slice(0, j + 1);
          j++;
          if (j >= subtitle.length) {
            clearInterval(this.subtitleTimer);
            this.subtitleTimer = null;
            this.showAnimatedInput = true;
            let k = 0;
            this.placeholderTimer = setInterval(() => {
              this.displayedInputPlaceholder = fieldPrompt.slice(0, k + 1);
              k++;
              if (k >= fieldPrompt.length) {
                clearInterval(this.placeholderTimer);
                this.placeholderTimer = null;
              }
            }, 40);
          }
        }, 18);
      }
    }, 26);
  }

  private clearIntroTimers(): void {
    if (this.typingTimer) {
      clearInterval(this.typingTimer);
      this.typingTimer = null;
    }
    if (this.subtitleTimer) {
      clearInterval(this.subtitleTimer);
      this.subtitleTimer = null;
    }
    if (this.placeholderTimer) {
      clearInterval(this.placeholderTimer);
      this.placeholderTimer = null;
    }
  }

  toggleVoiceRecording(): void {
    if (this.voiceAutoListenEnabled) {
      this.stopContinuousListening(true);
      this.addAssistantMessage('Voice listening stopped. Say "start listening" or tap mic to activate again.');
      return;
    }
    this.voiceAutoListenEnabled = true;
    this.startContinuousListening();
    this.addAssistantMessage('Voice listening is active. You can ask your question now.');
  }

  startVoiceRecording(): void {
    this.startContinuousListening();
  }

  private startContinuousListening(): void {
    if (!this.isOpen && !this.embedded) return;
    if (!this.voiceAutoListenEnabled) return;
    if (this.isSpeaking) return;
    if ('webkitSpeechRecognition' in window || 'SpeechRecognition' in window) {
      if (this.recognition) {
        return;
      }
      const SpeechRecognition = (window as any).webkitSpeechRecognition || (window as any).SpeechRecognition;
      const recognition = new SpeechRecognition();
      recognition.continuous = true;
      recognition.interimResults = false;
      recognition.lang = 'en-US';

      recognition.onresult = (event: any) => {
        const last = event.results[event.results.length - 1];
        const transcript = last && last[0] ? String(last[0].transcript || '').trim() : '';
        if (!transcript) return;

        const normalized = transcript.toLowerCase();
        const stopCommands = ['stop listen', 'stop listening', 'stop voice', 'mute agent', 'do not listen'];
        if (stopCommands.some(cmd => normalized.includes(cmd))) {
          this.stopContinuousListening(true);
          this.addAssistantMessage('Understood. I stopped listening. Tap the mic whenever you want me to listen again.');
          return;
        }
        const startCommands = ['start listening', 'listen now', 'activate voice'];
        if (startCommands.some(cmd => normalized.includes(cmd))) {
          this.voiceAutoListenEnabled = true;
          this.startContinuousListening();
          this.addAssistantMessage('I am listening. Please ask your question.');
          return;
        }

        this.inputMessage = transcript;
        this.sendMessage();
      };

      recognition.onerror = (event: any) => {
        console.error('Speech recognition error:', event);
        this.isRecording = false;
        if (event?.error === 'not-allowed' || event?.error === 'service-not-allowed') {
          this.voiceAutoListenEnabled = false;
        }
      };

      recognition.onend = () => {
        this.isRecording = false;
        this.recognition = null;
        if (this.voiceAutoListenEnabled && (this.isOpen || this.embedded) && !this.isSpeaking) {
          setTimeout(() => this.startContinuousListening(), 250);
        }
      };

      this.recognition = recognition;
      this.isRecording = true;
      recognition.start();
    } else {
      alert('Voice recognition is not supported in your browser.');
      this.stopContinuousListening(false);
    }
  }

  stopVoiceRecording(): void {
    this.stopContinuousListening(false);
  }

  private stopContinuousListening(disableAutoListen: boolean): void {
    if (disableAutoListen) {
      this.voiceAutoListenEnabled = false;
    }
    if (this.recognition) {
      this.recognition.onresult = null;
      this.recognition.onerror = null;
      this.recognition.onend = null;
      this.recognition.stop();
      this.recognition = null;
    }
    this.isRecording = false;
  }

  private speakText(text: string): void {
    if (!this.ttsSupported || !text?.trim()) return;
    this.stopSpeaking();
    const cleanText = text.replace(/[^\x20-\x7E]/g, ' ').replace(/\s+/g, ' ').trim();
    this.speakingText = cleanText;
    const utterance = new SpeechSynthesisUtterance(cleanText);
    utterance.lang = 'en-US';
    utterance.rate = 1;
    utterance.pitch = 1;
    utterance.onstart = () => {
      this.isSpeaking = true;
      this.stopContinuousListening(false);
    };
    utterance.onend = () => {
      this.isSpeaking = false;
      this.speakingText = '';
      this.startContinuousListening();
    };
    utterance.onerror = () => {
      this.isSpeaking = false;
      this.speakingText = '';
      this.startContinuousListening();
    };
    window.speechSynthesis.speak(utterance);
  }

  private stopSpeaking(): void {
    if (!this.ttsSupported) return;
    if (window.speechSynthesis.speaking || window.speechSynthesis.pending) {
      window.speechSynthesis.cancel();
    }
    this.isSpeaking = false;
    this.speakingText = '';
  }

  copyMessage(text: string, messageId?: string): void {
    const id = messageId || this.messages.find(m => m.text === text)?.id;
    if (id) {
      navigator.clipboard.writeText(text).then(() => {
        this.copiedMessageId = id;
        setTimeout(() => {
          this.copiedMessageId = null;
        }, 2000);
      }).catch(err => {
        console.error('Failed to copy text:', err);
        // Fallback for older browsers
        const textArea = document.createElement('textarea');
        textArea.value = text;
        document.body.appendChild(textArea);
        textArea.select();
        document.execCommand('copy');
        document.body.removeChild(textArea);
        this.copiedMessageId = id;
        setTimeout(() => {
          this.copiedMessageId = null;
        }, 2000);
      });
    }
  }

  hasWelcomeMessage(): boolean {
    return this.messages.some(m => m.isWelcomeMessage);
  }

  private trackFollowupPrompt(text: string): void {
    const normalized = (text || '').toLowerCase();
    if (normalized.includes('do you want me to open the student list')) {
      this.pendingFollowupRoute = 'students-list';
      return;
    }
    if (normalized.includes('do you want me to open the event calendar')) {
      this.pendingFollowupRoute = 'meeting-events-calendar';
      return;
    }
    if (normalized.includes('do you want me to open the departments list')) {
      this.pendingFollowupRoute = 'departments-list';
      return;
    }
    if (normalized.includes('do you want me to open the support list')) {
      this.pendingFollowupRoute = 'support-list';
      return;
    }
    this.pendingFollowupRoute = null;
  }

  private handleFollowupConfirmation(messageText: string): boolean {
    if (!this.pendingFollowupRoute) return false;
    const normalized = messageText.toLowerCase().trim();
    const isYes = ['yes', 'yeah', 'yep', 'sure', 'open it', 'ok', 'okay', 'please open'].some(v => normalized === v || normalized.includes(v));
    const isNo = ['no', 'nope', 'not now', 'cancel'].some(v => normalized === v || normalized.includes(v));

    if (isYes) {
      const route = this.pendingFollowupRoute;
      this.pendingFollowupRoute = null;
      const displayName = this.getRouteDisplayName(route);
      this.startTransfer(route, displayName, route === 'meeting-events-calendar' ? { viewMode: 'calendar' } : {});
      return true;
    }

    if (isNo) {
      this.pendingFollowupRoute = null;
      this.addAssistantMessage('No problem. Ask me anything else about campus operations.');
      return true;
    }
    return false;
  }

  getWelcomeOptions(): Array<{text: string, icon: string, description: string, color: string}> {
    return [
      {
        text: 'Create Department',
        icon: 'business',
        description: 'Add a new department',
        color: '#7c3aed' // Purple
      },
      {
        text: 'Enroll Student',
        icon: 'person_add',
        description: 'Register a new student',
        color: '#7c3aed' // Purple
      },
      {
        text: 'Request Document',
        icon: 'description',
        description: 'Apply for certificates',
        color: '#ec4899' // Pink
      },
      {
        text: 'Create Event',
        icon: 'event',
        description: 'Schedule a new event',
        color: '#f97316' // Orange
      },
      {
        text: 'Publish Notice',
        icon: 'notifications',
        description: 'Create and publish a notice',
        color: '#ef4444' // Red
      },
      {
        text: 'List Students',
        icon: 'school',
        description: 'View all students',
        color: '#10b981' // Green
      },
      {
        text: 'List Teachers',
        icon: 'people',
        description: 'View all teachers',
        color: '#f97316' // Orange
      },
      {
        text: 'Teacher Group',
        icon: 'work',
        description: 'Manage teacher groups',
        color: '#3b82f6' // Blue
      },
      {
        text: 'Student Group',
        icon: 'groups',
        description: 'Manage student groups',
        color: '#06b6d4' // Light Blue/Cyan
      },
      {
        text: 'Upload Files',
        icon: 'cloud_upload',
        description: 'Upload documents',
        color: '#7c3aed' // Purple
      },
      {
        text: 'Today\'s Tasks',
        icon: 'task',
        description: 'View tasks for any branch',
        color: '#10b981' // Green
      }
    ];
  }

}

