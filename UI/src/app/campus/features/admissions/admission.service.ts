import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { CampusApiService } from '../../core/api/campus-api.service';
import { fiqlAnd } from '../../core/api/fiql';
import {
  AdmissionApplication, AdmissionApplicationRequest, AdmissionCycle, AdmissionCycleRequest,
  AdmissionFunnel, AdmissionLetter, AdmissionOffer, AdmissionOfferRequest, ApplicationDocument,
  ApplicationDecisionRequest, DocumentVerification,
  EnrolmentRequest, Page, Student,
} from '../../core/models/campus.models';

/** A code the server says is free, and how many it had to skip. */
export interface CycleCodeSuggestion {
  code: string;
  attemptsTried: number;
}

/** The filters the applications list accepts. All optional. */
export interface AdmissionQuery {
  /** Matched against the application number and the applicant's name. */
  search?: string;
  stage?: string;
  status?: string;
  cyclePublicId?: string;
  programPublicId?: string;
  offset?: number;
  limit?: number;
  orderBy?: string;
  orderDirection?: 'ASC' | 'DESC';
}

/**
 * Admissions, from campus-management.
 *
 * <p>The institute is never sent: the server takes it from the access token.
 * Nor is any stage change made here - every one of them is a call to the
 * endpoint that owns that step, so the order of the process lives on the
 * server and this file cannot skip a rung of it.
 */
@Injectable({ providedIn: 'root' })
export class AdmissionService {

  private static readonly PATH = '/campus/admissions';

  private readonly api = inject(CampusApiService);

  // ---- Intakes ----------------------------------------------------------

  /** The intakes this institution has opened. */
  cycles(status?: string): Observable<AdmissionCycle[]> {
    return this.api.get<AdmissionCycle[]>(`${AdmissionService.PATH}/cycles`, { status });
  }

  /**
   * A code this institution does not use yet.
   *
   * <p>Nothing is reserved: the code is free when proposed, and the duplicate
   * check on save is what makes it final.
   */
  suggestCycleCode(): Observable<CycleCodeSuggestion> {
    return this.api.get<CycleCodeSuggestion>(`${AdmissionService.PATH}/cycles/code-suggestion`);
  }

  createCycle(request: AdmissionCycleRequest): Observable<AdmissionCycle> {
    return this.api.post<AdmissionCycle>(`${AdmissionService.PATH}/cycles`, request);
  }

  updateCycle(publicId: string, request: AdmissionCycleRequest): Observable<AdmissionCycle> {
    return this.api.put<AdmissionCycle>(`${AdmissionService.PATH}/cycles/${publicId}`, request);
  }

  /** Opens an intake for applications, or closes it. */
  setCycleOpen(publicId: string, open: boolean): Observable<AdmissionCycle> {
    return this.api.put<AdmissionCycle>(
      `${AdmissionService.PATH}/cycles/${publicId}/open`, null, { open });
  }

  // ---- Applications -----------------------------------------------------

  search(query: AdmissionQuery = {}): Observable<Page<AdmissionApplication>> {
    return this.api.get<Page<AdmissionApplication>>(`${AdmissionService.PATH}/applications`, {
      filter: this.filterFor(query),
      cyclePublicId: query.cyclePublicId,
      programPublicId: query.programPublicId,
      offset: query.offset ?? 0,
      limit: query.limit ?? 25,
      orderBy: query.orderBy ?? 'createdTime',
      orderDirection: query.orderDirection ?? 'DESC',
    });
  }

  count(query: AdmissionQuery = {}): Observable<number> {
    return this.api.get<number>(`${AdmissionService.PATH}/applications/count`, {
      filter: this.filterFor(query),
      cyclePublicId: query.cyclePublicId,
      programPublicId: query.programPublicId,
    });
  }

  /** How many applications sit at each stage of one intake. */
  funnel(cyclePublicId?: string): Observable<AdmissionFunnel> {
    return this.api.get<AdmissionFunnel>(`${AdmissionService.PATH}/funnel`, { cyclePublicId });
  }

  findById(publicId: string): Observable<AdmissionApplication> {
    return this.api.get<AdmissionApplication>(
      `${AdmissionService.PATH}/applications/${publicId}`);
  }

  create(request: AdmissionApplicationRequest): Observable<AdmissionApplication> {
    return this.api.post<AdmissionApplication>(
      `${AdmissionService.PATH}/applications`, request);
  }

  update(publicId: string, request: AdmissionApplicationRequest):
      Observable<AdmissionApplication> {
    return this.api.put<AdmissionApplication>(
      `${AdmissionService.PATH}/applications/${publicId}`, request);
  }

  /** Files the application, which is what makes the rest of the form required. */
  submit(publicId: string): Observable<AdmissionApplication> {
    return this.api.post<AdmissionApplication>(
      `${AdmissionService.PATH}/applications/${publicId}/submission`, null);
  }

