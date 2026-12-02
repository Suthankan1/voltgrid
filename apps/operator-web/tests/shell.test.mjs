import assert from "node:assert/strict";
import { readdirSync, readFileSync, statSync } from "node:fs";
import { createRequire } from "node:module";
import path from "node:path";
import { test } from "node:test";
import vm from "node:vm";

const require = createRequire(import.meta.url);
const ts = require("typescript");
const React = require("react");
const { renderToStaticMarkup } = require("react-dom/server");

const srcDir = path.resolve(new URL("../src", import.meta.url).pathname);
const cache = new Map();

function loadTsx(relPath, pathname = "/") {
  const absPath = path.resolve(srcDir, relPath);
  const key = `${absPath}:${pathname}`;
  if (cache.has(key)) return cache.get(key);
  const source = readFileSync(absPath, "utf8");
  const { outputText } = ts.transpileModule(source, {
    compilerOptions: {
      module: ts.ModuleKind.CommonJS,
      target: ts.ScriptTarget.ES2022,
      jsx: ts.JsxEmit.ReactJSX,
      esModuleInterop: true,
    },
  });
  const mod = { exports: {} };
  cache.set(key, mod.exports);
  const localRequire = id => {
    if (id.startsWith("./")) {
      const target = path.resolve(path.dirname(absPath), id);
      const file = statSync(`${target}.tsx`, { throwIfNoEntry: false }) ? `${target}.tsx` : `${target}.ts`;
      return loadTsx(path.relative(srcDir, file), pathname);
    }
    if (id.startsWith("@/")) {
      const target = path.resolve(srcDir, id.slice(2));
      const file = statSync(`${target}.tsx`, { throwIfNoEntry: false }) ? `${target}.tsx` : `${target}.ts`;
      return loadTsx(path.relative(srcDir, file), pathname);
    }
    if (id === "next/navigation") {
      return {
        usePathname: () => pathname,
        useRouter: () => ({ refresh() {}, push() {} }),
      };
    }
    return require(id);
  };
  const fn = vm.runInThisContext(`(function(exports, require, module) {\n${outputText}\n})`);
  fn(mod.exports, localRequire, mod);
  cache.set(key, mod.exports);
  return mod.exports;
}

const { MainContent } = loadTsx("components/shell/main-content.tsx");
const { PageHeader } = loadTsx("components/shell/page-header.tsx");

test("AppShell renders skip link, sidebar, top bar, and single main landmark", () => {
  const { AppShell } = loadTsx("components/shell/app-shell.tsx", "/");
  const html = renderToStaticMarkup(
    React.createElement(AppShell, null, React.createElement("h1", null, "Overview")),
  );
  assert.match(html, /class="skip-link" href="#main-content"/);
  assert.equal((html.match(/<main\b/g) ?? []).length, 1);
  assert.match(html, /<main id="main-content" tabindex="-1"/i);
  assert.match(html, /<aside aria-label="Workspace sidebar"/);
  assert.match(html, /<header /);
  assert.match(html, />Overview<\/h1>/);
});

test("Sidebar keeps collapse control above the scrollable nav and constrains height to the viewport", () => {
  const { Sidebar } = loadTsx("components/shell/sidebar.tsx", "/");
  const html = renderToStaticMarkup(React.createElement(Sidebar));

  assert.match(html, /md:h-dvh md:max-h-dvh/);
  assert.match(html, /md:overflow-hidden/);
  assert.match(html, /overscroll-contain/);
  const collapseIdx = html.indexOf('aria-label="Collapse sidebar"');
  const navIdx = html.indexOf('aria-label="Primary navigation"');
  assert.notEqual(collapseIdx, -1);
  assert.notEqual(navIdx, -1);
  assert.ok(collapseIdx < navIdx, "collapse control must stay above Primary navigation");
});

