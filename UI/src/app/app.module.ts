import { NgModule } from '@angular/core';
import { SafeUrlPipe } from './shared/pipes/safe-url.pipe';
import { BrowserModule } from '@angular/platform-browser';
import { BrowserAnimationsModule } from '@angular/platform-browser/animations';
import { HttpClientModule, HTTP_INTERCEPTORS } from '@angular/common/http';
import { FormsModule, ReactiveFormsModule } from '@angular/forms';
import { NgChartsModule } from 'ng2-charts';

import { AppRoutingModule } from './app-routing.module';
import { AppComponent } from './app.component';

// Components
import { DashboardComponent } from './components/dashboard/dashboard.component';
import { HeaderComponent } from './components/header/header.component';
import { ToppersComponent } from './components/toppers/toppers.component';
import { PerformanceChartComponent } from './components/performance-chart/performance-chart.component';
import { DashboardFiltersComponent } from './components/dashboard-filters/dashboard-filters.component';
import { DepartmentChartComponent } from './components/department-chart/department-chart.component';
import { TeacherDistributionComponent } from './components/teacher-distribution/teacher-distribution.component';
import { DepartmentPerformanceComponent } from './components/department-performance/department-performance.component';
import { ChatLayoutComponent } from './components/chat-layout/chat-layout.component';
import { TemplateRouterComponent } from './components/template-router/template-router.component';

// Modal Components
import { EnrollStudentModalComponent } from './components/modals/enroll-student-modal/enroll-student-modal.component';
import { RequestDocumentModalComponent } from './components/modals/request-document-modal/request-document-modal.component';
import { ScheduleMeetingModalComponent } from './components/modals/schedule-meeting-modal/schedule-meeting-modal.component';
import { LecturePlannerModalComponent } from './components/modals/lecture-planner-modal/lecture-planner-modal.component';
import { UploadsModalComponent } from './components/modals/uploads-modal/uploads-modal.component';
import { CreateTeacherGroupModalComponent } from './components/modals/create-teacher-group-modal/create-teacher-group-modal.component';
import { CreateSubuserModalComponent } from './components/modals/create-subuser-modal/create-subuser-modal.component';

// List Components
import { StudentsListComponent } from './components/lists/students-list/students-list.component';
import { TeachersListComponent } from './components/lists/teachers-list/teachers-list.component';
import { TasksListComponent } from './components/lists/tasks-list/tasks-list.component';

// Calendar Components
import { StudentCalendarComponent } from './components/modals/student-calendar/student-calendar.component';
import { SubjectDetailsComponent } from './components/modals/subject-details/subject-details.component';
import { StudentProfileComponent } from './components/modals/student-profile/student-profile.component';
import { ProfilePopupComponent } from './components/modals/profile-popup/profile-popup.component';
import { NotificationsComponent } from './components/notifications/notifications.component';
import { WorkGroupModalComponent } from './components/modals/work-group-modal/work-group-modal.component';
import { GroupsListComponent } from './components/lists/groups-list/groups-list.component';
import { DepartmentsListComponent } from './components/lists/departments-list/departments-list.component';
import { CreateDepartmentModalComponent } from './components/modals/create-department-modal/create-department-modal.component';
import { PublishNoticeModalComponent } from './components/modals/publish-notice-modal/publish-notice-modal.component';
import { CreateEventModalComponent } from './components/modals/create-event-modal/create-event-modal.component';
import { EventDetailModalComponent } from './components/modals/event-detail-modal/event-detail-modal.component';
import { AddTeacherModalComponent } from './components/modals/add-teacher-modal/add-teacher-modal.component';
import { DepartmentAcademicsComponent } from './components/department-academics/department-academics.component';
import { UpcomingEventsComponent } from './components/upcoming-events/upcoming-events.component';

// Auth Components
import { LoginComponent } from './components/auth/login/login.component';
import { RegisterComponent } from './components/auth/register/register.component';

