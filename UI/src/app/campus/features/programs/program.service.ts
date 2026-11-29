import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { CampusApiService } from '../../core/api/campus-api.service';
import { PagedQuery } from '../../core/api/paged-query';
import { Page, Program, ProgramRequest } from '../../core/models/campus.models';

/** The filters the programme list accepts. All optional. */
export interface ProgramQuery extends PagedQuery {
  search?: string;
  departmentPublicId?: string;
  level?: string;
  status?: string;
}

/** Programmes of study, from campus-management. */
@Injectable({ providedIn: 'root' })
export class ProgramService {

  private static readonly PATH = '/campus/programs';

  private readonly api = inject(CampusApiService);

  search(query: ProgramQuery = {}): Observable<Page<Program>> {
    return this.api.get<Page<Program>>(ProgramService.PATH, {
      search: query.search,
      departmentPublicId: query.departmentPublicId,
      level: query.level,
      status: query.status,
      page: query.page ?? 0,
      size: query.size ?? 25,
      sortBy: query.sortBy ?? 'name',
      sortDirection: query.sortDirection ?? 'ASC',
    });
  }

  count(query: ProgramQuery = {}): Observable<number> {
    return this.api.get<number>(`${ProgramService.PATH}/count`, {
      search: query.search,
      departmentPublicId: query.departmentPublicId,
      status: query.status,
    });
  }

  findById(publicId: string): Observable<Program> {
    return this.api.get<Program>(`${ProgramService.PATH}/${publicId}`);
  }

  /**
   * Opens a programme in a department.
   *
   * A programme is what students are admitted to - a degree in a college, a
   * class in a school, a trade in a polytechnic - so a student cannot be
   * entered without one.
   */
  create(request: ProgramRequest): Observable<Program> {
    return this.api.post<Program>(ProgramService.PATH, request);
  }

  update(publicId: string, request: ProgramRequest): Observable<Program> {
    return this.api.put<Program>(`${ProgramService.PATH}/${publicId}`, request);
  }

  /** Retires it. Soft: the students who took it still point at it. */
  retire(publicId: string): Observable<void> {
    return this.api.delete<void>(`${ProgramService.PATH}/${publicId}`);
  }
}
