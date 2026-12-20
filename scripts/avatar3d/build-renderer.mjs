// Builds a local canvas renderer, not the Vivian web application.
import { createRequire } from "node:module";
import { readFile, writeFile, mkdir } from "node:fs/promises";
import { fileURLToPath } from "node:url";
import path from "node:path";
import { execFileSync } from "node:child_process";

const here = path.dirname(fileURLToPath(import.meta.url));
const source = process.argv[2] && path.resolve(process.argv[2]);
if (!source) throw new Error("Usage: node scripts/avatar3d/build-renderer.mjs <path-to-vivian-web-checkout>");
const revision = execFileSync("git", ["-C", source, "rev-parse", "HEAD"], { encoding: "utf8" }).trim();
if (!revision.startsWith("de758c7")) throw new Error("Use the pinned Vivian web renderer revision de758c7");
const require = createRequire(path.join(source, "package.json"));
const versions = { three: "0.187.0", "@pixiv/three-vrm": "3.6.0", "@pixiv/three-vrm-animation": "3.6.0" };
for (const [name, version] of Object.entries(versions)) {
  const dir = path.join(source, "node_modules", ...name.split("/"));
  const pkg = JSON.parse(await readFile(path.join(dir, "package.json"), "utf8"));
  if (pkg.version !== version) throw new Error(`${name} installed version does not match ${version}`);
}
const out = path.resolve(here, "../../app/src/main/assets/avatar3d");
await mkdir(out, { recursive: true });
const bundle = await require("esbuild").build({
  entryPoints: [path.join(here, "stage.ts")],
  outfile: path.join(out, "stage.js"),
  absWorkingDir: source,
  tsconfig: path.join(source, "tsconfig.json"),
  bundle: true,
  format: "iife",
  platform: "browser",
  target: "chrome100",
  minify: true,
  metafile: true,
  legalComments: "inline",
  define: { "process.env.NODE_ENV": '"production"' },
  plugins: [{
    name: "pinned-vivian-web-engine",
    setup(build) {
      build.onResolve({ filter: /^vivian-web-engine\// }, args => ({
        path: path.join(source, "lib", args.path.split("/")[1] + ".ts"),
      }));
    },
  }],
});
const licenses = new Map();
for (const input of Object.keys(bundle.metafile.inputs)) {
  const file = path.resolve(source, input);
  const pieces = file.split(path.sep);
  const index = pieces.lastIndexOf("node_modules");
  if (index < 0) continue;
  const end = index + (pieces[index + 1]?.startsWith("@") ? 3 : 2);
  const folder = pieces.slice(0, end).join(path.sep);
  if (licenses.has(folder)) continue;
  const pkg = JSON.parse(await readFile(path.join(folder, "package.json"), "utf8"));
  let text;
  for (const filename of ["LICENSE", "LICENSE.md", "LICENSE.txt", "COPYING"]) {
    try { text = await readFile(path.join(folder, filename), "utf8"); break; } catch {}
  }
  if (!text) throw new Error("Missing distribution notice for " + pkg.name);
  licenses.set(folder, pkg.name + " " + pkg.version + "\n" + text);
}
await writeFile(path.join(out, "NOTICE.txt"), ["Vivian local 3D renderer; web source " + revision, ...licenses.values()].join("\n\n"));
