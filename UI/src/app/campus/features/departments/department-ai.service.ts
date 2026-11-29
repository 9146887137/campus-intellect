import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { CampusApiService } from '../../core/api/campus-api.service';
import { AiSuggestion } from '../../core/models/campus.models';

/** What the assistant is told about a department being written. */
export interface DepartmentDraft {
  /** Required: nothing useful can be written without it. */
  name: string;
  code: string | null;
  status: string | null;
  parentDepartmentName: string | null;
  establishedYear: number | null;
}

/**
 * What the assistant can suggest about a department.
 *
 * Apart from the department's own service because the two behave differently:
 * these calls take seconds, cost money, can be switched off entirely, and
 * return proposals rather than records. A screen that loses them still works.
 *
 * POST, not GET: each call runs a model. Nothing here is cached or retried
 * for you.
 */
@Injectable({ providedIn: 'root' })
export class DepartmentAiService {

  private static readonly PATH = '/campus/departments';

  private readonly api = inject(CampusApiService);

  /**
   * A description written from what a form currently holds.
   *
   * The draft, not a saved record: the suggestion is wanted while a
   * department is being created, when there is no id to ask about.
   */
  describe(draft: DepartmentDraft): Observable<AiSuggestion> {
    return this.api.post<AiSuggestion>(`${DepartmentAiService.PATH}/ai/description`, draft);
  }

  /** A few sentences on what a saved department's figures add up to. */
  brief(departmentPublicId: string): Observable<AiSuggestion> {
    return this.api.post<AiSuggestion>(
      `${DepartmentAiService.PATH}/${departmentPublicId}/ai/briefing`, {});
  }
}
