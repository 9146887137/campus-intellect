import { bootstrapApplication } from '@angular/platform-browser';
import { CampusRootComponent } from './app/campus/campus-root.component';
import { campusAppConfig } from './app/campus/campus.config';

bootstrapApplication(CampusRootComponent, campusAppConfig)
  .catch((error) => console.error('Campus Intellect failed to start', error));
