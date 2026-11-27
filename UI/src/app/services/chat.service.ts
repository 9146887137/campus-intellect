import { Injectable } from '@angular/core';
import { Observable, of, map, catchError, forkJoin, switchMap } from 'rxjs';
import { ChatMessage, ChatResponse } from '../models/chat.model';
import { AuthService } from './auth.service';
import { AiChatService } from './ai-chat.service';
import { AiWebSocketService } from './ai-websocket.service';
import { StudentService } from './student.service';
import { MeetingEventService } from './meeting-event.service';
import { DepartmentService, Department } from './department.service';

@Injectable({
  providedIn: 'root'
})
export class ChatService {
  private messages: ChatMessage[] = [];

  constructor(
    private authService: AuthService,
    private aiChatService: AiChatService,
    private aiWebSocket: AiWebSocketService,
    private studentService: StudentService,
    private meetingEventService: MeetingEventService,
    private departmentService: DepartmentService
  ) {}

  sendMessage(message: string): Observable<ChatResponse> {
    const userMessage: ChatMessage = {
      id: this.generateId(),
      text: message,
      sender: 'user',
      timestamp: new Date()
    };
    this.messages.push(userMessage);

    // Prefer WebSocket (waits for connect + correlates response to this message)
    return this.aiWebSocket.sendMessageAndWait({ text: message }).pipe(
      map((res): ChatResponse => this.mapToChatResponse(res)),
      catchError(() =>
        this.aiChatService.sendPrompt(message).pipe(
          map((res): ChatResponse => this.mapToChatResponse(res)),
          catchError(() =>
            of({
              message: 'I am unable to process that right now. Please try again in a moment.',
              templateRoute: '',
            })
          )
        )
      )
    );
  }

  /** Map backend templateRoute to frontend route. Handles: ENTITY|INTENT, STUDENTS_LIST, students-list */
  private normalizeTemplateRoute(templateRoute: string): string {
    if (!templateRoute || typeof templateRoute !== 'string') return templateRoute || '';
    let raw = templateRoute.trim();
    if (raw.startsWith('{')) {
      try {
        const o = JSON.parse(raw) as { templateRoute?: string };
        if (o && typeof o.templateRoute === 'string') {
          raw = o.templateRoute.trim();
        }
      } catch {
        /* keep raw */
      }
    }
    if (raw.includes('/lectures/open-scheduling-form')) {
      return 'lecture-planner';
    }

    // 1. Explicit mapping for known backend variants (snake_case, entity|intent)
    const explicitMap: Record<string, string> = {
      'STUDENTS_LIST': 'students-list',
      'TEACHERS_LIST': 'teachers-list',
      'DEPARTMENTS_LIST': 'departments-list',
      'GROUPS_LIST': 'groups-list',
      'TASKS_LIST': 'tasks-list',
      'MEETING_EVENTS_CALENDAR': 'meeting-events-calendar',
      'EVENTS_LIST': 'meeting-events-calendar',
      'STUDENT|LIST': 'students-list',
      'TEACHER|LIST': 'teachers-list',
      'DEPARTMENT|LIST': 'departments-list',
      'GROUP|LIST': 'groups-list',
      'EVENT|LIST': 'meeting-events-calendar',
      'STUDENT|ENROLL': 'enroll-student',
      'DEPARTMENT|CREATE': 'create-department',
      'TEACHER|ADD': 'add-teacher',
      'EVENT|CREATE': 'create-event',
      'DOCUMENT|REQUEST': 'request-document',
      'MEETING|SCHEDULE': 'schedule-meeting',
      'LECTURE|SCHEDULE': 'lecture-planner',
      'SUBJECT|MANAGE': 'department-academics',
      'ACADEMICS|MANAGE': 'department-academics',
      'GROUP|CREATE': 'work-group-modal',
      'NOTICE|PUBLISH': 'publish-notice',
      'DOCUMENT|UPLOAD': 'uploads',
      'ADMISSION|DASHBOARD': 'admission-dashboard',
      'ACCOUNTING|DASHBOARD': 'accounting-dashboard',
      'DOCUMENT|VERIFY': 'document-verification-dashboard',
      'ATTENDANCE|DASHBOARD': 'attendance-dashboard',
      'ATTENDANCE': 'attendance-dashboard',
    };
    const upper = raw.toUpperCase();
    if (explicitMap[upper]) return explicitMap[upper];
    if (explicitMap[raw]) return explicitMap[raw];

    // 2. ENTITY|INTENT format (e.g. STUDENT|LIST)
    if (raw.includes('|')) {
      const parts = raw.split('|');
      const entity = (parts[0] || '').toUpperCase();
      const intent = (parts[1] || '').toUpperCase();
      const route = parts[2]?.trim();
      if (route) return route; // DB may pass ENTITY|INTENT|ROUTE
      const key = `${entity}|${intent}`;
      if (explicitMap[key]) return explicitMap[key];
    }

    // 3. Snake_case (STUDENTS_LIST) -> kebab-case (students-list)
    if (raw.includes('_')) {
      const kebab = raw.toLowerCase().replace(/_/g, '-');
      return kebab;
    }

    return raw;
  }

