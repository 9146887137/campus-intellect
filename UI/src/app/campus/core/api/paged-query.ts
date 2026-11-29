/**
 * The paging and sorting every list endpoint takes.
 *
 * One type rather than four copies: the four lists differ in what they filter
 * on, not in how they page.
 */
export interface PagedQuery {
  page?: number;
  size?: number;
  sortBy?: string;
  sortDirection?: 'ASC' | 'DESC';
}