test("Sidebar renders approved Workspace and Support destinations without disabled Soon placeholders", () => {
  const { Sidebar } = loadTsx("components/shell/sidebar.tsx", "/");
  const html = renderToStaticMarkup(React.createElement(Sidebar));

  assert.match(html, /aria-label="VoltGrid overview"/);
  assert.match(html, />voltgrid\.</);
  assert.match(html, />Workspace<\/p>/);
  assert.match(html, />Support<\/p>/);
  assert.match(html, /aria-current="page"[^>]*href="\/"/);
  assert.match(html, /href="\/stations"[^>]*>.*Charging stations/);
  assert.match(html, /href="\/sessions"[^>]*>.*Charging sessions/);
  assert.match(html, /href="\/attention"[^>]*>.*Needs attention/);
  assert.match(html, /href="\/promotions"[^>]*>.*Promotions/);
  assert.match(html, /href="\/v2g"[^>]*>.*V2G \/ demand response/);
  assert.match(html, /href="\/tickets"[^>]*>.*Tickets/);
  assert.match(html, /href="\/gateway"[^>]*>.*Licensed\ gateway/);
  assert.match(html, /href="\/lankaqr"[^>]*>.*LANKAQR/);
  assert.match(html, /href="\/fleets"[^>]*>.*Fleets/);
  assert.match(html, /href="\/risk"[^>]*>.*Risk\ review/);
  assert.match(html, /href="\/sla"[^>]*>.*SLA\ analytics/);
  assert.match(html, /href="\/allowances"[^>]*>.*Allowances/);
  assert.match(html, /href="\/maintenance"[^>]*>.*Maintenance/);
  assert.match(html, /href="\/reimbursements"[^>]*>.*Reimbursements/);
  assert.match(html, /href="\/commissioning"[^>]*>.*Commissioning/);
  assert.match(html, /href="\/offline"[^>]*>.*Offline\ resilience/);
  assert.match(html, /href="\/compliance"[^>]*>.*Compliance/);
  assert.match(html, /href="\/settlement"[^>]*>.*Settlement/);
  assert.match(html, /href="\/smart-charging"[^>]*>.*Smart\ charging/);
  assert.match(html, /href="\/roaming"[^>]*>.*Roaming/);
  assert.match(html, /href="\/partners"[^>]*>.*Partners/);
  assert.match(html, /href="\/ocpi"[^>]*>.*OCPI/);
  assert.match(html, /href="\/plug-and-charge"[^>]*>.*Plug\ &amp;\ Charge/);
  assert.match(html, /href="\/privacy"[^>]*>.*Privacy/);
  assert.match(html, /href="\/refunds"[^>]*>.*Refunds/);
  assert.match(html, /href="\/host-sites"[^>]*>.*Host\ sites/);
  assert.match(html, /href="\/load-management"[^>]*>.*Load\ management/);
  assert.match(html, /href="\/tariffs"[^>]*>.*Tariffs/);
  assert.match(html, /href="\/solar-bess"[^>]*>.*Solar \/ BESS/);
  assert.match(html, /href="\/micromobility"[^>]*>.*Micromobility/);
  assert.match(html, /href="\/diagnostics"[^>]*>.*Diagnostics/);
  assert.match(html, /href="\/help"[^>]*>.*Help/);
  assert.doesNotMatch(html, />Soon<\/span>/);
  assert.doesNotMatch(html, /aria-disabled="true"/);
});

test("Sidebar highlights Charging stations on /stations and preserves context on station detail routes", () => {
  const { Sidebar: DirectorySidebar } = loadTsx("components/shell/sidebar.tsx", "/stations");
  const directoryHtml = renderToStaticMarkup(React.createElement(DirectorySidebar));
  assert.match(directoryHtml, /aria-current="page"[^>]*>.*Charging stations/);
  assert.doesNotMatch(directoryHtml, /aria-current="page"[^>]*href="\/"/);

  const { Sidebar: SessionSidebar } = loadTsx("components/shell/sidebar.tsx", "/stations/CP-1/sessions/TX-1");
  const sessionHtml = renderToStaticMarkup(React.createElement(SessionSidebar));
  assert.match(sessionHtml, /aria-current="page"[^>]*href="\/sessions"/);
  assert.doesNotMatch(sessionHtml, /aria-current="page"[^>]*href="\/"/);

  const { Sidebar: LegacySessionSidebar } = loadTsx("components/shell/sidebar.tsx", "/stations/CP-1/transactions/TX-1");
  const legacySessionHtml = renderToStaticMarkup(React.createElement(LegacySessionSidebar));
  assert.match(legacySessionHtml, /aria-current="page"[^>]*href="\/sessions"/);

  const { Sidebar: StationSidebar } = loadTsx("components/shell/sidebar.tsx", "/stations/CP-1");
  const stationHtml = renderToStaticMarkup(React.createElement(StationSidebar));
  assert.match(stationHtml, /data-context-active="true"[^>]*>.*Charging stations/);
  assert.doesNotMatch(stationHtml, /aria-current="page"/);
});

