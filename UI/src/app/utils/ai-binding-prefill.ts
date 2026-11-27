/**
 * Helpers to map AI / WebSocket {@code bindingData} into Angular form models.
 * Skips schema metadata and nested entity payloads.
 */
const META_KEYS = new Set([
  'parameters',
  'missingParams',
  'rawResponse',
  'fields',
  'onSuccess',
  'department',
  'event',
  'eventId',
  'group',
  'student',
  'needsUpdate',
  'item',
  'preselectedFeeId',
]);

export function isAiBindingMetaKey(key: string): boolean {
  return META_KEYS.has(key);
}

/** First non-empty scalar from binding for the given keys (order matters). */
export function firstAiScalar(binding: unknown, ...keys: string[]): string | number | boolean | null {
  if (!binding || typeof binding !== 'object') return null;
  const b = binding as Record<string, unknown>;
  for (const k of keys) {
    if (isAiBindingMetaKey(k)) continue;
    const v = b[k];
    if (v === undefined || v === null) continue;
    if (typeof v === 'object' && !Array.isArray(v)) continue;
    if (typeof v === 'string' && v.trim() === '') continue;
    if (typeof v === 'boolean' || typeof v === 'number') return v;
    if (typeof v === 'string') return v.trim();
  }
  return null;
}

/** Patch {@code target} keys from AI binding using [targetKey, ...sourceKeysInOrder] tuples. */
export function patchFormScalarsFromAiBinding(
  binding: unknown,
  target: Record<string, unknown>,
  mappings: ReadonlyArray<readonly [string, ...string[]]>
): void {
  if (!binding || typeof binding !== 'object' || !target) return;
  for (const entry of mappings) {
    const [targetKey, ...sourceKeys] = entry;
    const v = firstAiScalar(binding, ...sourceKeys);
    if (v !== null) {
      (target as any)[targetKey] = v;
    }
  }
}

/** Normalize notice-style priority to UI select labels. */
export function normalizeNoticePriority(raw: string | null): string | null {
  if (!raw) return null;
  const u = raw.trim().toUpperCase();
  const map: Record<string, string> = {
    LOW: 'Low',
    NORMAL: 'Normal',
    MEDIUM: 'Normal',
    HIGH: 'High',
    URGENT: 'Urgent',
    CRITICAL: 'Urgent',
  };
  return map[u] || (['Low', 'Normal', 'High', 'Urgent'].includes(raw.trim()) ? raw.trim() : null);
}
