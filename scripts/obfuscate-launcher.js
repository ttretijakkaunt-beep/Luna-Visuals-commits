const fs = require('node:fs');
const path = require('node:path');
const JavaScriptObfuscator = require('javascript-obfuscator');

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

function copyAndObfuscate(source, destination) {
  fs.mkdirSync(path.dirname(destination), { recursive: true });
  if (source.endsWith('.js')) {
    const input = fs.readFileSync(source, 'utf8');
    const result = JavaScriptObfuscator.obfuscate(input, options).getObfuscatedCode();
    fs.writeFileSync(destination, result, 'utf8');
    return;
  }
  fs.copyFileSync(source, destination);
}

function walk(source, relative = '') {
  for (const entry of fs.readdirSync(path.join(source, relative), { withFileTypes: true })) {
    const childRelative = path.join(relative, entry.name);
    const absolute = path.join(source, childRelative);
    if (entry.isDirectory()) walk(source, childRelative);
    else copyAndObfuscate(absolute, path.join(outputDir, childRelative));
  }
}

fs.rmSync(path.dirname(outputDir), { recursive: true, force: true });
walk(sourceDir);

const jsFiles = [];
function collect(directory) {
  for (const entry of fs.readdirSync(directory, { withFileTypes: true })) {
    const file = path.join(directory, entry.name);
    if (entry.isDirectory()) collect(file);
    else if (file.endsWith('.js')) jsFiles.push(file);
  }
}
collect(outputDir);
for (const file of jsFiles) {
  require('node:child_process').execFileSync(process.execPath, ['--check', file], { stdio: 'inherit' });
}
console.log(`Obfuscated ${jsFiles.length} launcher JavaScript files into ${path.relative(root, outputDir)}.`);
