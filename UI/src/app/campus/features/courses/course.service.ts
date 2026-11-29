import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { CampusApiService } from '../../core/api/campus-api.service';
import { PagedQuery } from '../../core/api/paged-query';
import { Course, Page } from '../../core/models/campus.models';

/** The filters the course list accepts. All optional. */
export interface CourseQuery extends PagedQuery {
  search?: string;
  departmentPublicId?: string;
  courseType?: string;
  status?: string;
}

/** Courses, from campus-management. */
@Injectable({ providedIn: 'root' })
export class CourseService {

  private static readonly PATH = '/campus/courses';

  private readonly api = inject(CampusApiService);

  search(query: CourseQuery = {}): Observable<Page<Course>> {
    return this.api.get<Page<Course>>(CourseService.PATH, {
      search: query.search,
      departmentPublicId: query.departmentPublicId,
      courseType: query.courseType,
      status: query.status,
      page: query.page ?? 0,
      size: query.size ?? 25,
      sortBy: query.sortBy ?? 'code',
      sortDirection: query.sortDirection ?? 'ASC',
    });
  }

  count(query: CourseQuery = {}): Observable<number> {
    return this.api.get<number>(`${CourseService.PATH}/count`, {
      search: query.search,
      departmentPublicId: query.departmentPublicId,
      status: query.status,
    });
  }

  findById(publicId: string): Observable<Course> {
    return this.api.get<Course>(`${CourseService.PATH}/${publicId}`);
  }
}