  private mapToChatResponse(res: { message?: string; templateRoute?: string; bindingData?: any; action?: any }): ChatResponse {
    let rawRoute = res.templateRoute || '';
    if (!rawRoute && res.action?.rawResponse && typeof res.action.rawResponse === 'string') {
      const embedded = res.action.rawResponse.trim();
      if (embedded.startsWith('{')) {
        try {
          const o = JSON.parse(embedded) as { templateRoute?: string };
          if (o?.templateRoute) {
            rawRoute = o.templateRoute;
          }
        } catch {
          /* ignore */
        }
      }
    }
    const templateRoute = this.normalizeTemplateRoute(rawRoute);
    const defaultBindingData = this.getDefaultBindingData(templateRoute);
    const responseBindingData =
      res.bindingData ?? res.action?.bindingData ?? {};
    const mergedBindingData = {
      ...(defaultBindingData && typeof defaultBindingData === 'object' ? defaultBindingData : {}),
      ...(responseBindingData && typeof responseBindingData === 'object' ? responseBindingData : {})
    };
    return {
      message: res.message || '',
      templateRoute,
      bindingData: mergedBindingData,
      actionMetadata: res.action ? {
        entity: res.action.entity,
        intent: res.action.intent,
        templateRoute: res.action.templateRoute,
        description: res.action.description,
        bindingData: mergedBindingData
      } : undefined
    };
  }

  private getDefaultBindingData(templateRoute: string): any {
    const institutionId = this.authService.getCurrentInstitutionId();
    const userId = this.authService.getCurrentUserId();
    if (templateRoute === 'enroll-student') return {};
    if (templateRoute === 'create-department') return { institutionId, creatorId: userId };
    if (templateRoute === 'work-group-modal') return { type: 'TEACHER', institutionId, creatorId: userId };
    if (templateRoute === 'groups-list') return { type: 'TEACHER', institutionId, currentUserId: userId, isStudent: false };
    if (templateRoute === 'create-event' || templateRoute === 'publish-notice') return { institutionId, creatorId: userId };
    if (templateRoute === 'meeting-events-calendar') return { viewMode: 'calendar' };
    if (templateRoute === 'tasks-list') return { department: 'CSE' };
    if (templateRoute === 'lecture-planner') return { institutionId, creatorId: userId };
    if (templateRoute === 'department-academics') return { institutionId };
    return {};
  }