  decide(publicId: string, request: ApplicationDecisionRequest):
      Observable<AdmissionApplication> {
    return this.api.post<AdmissionApplication>(
      `${AdmissionService.PATH}/applications/${publicId}/decision`, request);
  }

  /**
   * Takes the application out of the running.
   *
   * <p>A delete in name only: the row stays, closed, because an institution
   * that threw away withdrawn applications could not answer how many it had.
   */
  withdraw(publicId: string): Observable<AdmissionApplication> {
    return this.api.delete<AdmissionApplication>(
      `${AdmissionService.PATH}/applications/${publicId}`);
  }

  /**
   * The letter that goes with one application.
   *
   * <p>Rendered by the server from its own template, so this screen shows
   * exactly what the applicant will be sent.
   */
  letter(publicId: string): Observable<AdmissionLetter> {
    return this.api.get<AdmissionLetter>(
      `${AdmissionService.PATH}/applications/${publicId}/letter`);
  }

  // ---- Documents --------------------------------------------------------

  /** The checklist: what is asked for, and what has arrived. */
  documents(publicId: string): Observable<ApplicationDocument[]> {
    return this.api.get<ApplicationDocument[]>(
      `${AdmissionService.PATH}/applications/${publicId}/documents`);
  }

  /**
   * Takes a document in against one line of the checklist.
   *
   * <p>Multipart, and deliberately not through the JSON helper: the browser
   * sets the boundary on a FormData body, and a Content-Type we set ourselves
   * would be missing it.
   */
  uploadDocument(publicId: string, documentType: string, file: File,
                 documentNumber?: string): Observable<ApplicationDocument[]> {
    const body = new FormData();
    body.append('file', file);

    const query = new URLSearchParams({ documentType });
    if (documentNumber) {
      query.set('documentNumber', documentNumber);
    }
    return this.api.post<ApplicationDocument[]>(
      `${AdmissionService.PATH}/applications/${publicId}/documents?${query.toString()}`, body);
  }

  verifyDocument(documentPublicId: string, status: DocumentVerification, reason: string | null):
      Observable<ApplicationDocument[]> {
    return this.api.put<ApplicationDocument[]>(
      `${AdmissionService.PATH}/documents/${documentPublicId}/verification`,
      { status, reason: reason?.trim() ? reason.trim() : null });
  }

  removeDocument(documentPublicId: string): Observable<ApplicationDocument[]> {
    return this.api.delete<ApplicationDocument[]>(
      `${AdmissionService.PATH}/documents/${documentPublicId}`);
  }

  /**
   * The file itself.
   *
   * <p>Fetched rather than linked: a URL opened in a new tab carries no access
   * token, and the server is right to refuse it.
   */
  documentFile(documentPublicId: string): Observable<Blob> {
    return this.api.getBlob(
      `${AdmissionService.PATH}/documents/${documentPublicId}/file`);
  }

  // ---- Offers and enrolment ---------------------------------------------

  offers(publicId: string): Observable<AdmissionOffer[]> {
    return this.api.get<AdmissionOffer[]>(
      `${AdmissionService.PATH}/applications/${publicId}/offers`);
  }

  issueOffer(publicId: string, request: AdmissionOfferRequest): Observable<AdmissionOffer> {
    return this.api.post<AdmissionOffer>(
      `${AdmissionService.PATH}/applications/${publicId}/offers`, request);
  }

  acceptOffer(publicId: string): Observable<AdmissionOffer> {
    return this.api.post<AdmissionOffer>(
      `${AdmissionService.PATH}/applications/${publicId}/offers/acceptance`, null);
  }

  declineOffer(publicId: string, reason: string | null): Observable<AdmissionOffer> {
    return this.api.post<AdmissionOffer>(
      `${AdmissionService.PATH}/applications/${publicId}/offers/decline`,
      { reason: reason?.trim() ? reason.trim() : null });
  }

  /**
   * Turns an accepted offer into a student.
   *
   * <p>The one call that creates a student record from an admission, which is
   * why it answers with the student rather than with the application.
   */
  enrol(publicId: string, request: EnrolmentRequest): Observable<Student> {
    return this.api.post<Student>(
      `${AdmissionService.PATH}/applications/${publicId}/enrolment`, request);
  }

  /**
   * The filter behind the list.
   *
   * <p>The search box matches an application number or a name, which is what
   * somebody at a desk has in front of them.
   */
  private filterFor(query: AdmissionQuery): string | undefined {
    return fiqlAnd(
      { field: 'applicationNumber', value: query.search, contains: true },
      { field: 'stage', value: query.stage },
      { field: 'status', value: query.status },
    );
  }
}
