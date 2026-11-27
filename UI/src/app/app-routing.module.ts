import { NgModule } from '@angular/core';
import { RouterModule, Routes } from '@angular/router';
import { DashboardComponent } from './components/dashboard/dashboard.component';
import { LoginComponent } from './components/auth/login/login.component';
import { RegisterComponent } from './components/auth/register/register.component';
import { AttendanceCheckInComponent } from './components/attendance-checkin/attendance-checkin.component';
import { AuthGuard } from './guards/auth.guard';

const routes: Routes = [
  { path: '', redirectTo: '/login', pathMatch: 'full' },
  { path: 'login', component: LoginComponent },
  { path: 'register', component: RegisterComponent },
  { 
    path: 'dashboard', 
    component: DashboardComponent,
    canActivate: [AuthGuard],
    children: [
      // All dashboard routes are handled by template-router
    ]
  },
  // List View Routes
  { path: 'students/list', component: DashboardComponent, canActivate: [AuthGuard] },
  { path: 'students/enroll', component: DashboardComponent, canActivate: [AuthGuard] },
  { path: 'students/groups', component: DashboardComponent },
  { path: 'teachers/list', component: DashboardComponent },
  { path: 'teachers/groups', component: DashboardComponent },
  { path: 'departments/list', component: DashboardComponent },
  { path: 'departments/create', component: DashboardComponent },
  { path: 'events/list', component: DashboardComponent, canActivate: [AuthGuard] },
  { path: 'events/create', component: DashboardComponent, canActivate: [AuthGuard] },
  { path: 'notices/list', component: DashboardComponent },
  { path: 'notices/publish', component: DashboardComponent },
  { path: 'documents/request', component: DashboardComponent },
  { path: 'documents/my-requests', component: DashboardComponent },
  { path: 'documents/management', component: DashboardComponent },
  { path: 'documents/upload', component: DashboardComponent },
  { path: 'tasks/list', component: DashboardComponent },
  { path: 'tasks/today', component: DashboardComponent },
  { path: 'meetings/schedule', component: DashboardComponent },
  { path: 'calendar', component: DashboardComponent },
  { path: 'agent', component: DashboardComponent },
  // Department Dashboard Routes - accessible via URL
  { path: 'admission/dashboard', component: DashboardComponent },
  { path: 'admission/in-progress', component: DashboardComponent },
  { path: 'admission/progress', component: DashboardComponent },
  { path: 'accounting/dashboard', component: DashboardComponent },
  { path: 'accounting/fees', component: DashboardComponent },
  { path: 'accounting/pending', component: DashboardComponent },
  { path: 'accounting/overdue', component: DashboardComponent },
  { path: 'accounting/transactions', component: DashboardComponent },
  { path: 'document-verification/dashboard', component: DashboardComponent },
  { path: 'document-verification/pending', component: DashboardComponent },
  { path: 'document-verification/verified', component: DashboardComponent },
  { path: 'document-verification/expiring', component: DashboardComponent },
  { path: 'attendance/dashboard', component: DashboardComponent, canActivate: [AuthGuard] },
  { path: 'attendance/checkin', component: AttendanceCheckInComponent, canActivate: [AuthGuard] },
  { path: 'support/list', component: DashboardComponent, canActivate: [AuthGuard] },
  { path: 'settings', component: DashboardComponent, canActivate: [AuthGuard] },
  { path: '**', redirectTo: '/login' }
];

@NgModule({
  imports: [RouterModule.forRoot(routes)],
  exports: [RouterModule]
})
export class AppRoutingModule { }