// Shared Components
import { StatsCardComponent } from './shared/components/stats-card/stats-card.component';
import { RecentActivityComponent } from './shared/components/recent-activity/recent-activity.component';
import { ToastComponent } from './components/toast/toast.component';
import { NavigationComponent } from './components/navigation/navigation.component';
import { AdmissionDashboardComponent } from './components/dashboards/admission-dashboard/admission-dashboard.component';
import { AccountingDashboardComponent } from './components/dashboards/accounting-dashboard/accounting-dashboard.component';
import { DocumentVerificationDashboardComponent } from './components/dashboards/document-verification-dashboard/document-verification-dashboard.component';
import { StudentProgressListComponent } from './components/lists/student-progress-list/student-progress-list.component';
import { MeetingEventsCalendarComponent } from './components/lists/meeting-events-calendar/meeting-events-calendar.component';
import { ChatComponent } from './components/chat/chat.component';
import { AttendanceDashboardComponent } from './components/dashboards/attendance-dashboard/attendance-dashboard.component';
import { AttendanceCheckInComponent } from './components/attendance-checkin/attendance-checkin.component';
import { SupportListComponent } from './components/lists/support-list/support-list.component';
import { DocumentRequestListComponent } from './components/lists/document-request-list/document-request-list.component';
import { DocumentManagementComponent } from './components/lists/document-management/document-management.component';
import { AddSupportModalComponent } from './components/modals/add-support-modal/add-support-modal.component';
import { SupportDetailModalComponent } from './components/modals/support-detail-modal/support-detail-modal.component';
import { CreatePaymentModalComponent } from './components/modals/create-payment-modal/create-payment-modal.component';
import { CreateFeeModalComponent } from './components/modals/create-fee-modal/create-fee-modal.component';
import { SettingsPageComponent } from './components/settings/settings-page/settings-page.component';

// Interceptors
import { AuthInterceptor } from './interceptors/auth.interceptor';

@NgModule({
  declarations: [
    AppComponent,
    DashboardComponent,
    HeaderComponent,
    ToppersComponent,
    PerformanceChartComponent,
    DashboardFiltersComponent,
    DepartmentChartComponent,
    TeacherDistributionComponent,
    DepartmentPerformanceComponent,
    ChatLayoutComponent,
    TemplateRouterComponent,
    EnrollStudentModalComponent,
    RequestDocumentModalComponent,
    ScheduleMeetingModalComponent,
    LecturePlannerModalComponent,
    UploadsModalComponent,
    CreateTeacherGroupModalComponent,
    CreateSubuserModalComponent,
    StudentsListComponent,
    TeachersListComponent,
    TasksListComponent,
    StudentCalendarComponent,
    SubjectDetailsComponent,
    StudentProfileComponent,
    ProfilePopupComponent,
    NotificationsComponent,
    WorkGroupModalComponent,
    GroupsListComponent,
    DepartmentsListComponent,
    CreateDepartmentModalComponent,
    PublishNoticeModalComponent,
    CreateEventModalComponent,
    EventDetailModalComponent,
    AddTeacherModalComponent,
    DepartmentAcademicsComponent,
    UpcomingEventsComponent,
    LoginComponent,
    RegisterComponent,
    StatsCardComponent,
    RecentActivityComponent,
    ToastComponent,
    NavigationComponent,
    AdmissionDashboardComponent,
    AccountingDashboardComponent,
    DocumentVerificationDashboardComponent,
    StudentProgressListComponent,
    MeetingEventsCalendarComponent,
    ChatComponent,
    AttendanceDashboardComponent,
    AttendanceCheckInComponent,
    SupportListComponent,
    DocumentRequestListComponent,
    DocumentManagementComponent,
    AddSupportModalComponent,
    SupportDetailModalComponent,
    CreatePaymentModalComponent,
    CreateFeeModalComponent,
    SettingsPageComponent,
    SafeUrlPipe
  ],
  imports: [
    BrowserModule, // BrowserModule includes CommonModule
    BrowserAnimationsModule,
    HttpClientModule,
    FormsModule,
    ReactiveFormsModule,
    NgChartsModule,
    AppRoutingModule
  ],
  providers: [
    {
      provide: HTTP_INTERCEPTORS,
      useClass: AuthInterceptor,
      multi: true
    }
  ],
  bootstrap: [AppComponent]
})
export class AppModule { }