  private processMessage(message: string): ChatResponse {
    // Normalize message: remove special characters and extra spaces
    const normalizedMessage = message.toLowerCase()
      .replace(/[^\w\s]/g, ' ')
      .replace(/\s+/g, ' ')
      .trim();
    const lowerMessage = normalizedMessage;

    console.log('Processing message:', message, 'Normalized:', lowerMessage);

    // Enroll Student
    if (lowerMessage.includes('enroll student') || lowerMessage.includes('enroll')) {
      return {
        message: 'I can help you enroll a new student. Please fill in the details below.',
        templateRoute: 'enroll-student',
        bindingData: {
          fields: [
            // Personal Information Section
            { name: 'firstName', label: 'First Name', type: 'text', required: true, section: 'personal' },
            { name: 'middleName', label: 'Middle Name', type: 'text', required: false, section: 'personal' },
            { name: 'lastName', label: 'Last Name', type: 'text', required: true, section: 'personal' },
            { name: 'dateOfBirth', label: 'Date of Birth', type: 'date', required: true, section: 'personal' },
            { name: 'gender', label: 'Gender', type: 'select', required: true, options: ['MALE', 'FEMALE', 'OTHER'], section: 'personal' },
            { name: 'bloodGroup', label: 'Blood Group', type: 'select', required: true, options: ['A_POSITIVE', 'A_NEGATIVE', 'B_POSITIVE', 'B_NEGATIVE', 'AB_POSITIVE', 'AB_NEGATIVE', 'O_POSITIVE', 'O_NEGATIVE'], section: 'personal' },
            { name: 'status', label: 'Status', type: 'select', required: true, options: ['ACTIVE', 'INACTIVE', 'GRADUATED', 'TRANSFERRED', 'SUSPENDED', 'DROPPED_OUT'], section: 'personal' },
            // Contact Information Section
            { name: 'email', label: 'Email', type: 'email', required: false, section: 'contact' },
            { name: 'phoneNumber', label: 'Phone Number', type: 'tel', required: false, pattern: '^\\d{10}$', hint: '10 digits only', section: 'contact' },
            // Address Section
            { name: 'address', label: 'Address', type: 'text', required: true, section: 'address' },
            { name: 'city', label: 'City', type: 'text', required: false, section: 'address' },
            { name: 'state', label: 'State', type: 'text', required: false, section: 'address' },
            { name: 'pincode', label: 'Pincode', type: 'text', required: false, section: 'address' },
            // Parent/Guardian Information Section
            { name: 'fatherName', label: 'Father\'s Name', type: 'text', required: true, section: 'parent' },
            { name: 'motherName', label: 'Mother\'s Name', type: 'text', required: false, section: 'parent' },
            { name: 'fatherPhone', label: 'Father\'s Phone', type: 'tel', required: false, pattern: '^\\d{10}$', hint: '10 digits only', section: 'parent' },
            // Academic Information Section
            { name: 'classInfo', label: 'Class', type: 'select', required: false, options: ['1st Year', '2nd Year', '3rd Year', '4th Year'], section: 'academic' },
            { name: 'department', label: 'Department', type: 'select', required: false, options: ['CSE', 'ME', 'EE', 'ECE', 'CE'], section: 'academic' }
          ]
        }
      };
    }

    // Request Document
    if (lowerMessage.includes('request document') || lowerMessage.includes('apply for document') || 
        lowerMessage.includes('document request') || lowerMessage.includes('apply document')) {
      return {
        message: 'I can help you request a document. Please fill in the details below.',
        templateRoute: 'request-document',
        bindingData: {
          fields: [
            { name: 'studentId', label: 'Student ID', type: 'text', required: true },
            { name: 'documentType', label: 'Document Type', type: 'select', required: true, options: ['TC', 'BONAFIDE', 'MARKSHEET', 'CERTIFICATE'] },
            { name: 'remarks', label: 'Remarks', type: 'textarea', required: false }
          ]
        }
      };
    }

    // Schedule Meeting
    if (lowerMessage.includes('schedule meeting') || lowerMessage.includes('meeting')) {
      return {
        message: 'I can help you schedule a meeting. Please provide the details below.',
        templateRoute: 'schedule-meeting',
        bindingData: {
          fields: [
            { name: 'title', label: 'Meeting Title', type: 'text', required: true },
            { name: 'date', label: 'Date', type: 'date', required: true },
            { name: 'startTime', label: 'Start Time', type: 'time', required: true },
            { name: 'endTime', label: 'End Time', type: 'time', required: true },
            { name: 'participants', label: 'Participants', type: 'text', required: false }
          ]
        }
      };
    }

    // Create New Teacher Group
    const institutionId = this.authService.getCurrentInstitutionId();
    const userId = this.authService.getCurrentUserId();
    
    if (!institutionId || !userId) {
      return {
        message: 'Please login to access this feature.'
      };
    }

    if (lowerMessage.includes('create') && (lowerMessage.includes('teacher group') || lowerMessage.includes('teachergroup'))) {
      return {
        message: 'I can help you create a new teacher group. Please fill in the details below.',
        templateRoute: 'work-group-modal',
        bindingData: { type: 'TEACHER', institutionId, creatorId: userId }
      };
    }

    // Create New Student Group
    if (lowerMessage.includes('create') && (lowerMessage.includes('student group') || lowerMessage.includes('studentgroup'))) {
      return {
        message: 'I can help you create a new student group. Please fill in the details below.',
        templateRoute: 'work-group-modal',
        bindingData: { type: 'STUDENT', institutionId, creatorId: userId }
      };
    }

    // List Teacher Groups
    if ((lowerMessage.includes('list') || lowerMessage.includes('show')) && (lowerMessage.includes('teacher group') || lowerMessage.includes('teachergroup'))) {
      return {
        message: 'Here are all the teacher groups.',
        templateRoute: 'groups-list',
        bindingData: { type: 'TEACHER', institutionId, currentUserId: userId, isStudent: false }
      };
    }

    // List Student Groups
    if ((lowerMessage.includes('list') || lowerMessage.includes('show')) && (lowerMessage.includes('student group') || lowerMessage.includes('studentgroup'))) {
      return {
        message: 'Here are all the student groups.',
        templateRoute: 'groups-list',
        bindingData: { type: 'STUDENT', institutionId, currentUserId: userId, isStudent: false }
      };
    }

    // Create Department
    if (lowerMessage.includes('create') && lowerMessage.includes('department')) {
      return {
        message: 'I can help you create a new department. Please fill in the details below.',
        templateRoute: 'create-department',
        bindingData: { institutionId, creatorId: userId }
      };
    }

    // Publish Notice
    if (lowerMessage.includes('publish') && lowerMessage.includes('notice')) {
      return {
        message: 'I can help you publish a new notice. Please fill in the details below.',
        templateRoute: 'publish-notice',
        bindingData: { institutionId, creatorId: userId }
      };
    }

    // Create Event
    if (lowerMessage.includes('create') && lowerMessage.includes('event')) {
      return {
        message: 'I can help you create a new event. Please fill in the details below.',
        templateRoute: 'create-event',
        bindingData: { institutionId, creatorId: userId }
      };
    }

    // Enroll Student
    if (lowerMessage.includes('enroll') && lowerMessage.includes('student')) {
      return {
        message: 'I can help you enroll a new student. Please fill in the details below.',
        templateRoute: 'enroll-student',
        bindingData: {}
      };
    }

    // View Groups
    if (lowerMessage.includes('view') && lowerMessage.includes('group')) {
      return {
        message: 'Here are all the groups.',
        templateRoute: 'groups-list',
        bindingData: { type: 'TEACHER', institutionId, currentUserId: userId, isStudent: false }
      };
    }

    // List/Show Students (exclude "student group" - handled above)
    // Matches: "show student list", "student list", "list students", "show students"
    if (!lowerMessage.includes('group') && (lowerMessage.includes('list') || lowerMessage.includes('show')) && lowerMessage.includes('student')) {
      return {
        message: 'Here is the list of all students.',
        templateRoute: 'students-list',
        bindingData: {}
      };
    }

    // List/Show Teachers (exclude "teacher group" - handled above)
    // Matches: "show teacher list", "teacher list", "list teachers", "show teachers"
    if (!lowerMessage.includes('group') && (lowerMessage.includes('list') || lowerMessage.includes('show')) && lowerMessage.includes('teacher')) {
      return {
        message: 'Here is the list of all teachers.',
        templateRoute: 'teachers-list',
        bindingData: {}
      };
    }

    // List/Show Departments - opens in chat panel like forms
    if ((lowerMessage.includes('list') || lowerMessage.includes('show')) && lowerMessage.includes('department')) {
      return {
        message: 'Here is the list of all departments.',
        templateRoute: 'departments-list',
        bindingData: {}
      };
    }

    // Admission Dashboard
    if (lowerMessage.includes('admission')) {
      console.log('Matched: Admission Dashboard');
      return {
        message: 'Here is the admission dashboard.',
        templateRoute: 'admission-dashboard',
        bindingData: {}
      };
    }

    // Accounting Dashboard
    if (lowerMessage.includes('accounting') || (lowerMessage.includes('fees') && lowerMessage.includes('dashboard'))) {
      console.log('Matched: Accounting Dashboard');
      return {
        message: 'Here is the accounting dashboard.',
        templateRoute: 'accounting-dashboard',
        bindingData: {}
      };
    }

    // Document Verification Dashboard
    if (lowerMessage.includes('document verification') || lowerMessage.includes('verify document')) {
      console.log('Matched: Document Verification');
      return {
        message: 'Here is the document verification dashboard.',
        templateRoute: 'document-verification-dashboard',
        bindingData: {}
      };
    }

    // Summarize meeting / Upload meeting recording (check before generic upload)
    if (lowerMessage.includes('summarize') && lowerMessage.includes('meeting') ||
        lowerMessage.includes('meeting') && (lowerMessage.includes('summary') || lowerMessage.includes('transcribe'))) {
      console.log('Matched: Summarize Meeting');
      return {
        message: 'Sure, let\'s summarize the meeting. Please upload the meeting recording below.',
        templateRoute: 'uploads',
        bindingData: {}
      };
    }

    // Uploads
    if (lowerMessage.includes('upload')) {
      console.log('Matched: Upload Files');
      return {
        message: 'You can upload files here.',
        templateRoute: 'uploads',
        bindingData: {}
      };
    }

    // List/Show Events (meetings and events calendar)
    if ((lowerMessage.includes('list') || lowerMessage.includes('show')) && 
        (lowerMessage.includes('event') || lowerMessage.includes('meeting'))) {
      const viewMode = lowerMessage.includes('list') ? 'list' : 'calendar';
      return {
        message: 'Here are the events and meetings.',
        templateRoute: 'meeting-events-calendar',
        bindingData: { viewMode }
      };
    }

    // Show Calendar (student calendar)
    if (lowerMessage.includes('show my calendar') || lowerMessage.includes('show calendar') || 
        lowerMessage.includes('my calendar') || lowerMessage.includes('calendar')) {
      console.log('Matched: Show Calendar');
      return {
        message: 'Sure, here\'s your calendar for this month. You can view all your scheduled lectures and classes.',
        templateRoute: 'student-calendar',
        bindingData: {}
      };
    }

    // Today's Tasks for any Branch
    if (lowerMessage.includes('task') || lowerMessage.includes('today')) {
      // Extract department from message
      const departments = ['cse', 'mechanical', 'electrical', 'electronics', 'e&tc', 'entc', 'civil', 'it'];
      let detectedDepartment = 'CSE'; // Default
      
      for (const dept of departments) {
        if (lowerMessage.includes(dept)) {
          // Capitalize properly
          if (dept === 'e&tc' || dept === 'entc') {
            detectedDepartment = 'E&TC';
          } else {
            detectedDepartment = dept.charAt(0).toUpperCase() + dept.slice(1).toUpperCase();
          }
          break;
        }
      }
      
      console.log('Matched: Today\'s Tasks for', detectedDepartment);
      return {
        message: `Here are today's tasks for ${detectedDepartment} branch teachers.`,
        templateRoute: 'tasks-list',
        bindingData: {
          department: detectedDepartment,
          date: new Date().toISOString().split('T')[0]
        }
      };
    }

    // List options
    if (lowerMessage.includes('list options') || lowerMessage.includes('what can you do') || lowerMessage.includes('help')) {
      return {
        message: 'I can help you with:\n- Enroll Student\n- Request Document\n- Schedule Meeting\n- Show My Calendar\n- List Students\n- List Teachers\n- Upload Files\n- Today\'s Tasks (any branch)\n\nWhat would you like to do?'
      };
    }

    // Default response
    return {
      message: 'I can help you with:\n- Enroll Student\n- Create New Teacher Group\n- Create New Student Group\n- List Teacher Groups\n- List Student Groups\n- Request Document\n- Schedule Meeting\n- Show My Calendar\n- List Students\n- List Teachers\n- Upload Files\n- Today\'s Tasks for CSE Branch\n\nWhat would you like to do?'
    };
  }

