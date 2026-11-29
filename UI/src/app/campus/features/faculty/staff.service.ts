import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { CampusApiService } from '../../core/api/campus-api.service';
import { fiqlAll, fiqlAnd, fiqlOr } from '../../core/api/fiql';
import {
  AccountInvitation,
  Page,
  Staff,
  StaffExpertise,
  StaffPerformance,
  StaffPerformanceSummary,
  StaffQualification,
  StaffRelieveRequest,
  StaffRequest,
  StaffResponsibility,
  StaffTeaching,
} from '../../core/models/campus.models';

/** A code proposed for an appointment that does not exist yet. */
export interface EmployeeCodeSuggestion {
  code: string;
  attemptsTried: number;
}

/** What a staff list can be narrowed by. All optional. */
export interface StaffQuery {
  /** Matched against employee code, designation and specialisation. */
  search?: string;
  status?: string;
  staffCategory?: string;
  /**
   * One department, by public id.
   *
   * Sent as its own parameter rather than inside the filter: the server
   * resolves it against the caller's institute, and the numeric department id
   * a filter would need is not part of the contract.
   */
  departmentPublicId?: string;
  offset?: number;
  limit?: number;
  orderBy?: string;
  orderDirection?: 'ASC' | 'DESC';
}

/**
 * Staff, from campus-management.
 *
 * The server takes a FIQL filter rather than a parameter per question, so
 * this builds one from what the screen has. The institute is never sent: the
 * server reads it from the access token and applies it to every search, count
 * and read, and no filter may name it.
 *
 * An appointment is an employment record here and a person in campus-core.
 * Both are written by one call; where core could not be reached the response
 * says so, and {@link linkIdentity} finishes the job afterwards.
 */
@Injectable({ providedIn: 'root' })
export class StaffService {

  private static readonly PATH = '/campus/staff';

  private readonly api = inject(CampusApiService);

  /** A page of staff matching the filters. */
  search(query: StaffQuery = {}): Observable<Page<Staff>> {
    return this.api.get<Page<Staff>>(StaffService.PATH, {
      filter: this.filterFor(query),
      departmentPublicId: query.departmentPublicId,
      offset: query.offset ?? 0,
      limit: query.limit ?? 25,
      orderBy: query.orderBy ?? 'employeeCode',
      orderDirection: query.orderDirection ?? 'ASC',
    });
  }

  /** How many match, without fetching them. */
  count(query: StaffQuery = {}): Observable<number> {
    return this.api.get<number>(`${StaffService.PATH}/count`, {
      filter: this.filterFor(query),
      departmentPublicId: query.departmentPublicId,
    });
  }

  findById(publicId: string): Observable<Staff> {
    return this.api.get<Staff>(`${StaffService.PATH}/${publicId}`);
  }

  /**
   * An employee code this institute does not use yet.
   *
   * Nothing is reserved: the code is free when proposed, and the duplicate
   * check on save is what makes it final.
   */
  suggestCode(staffCategory: string): Observable<EmployeeCodeSuggestion> {
    return this.api.get<EmployeeCodeSuggestion>(`${StaffService.PATH}/code-suggestion`, {
      staffCategory,
    });
  }

  create(request: StaffRequest): Observable<Staff> {
    return this.api.post<Staff>(StaffService.PATH, request);
  }

  update(publicId: string, request: StaffRequest): Observable<Staff> {
    return this.api.put<Staff>(`${StaffService.PATH}/${publicId}`, request);
  }

  /**
   * Ends somebody's employment.
   *
   * There is no delete: their marks, classes and documents point at the row,
   * and those references have to keep resolving.
   */
  relieve(publicId: string, request: StaffRelieveRequest): Observable<Staff> {
    return this.api.post<Staff>(`${StaffService.PATH}/${publicId}/relieve`, request);
  }

  /** Links an appointment to its campus-core person, or refreshes the link. */
  linkIdentity(publicId: string): Observable<Staff> {
    return this.api.post<Staff>(`${StaffService.PATH}/${publicId}/identity`, {});
  }

  /**
   * Gives somebody a sign-in account and invites them to set a password.
   *
   * The password is never chosen here, sent here or shown here: campus-core
   * asks the identity provider to email the person a link, and what comes
   * back says only whether that happened.
   */
  invite(publicId: string): Observable<AccountInvitation> {
    return this.api.post<AccountInvitation>(`${StaffService.PATH}/${publicId}/invitation`, {});
  }

  /** The figures behind the performance tab, in one call. */
  performance(publicId: string): Observable<StaffPerformance> {
    return this.api.get<StaffPerformance>(`${StaffService.PATH}/${publicId}/performance`);
  }

  /**
   * Asks the assistant what this person appears to be strong at.
   *
   * Generated text, derived from the same figures the page shows. The screen
   * says so where it draws it.
   */
  expertise(publicId: string): Observable<StaffExpertise> {
    return this.api.post<StaffExpertise>(`${StaffService.PATH}/${publicId}/ai/expertise`, {});
  }

  /**
   * Asks the assistant to write up how this person's term has gone.
   *
   * Generated text, from the same figures the performance tab draws, and
   * written on request rather than stored: the figures move, and a saved
   * summary would quietly go stale. The screen says it was generated.
   */
  performanceSummary(publicId: string): Observable<StaffPerformanceSummary> {
    return this.api.post<StaffPerformanceSummary>(
      `${StaffService.PATH}/${publicId}/ai/performance-summary`, {});
  }

  teaching(publicId: string): Observable<StaffTeaching> {
    return this.api.get<StaffTeaching>(`${StaffService.PATH}/${publicId}/teaching`);
  }

  qualifications(publicId: string): Observable<StaffQualification[]> {
    return this.api.get<StaffQualification[]>(`${StaffService.PATH}/${publicId}/qualifications`);
  }

  responsibilities(publicId: string): Observable<StaffResponsibility[]> {
    return this.api.get<StaffResponsibility[]>(`${StaffService.PATH}/${publicId}/responsibilities`);
  }

  /**
   * The screen's questions as one filter.
   *
   * A typed term matches the employee code, the designation or the
   * specialisation, so one box searches all three - which is what somebody
   * typing "DIT-FAC", "professor" or "robotics" expects. The person's name is
   * not among them: it lives in campus-core, and this service's table holds
   * no copy of it to search.
   */
  private filterFor(query: StaffQuery): string | undefined {
    const term = query.search?.trim();

    return fiqlAll(
      fiqlOr(
        { field: 'employeeCode', value: term, contains: true },
        { field: 'designation', value: term, contains: true },
        { field: 'specialization', value: term, contains: true },
      ),
      fiqlAnd(
        { field: 'status', value: query.status },
        { field: 'staffCategory', value: query.staffCategory },
      ),
    );
  }
}
