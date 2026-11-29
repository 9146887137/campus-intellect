import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { CampusApiService } from '../../core/api/campus-api.service';
import { fiqlAll, fiqlAnd, fiqlOr } from '../../core/api/fiql';
import {
  Department,
  DepartmentHead,
  DepartmentHeadCandidate,
  DepartmentRequest,
  Page,
} from '../../core/models/campus.models';

/** A code proposed for a department that does not exist yet. */
export interface CodeSuggestion {
  code: string;
  attemptsTried: number;
}

/** What a department list can be narrowed by. All optional. */
export interface DepartmentQuery {
  /** Matched against code and name. */
  search?: string;
  status?: string;
  parentDepartmentPublicId?: string;
  offset?: number;
  limit?: number;
  orderBy?: string;
  orderDirection?: 'ASC' | 'DESC';
}

/**
 * Departments, from campus-management.
 *
 * The server takes a FIQL filter rather than a parameter per question, so
 * this builds one from what the screen has. The institute is never sent: the
 * server reads it from the access token and applies it to every search, count
 * and read, and no filter may name it.
 *
 * Resources are addressed by publicId throughout - the database id is not
 * part of the contract.
 */
@Injectable({ providedIn: 'root' })
export class DepartmentService {

  private static readonly PATH = '/campus/departments';

  private readonly api = inject(CampusApiService);

  /** A page of departments matching the filters. */
  search(query: DepartmentQuery = {}): Observable<Page<Department>> {
    return this.api.get<Page<Department>>(DepartmentService.PATH, {
      filter: this.filterFor(query),
      offset: query.offset ?? 0,
      limit: query.limit ?? 25,
      orderBy: query.orderBy ?? 'name',
      orderDirection: query.orderDirection ?? 'ASC',
    });
  }

  /**
   * How many match, without fetching them.
   *
   * Used where only the figure is wanted; pulling a page of rows to count
   * them is waste.
   */
  count(query: DepartmentQuery = {}): Observable<number> {
    return this.api.get<number>(`${DepartmentService.PATH}/count`, {
      filter: this.filterFor(query),
    });
  }

  /**
   * A code this institute does not use yet, for a department about to be created.
   *
   * <p>Nothing is reserved: the code is free when proposed, and the duplicate check on save is
   * what makes it final.
   */
  suggestCode(name: string): Observable<CodeSuggestion> {
    return this.api.get<CodeSuggestion>(`${DepartmentService.PATH}/code-suggestion`, { name });
  }

  findById(publicId: string): Observable<Department> {
    return this.api.get<Department>(`${DepartmentService.PATH}/${publicId}`);
  }

  create(request: DepartmentRequest): Observable<Department> {
    return this.api.post<Department>(DepartmentService.PATH, request);
  }

  update(publicId: string, request: DepartmentRequest): Observable<Department> {
    return this.api.put<Department>(`${DepartmentService.PATH}/${publicId}`, request);
  }

  /** Retires a department. The server keeps the row; it stops appearing in lists. */
  deleteById(publicId: string): Observable<void> {
    return this.api.delete<void>(`${DepartmentService.PATH}/${publicId}`);
  }

  /**
   * The screen's questions as one filter.
   *
   * A typed term matches either the code or the name, so one box searches
   * both - which is what somebody typing "CSE" or "computer" expects.
   */
  private filterFor(query: DepartmentQuery): string | undefined {
    const term = query.search?.trim();

    return fiqlAll(
      fiqlOr(
        { field: 'code', value: term, contains: true },
        { field: 'name', value: term, contains: true },
      ),
      fiqlAnd(
        { field: 'status', value: query.status },
        { field: 'parentDepartmentId', value: query.parentDepartmentPublicId },
      ),
    );
  }

  /**
   * Who heads a department.
   *
   * A vacant post comes back as an answer rather than a 404: a department
   * between heads is an ordinary state, and the card says so.
   */
  head(publicId: string): Observable<DepartmentHead> {
    return this.api.get<DepartmentHead>(`${DepartmentService.PATH}/${publicId}/head`);
  }

  /**
   * The staff who may be appointed to head it.
   *
   * The rule, from the server: active, permanent, teaching staff of this same
   * department. The screen offers this list and nothing else, so an
   * administrator is never refused for a reason they could not see.
   */
  headCandidates(publicId: string): Observable<DepartmentHeadCandidate[]> {
    return this.api.get<DepartmentHeadCandidate[]>(
      `${DepartmentService.PATH}/${publicId}/head/candidates`);
  }

  /** Appoints somebody to the post, from today unless a date is given. */
  appointHead(publicId: string, staffPublicId: string, effectiveFrom?: string):
      Observable<DepartmentHead> {
    return this.api.put<DepartmentHead>(`${DepartmentService.PATH}/${publicId}/head`,
      { staffPublicId, effectiveFrom: effectiveFrom ?? null });
  }

  /** Leaves the post vacant from today. */
  vacateHead(publicId: string): Observable<DepartmentHead> {
    return this.api.delete<DepartmentHead>(`${DepartmentService.PATH}/${publicId}/head`);
  }
}