  private handleDynamicDataQueries(message: string): Observable<ChatResponse> | null {
    const normalized = (message || '')
      .toLowerCase()
      .replace(/[^\w\s]/g, ' ')
      .replace(/\s+/g, ' ')
      .trim();

    const asksStudentCount =
      normalized.includes('how many student') ||
      normalized.includes('number of student') ||
      normalized.includes('student count') ||
      (normalized.includes('total') && normalized.includes('student'));

    if (asksStudentCount) {
      return this.studentService.getAll().pipe(
        map((students) => {
          const count = Array.isArray(students) ? students.length : 0;
          const noun = count === 1 ? 'student' : 'students';
          return {
            message: `Hi, ${this.authService.getUserDisplayName()}. There are ${count} ${noun} in your institute right now. Do you want me to open the student list?`,
            templateRoute: ''
          } as ChatResponse;
        }),
        catchError(() => of({
          message: `Hi, ${this.authService.getUserDisplayName()}. I could not fetch student count right now. Do you want me to open the student list instead?`,
          templateRoute: ''
        }))
      );
    }

    const asksDepartmentCount =
      normalized.includes('how many department') ||
      normalized.includes('number of department') ||
      normalized.includes('department count') ||
      (normalized.includes('total') && normalized.includes('department'));

    if (asksDepartmentCount) {
      const institutionId = this.authService.getCurrentInstitutionId();
      if (!institutionId) {
        return of({
          message: `Hi, ${this.authService.getUserDisplayName()}. I could not find your institution details. Do you want me to open the departments list?`,
          templateRoute: ''
        });
      }

      return this.departmentService.getAllByInstitutionId(institutionId).pipe(
        map((departments) => {
          const count = Array.isArray(departments) ? departments.length : 0;
          const noun = count === 1 ? 'department' : 'departments';
          return {
            message: `Hi, ${this.authService.getUserDisplayName()}. There ${count === 1 ? 'is' : 'are'} ${count} ${noun} in your institute. Do you want me to open the departments list?`,
            templateRoute: ''
          } as ChatResponse;
        }),
        catchError(() => of({
          message: `Hi, ${this.authService.getUserDisplayName()}. I could not fetch department count right now. Do you want me to open the departments list?`,
          templateRoute: ''
        }))
      );
    }

    const asksStudentsInDepartment =
      normalized.includes('how many students in') &&
      normalized.includes('department');

    if (asksStudentsInDepartment) {
      return this.getStudentsCountByDepartmentResponse(normalized);
    }

    const asksEventsThisWeek =
      (normalized.includes('event') || normalized.includes('meeting')) &&
      (normalized.includes('this week') || normalized.includes('current week') || normalized.includes('week'));

    if (asksEventsThisWeek) {
      const institutionId = this.authService.getCurrentInstitutionId();
      if (!institutionId) {
        return of({
          message: `Hi, ${this.authService.getUserDisplayName()}. I could not find your institution details. Do you want me to open the event calendar?`,
          templateRoute: ''
        });
      }

      const today = new Date();
      const day = today.getDay();
      const diffToMonday = day === 0 ? -6 : 1 - day;
      const start = new Date(today);
      start.setDate(today.getDate() + diffToMonday);
      const end = new Date(start);
      end.setDate(start.getDate() + 6);
      const startDate = start.toISOString().split('T')[0];
      const endDate = end.toISOString().split('T')[0];

      return this.meetingEventService.getByDateRange(institutionId, startDate, endDate).pipe(
        map((events) => {
          const count = Array.isArray(events) ? events.length : 0;
          if (count === 0) {
            return {
              message: `Hi, ${this.authService.getUserDisplayName()}. There are no events scheduled for this week. Do you want me to open the event calendar?`,
              templateRoute: ''
            } as ChatResponse;
          }
          const noun = count === 1 ? 'event' : 'events';
          return {
            message: `Hi, ${this.authService.getUserDisplayName()}. There ${count === 1 ? 'is' : 'are'} ${count} ${noun} scheduled this week. Do you want me to open the event calendar?`,
            templateRoute: ''
          } as ChatResponse;
        }),
        catchError(() => of({
          message: `Hi, ${this.authService.getUserDisplayName()}. I could not read this week's events right now. Do you want me to open the event calendar?`,
          templateRoute: ''
        }))
      );
    }

    return null;
  }

