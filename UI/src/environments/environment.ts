// This file can be replaced during build by using the `fileReplacements` array.
// `ng build` replaces `environment.ts` with `environment.prod.ts`.
// The list of file replacements can be found in `angular.json`.

/** Machine IP for mobile access - use your PC's IP when running ng serve --host 0.0.0.0 */
export const MACHINE_IP = '192.168.29.150';

/** API URL - uses MACHINE_IP so mobile can reach backend on same machine */
function getApiUrl(): string {
  if (typeof window !== 'undefined' && window.location?.hostname) {
    const host = (window.location.hostname === 'localhost' || window.location.hostname === '127.0.0.1')
      ? MACHINE_IP
      : window.location.hostname;
    // return `http://${host}:8081/campusIntellect`;
    return `http://localhost:8081/campusIntellect`;
  }
  // return `http://${MACHINE_IP}:8081/campusIntellect`;
  return `http://localhost:8081/campusIntellect`;
}

export const environment = {
  production: false,
  get apiUrl(): string {
    return getApiUrl();
  },
  /** Base URL for QR codes (e.g. http://192.168.29.150:4200) */
  get mobileBaseUrl(): string {
    // return `http://${MACHINE_IP}:4200`;
    return `http://localhost:4200`;
  },
  /** Separate Multi-Agent AI Platform UI (multiagent-ai/ui) */
  maipUiUrl: 'http://localhost:5173',
  maipPlatformPath: '/campusconfig',
  maipConfigPath: '/campusconfig',
};

