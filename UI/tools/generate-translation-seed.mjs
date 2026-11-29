/**
 * Generates the SQL that loads this application's labels into campus-core.
 *
 * Run from the UI directory:
 *   node tools/generate-translation-seed.mjs
 *
 * The output is written into campus-core's db folder, because that is the
 * service the rows belong to. Generating it rather than maintaining it by hand
 * is the point: the keys the code asks for and the rows core serves come from
 * one file, so a label cannot be added to one and forgotten in the other.
 */
import { readFileSync, writeFileSync } from 'node:fs';
import { dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const here = dirname(fileURLToPath(import.meta.url));
const keysFile = resolve(here, '../src/app/campus/core/i18n/translation.keys.ts');
const outFile = resolve(
  here,
  '../../../../campus-core/campus-core/core/backend/src/main/resources/db/campus-core-seed-multilingual-campus-intellect.sql',
);

const source = readFileSync(keysFile, 'utf8');

const appName = source.match(/TRANSLATION_APP_NAME\s*=\s*'([^']+)'/)?.[1];
if (!appName) {
  throw new Error('Could not read TRANSLATION_APP_NAME from translation.keys.ts');
}

// Each entry is `  KEY: 'text',` on one line. Quotes inside the text are
// escaped in the source as \' so the pattern stops at the closing quote.
const entries = [...source.matchAll(/^\s{2}(CI_[A-Z0-9_]+):\s*'((?:[^'\\]|\\.)*)',$/gm)].map(
  ([, key, text]) => [key, text.replace(/\\'/g, "'").replace(/\\\\/g, '\\')],
);

if (entries.length === 0) {
  throw new Error('No CI_* keys found in translation.keys.ts');
}

const sqlString = (value) => `'${value.replace(/'/g, "''")}'`;

const rows = entries
  .map(([key, text]) =>
    `  (${sqlString(key)}, ${sqlString(text)}, ${sqlString(text)}, 'en', 'PLATFORM', ${sqlString(appName)}, 0, NOW(), NOW())`,
  )
  .join(',\n');

const sql = `-- =============================================================================
--  MULTILINGUAL_CONFIGURATION - labels for Campus Intellect
--
--  GENERATED FILE - do not edit.
--  Source:    UI/src/app/campus/core/i18n/translation.keys.ts
--  Regenerate: cd UI && node tools/generate-translation-seed.mjs
--
--  Campus-core owns every word the Campus Intellect interface shows. The UI
--  asks for these at start-up with
--
--    POST /base/util/rest/MultiLingualConfiguration/getMultiLingualData
--    { "filters": [
--        { "labelType": "appName",      "operation": "IN",     "value": ["${appName}"] },
--        { "labelType": "languageType", "operation": "EQUALS", "value": "en" } ] }
--
--  and renders what comes back, so changing the wording is an UPDATE here
--  rather than a release of the application.
--
--  Filed under APP_NAME '${appName}', apart from core's own 'CORE' rows:
--  the two applications have separate vocabularies, and one must not quietly
--  overwrite a key of the other's.
--
--  To add a language, copy these rows with a different LANGUAGE_TYPE and
--  translate VALUE. DEFAULT_VALUE stays English - it is what the row fell back
--  from, and it is what makes an untranslated row obvious.
--
--  Idempotent: re-running replaces this application's rows for this language
--  rather than duplicating them.
--
--  Apply with:
--    mysql -h 127.0.0.1 -u <user> -p 'CAMPUS-CORE' < campus-core-seed-multilingual-campus-intellect.sql
-- =============================================================================

DELETE FROM \`MULTILINGUAL_CONFIGURATION\`
 WHERE \`APP_NAME\` = ${sqlString(appName)}
   AND \`LANGUAGE_TYPE\` = 'en';

INSERT INTO \`MULTILINGUAL_CONFIGURATION\`
  (\`LINGUAL_KEY\`, \`DEFAULT_VALUE\`, \`VALUE\`, \`LANGUAGE_TYPE\`, \`CATEGORY\`, \`APP_NAME\`,
   \`IS_DELETED\`, \`CREATED_TIME\`, \`MODIFIED_TIME\`)
VALUES
${rows};

SELECT COUNT(*) AS labels_loaded
  FROM \`MULTILINGUAL_CONFIGURATION\`
 WHERE \`APP_NAME\` = ${sqlString(appName)} AND \`LANGUAGE_TYPE\` = 'en';
`;

writeFileSync(outFile, sql, 'utf8');
console.log(`Wrote ${entries.length} labels for ${appName} to`);
console.log(`  ${outFile}`);
