import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { CampusApiService } from '../../core/api/campus-api.service';
import { PagedQuery } from '../../core/api/paged-query';
import {
  AddressRequest, ApplicationDocument, Page, PersonAddress, Student, StudentEducation,
  StudentEducationRequest, StudentRecord, StudentRequest, StudentStatus, StudentStatusHistory,
} from '../../core/models/campus.models';

/**
 * The filters the student list accepts. All optional.
 *
 * `departmentPublicId` is answered through the department's programmes: a
 * student belongs to a programme, not directly to a department.
 */
export interface StudentQuery extends PagedQuery {
  search?: string;
  departmentPublicId?: string;
  programPublicId?: string;
  status?: string;
}

/**
 * Students, from campus-management.
 *
 * The institute is never sent: the server takes it from the access token.
 */
@Injectable({ providedIn: 'root' })
export class StudentService {

  private static readonly PATH = '/campus/students';

  private readonly api = inject(CampusApiService);

  search(query: StudentQuery = {}): Observable<Page<Student>> {
    return this.api.get<Page<Student>>(StudentService.PATH, {
      search: query.search,
      departmentPublicId: query.departmentPublicId,
      programPublicId: query.programPublicId,
      status: query.status,
      page: query.page ?? 0,
      size: query.size ?? 25,
      sortBy: query.sortBy ?? 'admissionNumber',
      sortDirection: query.sortDirection ?? 'ASC',
    });
  }

  count(query: StudentQuery = {}): Observable<number> {
    return this.api.get<number>(`${StudentService.PATH}/count`, {
      search: query.search,
      departmentPublicId: query.departmentPublicId,
      programPublicId: query.programPublicId,
      status: query.status,
    });
  }

  findById(publicId: string): Observable<Student> {
    return this.api.get<Student>(`${StudentService.PATH}/${publicId}`);
  }

  /**
   * Enters a student the institution already has.
   *
   * A new intake comes through admissions; this is the administrator's path
   * for the students who were already studying when the product was adopted.
   * The server refuses an Aadhaar, PAN, email or phone number that already
   * belongs to somebody here.
   */
  create(request: StudentRequest): Observable<Student> {
    return this.api.post<Student>(StudentService.PATH, request);
  }

  update(publicId: string, request: StudentRequest): Observable<Student> {
    return this.api.put<Student>(`${StudentService.PATH}/${publicId}`, request);
  }

  /** What the next student will be called, so the form can show it. */
  suggestCode(): Observable<{ code: string; attemptsTried: number }> {
    return this.api.get<{ code: string; attemptsTried: number }>(
      `${StudentService.PATH}/code-suggestion`);
  }

  /**
   * Moves a student from one state to another.
   *
   * Deactivating, putting on hold, graduating and reactivating are the same
   * call with different destinations, and each one leaves a line of history.
   */
  changeStatus(publicId: string, status: StudentStatus, reason: string): Observable<Student> {
    return this.api.put<Student>(`${StudentService.PATH}/${publicId}/status`, {
      status,
      reason: reason?.trim() ? reason.trim() : null,
    });
  }

  /**
   * The documents in a student's file.
   *
   * <p>The admission's own rows, not copies: a certificate re-checked on the
   * application reads the same here.
   */
  documents(publicId: string): Observable<ApplicationDocument[]> {
    return this.api.get<ApplicationDocument[]>(`${StudentService.PATH}/${publicId}/documents`);
  }

  /** The file itself, fetched so the access token goes with it. */
  documentFile(documentPublicId: string): Observable<Blob> {
    return this.api.getBlob(`/campus/admissions/documents/${documentPublicId}/file`);
  }

  /** How their state has changed, newest first. */
  statusHistory(publicId: string): Observable<StudentStatusHistory[]> {
    return this.api.get<StudentStatusHistory[]>(
      `${StudentService.PATH}/${publicId}/status-history`);
  }

  /** Where they live. */
  addresses(publicId: string): Observable<PersonAddress[]> {
    return this.api.get<PersonAddress[]>(`${StudentService.PATH}/${publicId}/addresses`);
  }

  /** The whole list at once: that is the only way to say an address is gone. */
  replaceAddresses(publicId: string, requests: AddressRequest[]): Observable<PersonAddress[]> {
    return this.api.put<PersonAddress[]>(
      `${StudentService.PATH}/${publicId}/addresses`, requests);
  }

  /**
   * Their academic record: attendance, results, terms, courses, marks,
   * assignments and the tasks assigned to them.
   *
   * One read rather than seven, so the tiles cannot disagree with the tabs
   * beneath them about when the figures were taken.
   */
  record(publicId: string): Observable<StudentRecord> {
    return this.api.get<StudentRecord>(`${StudentService.PATH}/${publicId}/record`);
  }

  /** What they studied before this institution. */
  education(publicId: string): Observable<StudentEducation[]> {
    return this.api.get<StudentEducation[]>(`${StudentService.PATH}/${publicId}/education`);
  }

  replaceEducation(publicId: string, requests: StudentEducationRequest[]):
      Observable<StudentEducation[]> {
    return this.api.put<StudentEducation[]>(
      `${StudentService.PATH}/${publicId}/education`, requests);
  }
}
