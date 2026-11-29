/**
 * What a browser can do with a file it has been handed.
 *
 * <p>Both of these take a blob rather than a URL, because every file in this
 * product is behind an access token: a link to the endpoint would open a tab
 * without one and be refused. The file is fetched through the API first, and
 * these put what came back in front of the reader.
 */

/** Opens the file in a new tab, for a look at it. */
export function openInTab(blob: Blob): void {
  const url = URL.createObjectURL(blob);
  window.open(url, '_blank');
  /* Released once the tab has taken its own copy. Revoking immediately would
     pull the file out from under a tab that has not finished loading it. */
  setTimeout(() => URL.revokeObjectURL(url), 60_000);
}

/**
 * Saves the file, under the name it was uploaded with.
 *
 * @param blob     what came back from the API
 * @param fileName the name to save it as; a fallback is used when it is unknown
 */
export function saveAs(blob: Blob, fileName: string | null): void {
  const url = URL.createObjectURL(blob);
  const link = document.createElement('a');

  link.href = url;
  link.download = fileName?.trim() ? fileName : 'document';
  link.style.display = 'none';

  document.body.appendChild(link);
  link.click();
  link.remove();

  URL.revokeObjectURL(url);
}
