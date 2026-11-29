/**
 * Generates the COMPONENT rows campus-core needs to draw Campus Intellect's
 * menu when it frames this application.
 *
 * Run from the UI directory:
 *   node tools/generate-menu-seed.mjs
 *
 * The navigation tree in navigation.ts is the single source. The rail this
 * application draws on its own and the rail the shell draws around it are then
 * the same rail, and a section cannot be added to one and forgotten in the
 * other.
 *
 * Output goes into campus-core's db folder, because the rows belong to that
 * service's database.
 */
import { readFileSync, writeFileSync } from 'node:fs';
import { dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const here = dirname(fileURLToPath(import.meta.url));
const navFile = resolve(here, '../src/app/campus/core/nav/navigation.ts');
const outFile = resolve(
  here,
  '../../../../campus-core/campus-core/core/backend/src/main/resources/db/campus-core-seed-campus-menu.sql',
);

/** Where each module is served in local development. */
const MODULES = {
  campusIntellect: { route: 'campus', url: 'http://localhost:4300' },
  multiAgent: { route: 'multi-agent', url: 'http://localhost:5173' },
  documentBuilder: { route: 'document-builder', url: 'http://localhost:4400' },
};

const source = readFileSync(navFile, 'utf8');

// The tree is a plain literal, so it is read with a small parser rather than
// by importing TypeScript: this script runs under plain node, with no build.
const treeStart = source.indexOf('export const NAV_TREE');
if (treeStart < 0) {
  throw new Error('NAV_TREE not found in navigation.ts');
}
const treeBody = source.slice(treeStart, source.indexOf('\n];', treeStart));

const entryPattern = /\{\s*path:\s*'([^']+)',\s*label:\s*'([^']+)',\s*description:\s*'([^']+)',\s*icon:\s*'([^']+)'/g;

// Parents are the entries that open a `children:` array; everything between
// one parent and the next belongs to it.
const parents = [];
let current = null;
for (const line of treeBody.split('\n')) {
  const match = /path:\s*'([^']+)',\s*label:\s*'([^']+)',\s*description:\s*'([^']+)',\s*icon:\s*'([^']+)'/.exec(line);
  if (!match) continue;
  const [, path, label, description, icon] = match;
  const isParent = !line.trimStart().startsWith('{ path:');
  if (isParent) {
    current = { path, label, description, icon, children: [] };
    parents.push(current);
  } else if (current) {
    current.children.push({ path, label, description, icon });
  }
}

if (parents.length === 0) {
  throw new Error('No parents parsed from NAV_TREE');
}

const sq = (v) => `'${String(v).replace(/'/g, "''")}'`;

/**
 * The class list the shell needs on a menu icon.
 *
 * Two classes, not one. `icomoon` is what actually applies the icon font -
 * the theme declares `font-family: 'icomoon' !important` on that class alone -
 * and the second names the glyph. The shell renders ICON_NAME straight into
 * the element's class attribute, so both have to be in this one column.
 *
 * Without the first class the codepoint still resolves, the glyph is still in
 * the font, and every icon renders as an empty box, because the character is
 * drawn in the inherited text font instead.
 */
const iconClass = (name) => sq(`icomoon ${name}`);
const settings = (route, url, priority) =>
  `{"target":"iframe","route":"${route}","url":"${url}","priority":${priority}}`;

const lines = [];
lines.push(`-- =============================================================================
--  COMPONENT - the modules the shell offers, and the menu inside each one.
--
--  GENERATED FILE - do not edit.
--  Source:     campus-intellect/UI/src/app/campus/core/nav/navigation.ts
--  Regenerate: cd campus-intellect/UI && node tools/generate-menu-seed.mjs
--
--  Three levels:
--
--    IS_APPLICATION = 1   a module - a card in the application launcher.
--    IS_APPLICATION = 0   a group, or a page inside a group. These are the
--                         left-hand rail once the module is open.
--
--  A group has no SETTINGS of its own: it is a heading, not a destination, so
--  there is nothing for the shell to route to. Its pages carry the route.
--
--  Each page's SETTINGS is the shell's own way of saying "draw this one in an
--  iframe":
--
--    {"target":"iframe","route":"<shell route>","url":"<where it is served>"}
--
--  ModuleService reads that as it builds the menu and registers the route
--  itself, so no shell code has to know these products exist.
--
--  Routes are <module>/<group>/<page>. The first segment matters most: the
--  shell decides which module you are in from it, and then renders that
--  module's descendants as the rail.
--
--  DISPLAY_NAME and DETAILS hold label keys, not text. Module names live under
--  APP_NAME 'CORE'; Campus Intellect's live under 'CAMPUS_INTELLECT', which
--  the shell loads alongside its own.
--
--  ICON_NAME is a class in the icomoon font the shell bundles. A name the font
--  does not define renders as an empty box rather than falling back.
--
--  Apply with:
--    mysql -h 127.0.0.1 -u <user> -p 'CAMPUS-CORE' < campus-core-seed-campus-menu.sql
-- =============================================================================

DELETE FROM \`COMPONENT\` WHERE \`APPLICATION_NAME\` = 'CAMPUS';
`);

function moduleRow(name, labelKey, descKey, icon, route, url, priority) {
  return `
INSERT INTO \`COMPONENT\`
  (\`NAME\`, \`DISPLAY_NAME\`, \`DETAILS\`, \`APPLICATION_NAME\`, \`IS_APPLICATION\`,
   \`ENABLED\`, \`DELETED\`, \`TYPE\`, \`CATEGORY\`, \`ICON_NAME\`, \`SETTINGS\`, \`CREATOR\`, \`CREATION_TIME\`)
VALUES (${sq(name)}, ${sq(labelKey)}, ${sq(descKey)}, 'CAMPUS', 1, 1, 0, 'BOTH', 'APP', ${iconClass(icon)},
        ${sq(settings(route, url, priority))},
        'local-seed', NOW());
SET @module := LAST_INSERT_ID();
`;
}

function childRow(name, labelKey, descKey, icon, parentVar, settingsJson) {
  return `INSERT INTO \`COMPONENT\`
  (\`NAME\`, \`DISPLAY_NAME\`, \`DETAILS\`, \`PARENT_COMPONENT_ID_FK\`, \`APPLICATION_ID_FK\`,
   \`APPLICATION_NAME\`, \`IS_APPLICATION\`, \`ENABLED\`, \`DELETED\`, \`TYPE\`, \`CATEGORY\`,
   \`ICON_NAME\`, \`SETTINGS\`, \`CREATOR\`, \`CREATION_TIME\`)
VALUES (${sq(name)}, ${sq(labelKey)}, ${sq(descKey)}, ${parentVar}, @module,
        'CAMPUS', 0, 1, 0, 'BOTH', 'MENU', ${iconClass(icon)}, ${settingsJson}, 'local-seed', NOW());`;
}

const ci = MODULES.campusIntellect;
lines.push(moduleRow('campus-intellect', 'MOD_CAMPUS_INTELLECT', 'MOD_CAMPUS_INTELLECT_DESC',
  'graduation-cap-bold', ci.route, `${ci.url}/home/dashboard`, 10));

parents.forEach((parent, parentIndex) => {
  lines.push(`\n-- ${parent.label}`);
  // A group is a heading: no route, so the shell cannot navigate to it.
  lines.push(childRow(`campus-${parent.path}`, parent.label, parent.description,
    parent.icon, '@module', `'{"priority":${(parentIndex + 1) * 10}}'`));
  lines.push('SET @group := LAST_INSERT_ID();');
  parent.children.forEach((child, childIndex) => {
    const route = `${ci.route}/${parent.path}/${child.path}`;
    const url = `${ci.url}/${parent.path}/${child.path}`;
    lines.push(childRow(`campus-${parent.path}-${child.path}`, child.label, child.description,
      child.icon, '@group', sq(settings(route, url, (childIndex + 1) * 10))));
  });
});

const ma = MODULES.multiAgent;
lines.push(moduleRow('multi-agent', 'MOD_MULTI_AGENT', 'MOD_MULTI_AGENT_DESC',
  'robot-bold', ma.route, ma.url, 20));
lines.push(childRow('multi-agent-home', 'MOD_HOME', 'MOD_HOME_DESC', 'dashboard', '@module',
  sq(settings(`${ma.route}/home`, ma.url, 10))));

const db = MODULES.documentBuilder;
lines.push(moduleRow('document-builder', 'MOD_DOCUMENT_BUILDER', 'MOD_DOCUMENT_BUILDER_DESC',
  'file-text-bold', db.route, db.url, 30));
lines.push(childRow('document-builder-home', 'MOD_HOME', 'MOD_HOME_DESC', 'dashboard', '@module',
  sq(settings(`${db.route}/home`, db.url, 10))));

lines.push(`
SELECT ID, NAME, DISPLAY_NAME, IS_APPLICATION, PARENT_COMPONENT_ID_FK
  FROM \`COMPONENT\` WHERE \`APPLICATION_NAME\` = 'CAMPUS' ORDER BY ID;
`);

writeFileSync(outFile, lines.join('\n') + '\n', 'utf8');
const pageCount = parents.reduce((n, p) => n + p.children.length, 0);
console.log(`Wrote 3 modules, ${parents.length} groups and ${pageCount} pages to`);
console.log(`  ${outFile}`);
