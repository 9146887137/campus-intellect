import { Component, OnInit, OnDestroy } from '@angular/core';
import { Subscription } from 'rxjs';
import { TemplateRouterService } from '../../services/template-router.service';

@Component({
  selector: 'app-chat-layout',
  templateUrl: './chat-layout.component.html',
  styleUrls: ['./chat-layout.component.scss']
})
export class ChatLayoutComponent implements OnInit, OnDestroy {
  currentRoute: string = '';
  currentBindingData: any = null;
  private subscription: Subscription = new Subscription();

  constructor(private templateRouter: TemplateRouterService) {}

  ngOnInit(): void {
    this.subscription = this.templateRouter.route$.subscribe(data => {
      if (data.templateRoute === 'close') {
        this.currentRoute = '';
        this.currentBindingData = null;
      } else {
        this.currentRoute = data.templateRoute;
        this.currentBindingData = data.bindingData;
      }
    });
  }

  ngOnDestroy(): void {
    this.subscription.unsubscribe();
  }

  closeComponent(): void {
    this.templateRouter.close();
  }

  getComponentTitle(): string {
    const titles: { [key: string]: string } = {
      'enroll-student': 'Enroll Student',
      'request-document': 'Request Document',
      'schedule-meeting': 'Schedule Meeting',
      'lecture-planner': 'Lecture Planner',
      'uploads': 'Upload Files',
      'students-list': 'Students List',
      'teachers-list': 'Teachers List',
      'tasks-list': 'Tasks List'
    };
    return titles[this.currentRoute] || 'Component';
  }
}

