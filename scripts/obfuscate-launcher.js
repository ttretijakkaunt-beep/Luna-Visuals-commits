const fs = require('node:fs');
const path = require('node:path');
const JavaScriptObfuscator = require('javascript-obfuscator');
const esbuild = require('esbuild');
const { minify: minifyHtml } = require('html-minifier-terser');

const root = path.resolve(__dirname, '..');
const sourceDir = path.join(root, 'src');
const outputDir = path.join(root, 'launcher-build', 'src');

const options = {
  compact: true,
  simplify: true,
  target: 'node',
  identifierNamesGenerator: 'hexadecimal',
  renameGlobals: false,
  renameProperties: false,
  transformObjectKeys: false,
  stringArray: true,
  stringArrayThreshold: 1,
  stringArrayRotate: true,
  stringArrayShuffle: true,
  stringArrayIndexShift: true,
  stringArrayEncoding: ['base64', 'rc4'],
  stringArrayWrap: true,
  splitStrings: true,
  splitStringsChunkLength: 6,
  numbersToExpressions: true,
  controlFlowFlattening: true,
  controlFlowFlatteningThreshold: 0.7,
  deadCodeInjection: true,
  deadCodeInjectionThreshold: 0.2,
  // selfDefending stays off: the staged files are packed verbatim into the
  // Electron app, and its startup integrity checks buy little against a
  // packaged Node target while risking update-related false positives.
  selfDefending: false,
  disableConsoleOutput: false,
  sourceMap: false
};

const htmlOptions = {
  collapseWhitespace: true,
  removeComments: true,
  removeScriptTypeAttributes: true,
  removeStyleLinkTypeAttributes: true
};

async function stageFile(source, destination) {
  fs.mkdirSync(path.dirname(destination), { recursive: true });
  if (source.endsWith('.js')) {
    const input = fs.readFileSync(source, 'utf8');
    const result = JavaScriptObfuscator.obfuscate(input, options).getObfuscatedCode();
    fs.writeFileSync(destination, result, 'utf8');
    return;
  }
  if (source.endsWith('.css')) {
    const input = fs.readFileSync(source, 'utf8');
    const result = esbuild.transformSync(input, { loader: 'css', minify: true });
    fs.writeFileSync(destination, result.code, 'utf8');
    return;
  }
  if (source.endsWith('.html')) {
    const input = fs.readFileSync(source, 'utf8');
    const result = await minifyHtml(input, htmlOptions);
    if (!result || !result.includes('<html')) throw new Error(`HTML minification produced an empty document: ${source}`);
    fs.writeFileSync(destination, result, 'utf8');
    return;
  }
  fs.copyFileSync(source, destination);
}

function collect(source, relative = '', files = []) {
  for (const entry of fs.readdirSync(path.join(source, relative), { withFileTypes: true })) {
    const childRelative = path.join(relative, entry.name);
    const absolute = path.join(source, childRelative);
    if (entry.isDirectory()) collect(source, childRelative, files);
    else files.push([absolute, path.join(outputDir, childRelative)]);
  }
  return files;
}

async function main() {
  fs.rmSync(path.dirname(outputDir), { recursive: true, force: true });
  const files = collect(sourceDir);
  for (const [source, destination] of files) await stageFile(source, destination);

  const jsFiles = [];
  function walk(directory) {
    for (const entry of fs.readdirSync(directory, { withFileTypes: true })) {
      const file = path.join(directory, entry.name);
      if (entry.isDirectory()) walk(file);
      else if (file.endsWith('.js')) jsFiles.push(file);
    }
  }
  walk(outputDir);
  for (const file of jsFiles) {
    require('node:child_process').execFileSync(process.execPath, ['--check', file], { stdio: 'inherit' });
  }
  const counts = { js: jsFiles.length, css: 0, html: 0, other: 0 };
  for (const [, destination] of files) {
    if (destination.endsWith('.js')) continue;
    if (destination.endsWith('.css')) counts.css++;
    else if (destination.endsWith('.html')) counts.html++;
    else counts.other++;
  }
  console.log(`Staged ${counts.js} obfuscated JS, ${counts.css} minified CSS, ${counts.html} minified HTML, ${counts.other} copied files into ${path.relative(root, outputDir)}.`);
}

main().catch(error => {
  console.error(`Launcher staging failed: ${error.message}`);
  process.exit(1);
});