  private getStudentsCountByDepartmentResponse(normalizedMessage: string): Observable<ChatResponse> {
    const institutionId = this.authService.getCurrentInstitutionId();
    if (!institutionId) {
      return of({
        message: `Hi, ${this.authService.getUserDisplayName()}. I could not find your institution details. Do you want me to open the departments list?`,
        templateRoute: ''
      });
    }

    return this.departmentService.getAllByInstitutionId(institutionId).pipe(
      map((departments) => departments || []),
      catchError(() => of([] as Department[])),
      map((departments) => {
        const selected = this.findBestMatchingDepartment(normalizedMessage, departments);
        return { departments, selected };
      }),
      // Query both lists when a department is matched
      switchMap(({ departments, selected }) => {
        if (!selected) {
          const deptNames = departments.slice(0, 5).map(d => d.name).join(', ');
          return of({
            message: `Hi, ${this.authService.getUserDisplayName()}. I could not identify the department from your question. Please try with a department name like ${deptNames || 'CSE'}.`,
            templateRoute: ''
          } as ChatResponse);
        }

        return forkJoin({
          students: this.studentService.getAll().pipe(catchError(() => of([]))),
          departments: of(departments)
        }).pipe(
          map(({ students }) => {
            const studentList = Array.isArray(students) ? students : [];
            const count = studentList.filter((s: any) => {
              const deptIdMatch = selected.id && s?.departmentId === selected.id;
              const deptNameMatch = !!s?.departmentName && s.departmentName.toLowerCase() === selected.name.toLowerCase();
              return deptIdMatch || deptNameMatch;
            }).length;
            const noun = count === 1 ? 'student' : 'students';
            return {
              message: `Hi, ${this.authService.getUserDisplayName()}. ${selected.name} department has ${count} ${noun}. Do you want me to open the student list?`,
              templateRoute: ''
            } as ChatResponse;
          }),
          catchError(() => of({
            message: `Hi, ${this.authService.getUserDisplayName()}. I could not read students for ${selected.name} right now. Do you want me to open the student list?`,
            templateRoute: ''
          }))
        );
      })
    );
  }

  private findBestMatchingDepartment(normalizedMessage: string, departments: Department[]): Department | null {
    if (!departments?.length) return null;
    const compact = normalizedMessage.replace(/\s+/g, ' ').trim();
    let best: Department | null = null;
    let bestScore = 0;
    for (const dept of departments) {
      const name = (dept.name || '').toLowerCase().trim();
      const code = (dept.departmentCode || '').toLowerCase().trim();
      if (!name && !code) continue;
      let score = 0;
      if (name && compact.includes(name)) score += 3;
      if (code && compact.includes(code)) score += 2;
      const nameTokens = name.split(' ').filter(Boolean);
      if (nameTokens.length && nameTokens.every(t => compact.includes(t))) score += 1;
      if (score > bestScore) {
        best = dept;
        bestScore = score;
      }
    }
    return bestScore > 0 ? best : null;
  }

  getMessages(): ChatMessage[] {
    return this.messages;
  }

  addMessage(message: ChatMessage): void {
    this.messages.push(message);
  }

  clearMessages(): void {
    this.messages = [];
  }

  private generateId(): string {
    return Date.now().toString(36) + Math.random().toString(36).substr(2);
  }

}