test("TopBar renders contextual breadcrumbs with single-decoded identifiers and refresh control", () => {
  const { TopBar: DirectoryTopBar } = loadTsx("components/shell/top-bar.tsx", "/stations");
  const directoryHtml = renderToStaticMarkup(React.createElement(DirectoryTopBar));
  assert.match(directoryHtml, /href="\/">Overview<\/a>/);
  assert.match(directoryHtml, /aria-current="page"[^>]*>Charging stations<\/span>/);

  const { TopBar: StationTopBar } = loadTsx("components/shell/top-bar.tsx", "/stations/CP%251");
  const stationHtml = renderToStaticMarkup(React.createElement(StationTopBar));
  assert.match(stationHtml, /<nav aria-label="Breadcrumb"/);
  assert.match(stationHtml, /href="\/">Overview<\/a>/);
  assert.match(stationHtml, /href="\/stations">Stations<\/a>/);
  assert.match(stationHtml, /aria-current="page"[^>]*>CP%1<\/span>/);
  assert.doesNotMatch(stationHtml, /Colombo Central/);
  assert.match(stationHtml, />Refresh data<\/span>/);

  const { TopBar: SessionTopBar } = loadTsx("components/shell/top-bar.tsx", "/stations/CP%251/sessions/TX%251");
  const sessionHtml = renderToStaticMarkup(React.createElement(SessionTopBar));
  assert.match(sessionHtml, /href="\/sessions">Charging sessions<\/a>/);
  assert.match(sessionHtml, /href="\/stations\/CP%251">CP%1<\/a>/);
  assert.match(sessionHtml, /aria-current="page"[^>]*>TX%1<\/span>/);
});

test("MobileNav renders menu trigger and hides dialog until opened", () => {
  const { MobileNav } = loadTsx("components/shell/mobile-nav.tsx", "/");
  const closedHtml = renderToStaticMarkup(React.createElement(MobileNav));
  assert.match(closedHtml, /aria-expanded="false"/);
  assert.match(closedHtml, />Open navigation <\/span>Menu/);
  assert.doesNotMatch(closedHtml, /role="dialog"/);
});

test("MainContent and PageHeader render semantic heading and porcelain tokens", () => {
  const mainHtml = renderToStaticMarkup(
    React.createElement(
      MainContent,
      null,
      React.createElement(PageHeader, {
        eyebrow: "Network",
        title: "Charging stations",
        description: "Monitor reported station connectivity.",
      }),
    ),
  );
  assert.match(mainHtml, /<main id="main-content"/);
  assert.match(mainHtml, /<h1[^>]*>Charging stations<\/h1>/);
  assert.match(mainHtml, /Monitor reported station connectivity\./);
});

test("route pages do not render duplicate nested main landmarks", () => {
  function walk(dir) {
    const entries = [];
    for (const entry of readdirSync(dir, { withFileTypes: true })) {
      const full = path.join(dir, entry.name);
      if (entry.isDirectory()) entries.push(...walk(full));
      else if (entry.name.endsWith(".tsx")) entries.push(full);
    }
    return entries;
  }

  const appFiles = walk(path.join(srcDir, "app", "(operator)"));
  for (const file of appFiles) {
    const content = readFileSync(file, "utf8");
    assert.doesNotMatch(content, /<main\b/, `${path.relative(srcDir, file)} should not define nested <main>`);
  }
});
