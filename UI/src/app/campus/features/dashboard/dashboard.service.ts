import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { CampusApiService } from '../../core/api/campus-api.service';
import { DashboardMetric } from '../../core/models/campus.models';

/**
 * Reads the dashboard tiles.
 *
 * Which tiles exist is the server's decision, not the page's: a principal and
 * a teacher get different ones, and the rule for that belongs next to the data
 * rather than duplicated in the browser.
 */
@Injectable({ providedIn: 'root' })
export class DashboardService {

  private readonly api = inject(CampusApiService);

  findMetrics(): Observable<DashboardMetric[]> {
    return this.api.get<DashboardMetric[]>('/campus/dashboard/metrics');
  }
}
