const fs = require('fs');
const path = require('path');

const MARKERS = [
    'pubspec.yaml',
    'settings.gradle.kts',
    'settings.gradle',
    'app/build.gradle.kts',
    'app/build.gradle',
    'package.json',
    'pyproject.toml',
    'requirements.txt',
    'setup.py',
    'index.html'
];

function hasAnyMarker(dir) {
    return MARKERS.some((m) => fs.existsSync(path.join(dir, m)));
}

function findProjectRoot(baseDir, maxDepth = 2) {
    if (!fs.existsSync(baseDir)) return baseDir;
    if (hasAnyMarker(baseDir)) return baseDir;

    function search(dir, depth) {
        if (depth > maxDepth) return null;
        let entries = [];
        try {
            entries = fs.readdirSync(dir, { withFileTypes: true });
        } catch {
            return null;
        }
        for (const entry of entries) {
            if (!entry.isDirectory()) continue;
            if (entry.name === '__MACOSX' || entry.name === 'node_modules' || entry.name === '.git') continue;
            const candidate = path.join(dir, entry.name);
            if (hasAnyMarker(candidate)) return candidate;
        }
        for (const entry of entries) {
            if (!entry.isDirectory()) continue;
            if (entry.name === '__MACOSX' || entry.name === 'node_modules' || entry.name === '.git') continue;
            const found = search(path.join(dir, entry.name), depth + 1);
            if (found) return found;
        }
        return null;
    }

    return search(baseDir, 1) || baseDir;
}

function detectProjectType(inputDir) {
    const root = findProjectRoot(inputDir);
    const exists = (p) => fs.existsSync(path.join(root, p));
    const wfDir = path.join(root, '.github/workflows');
    const hasWorkflow = fs.existsSync(wfDir) && fs.readdirSync(wfDir).some((f) => f.endsWith('.yml') || f.endsWith('.yaml'));

    if (exists('pubspec.yaml')) {
        return { type: 'flutter', label: 'Flutter (Dart)', root, hasWorkflow };
    }
    if (
        exists('settings.gradle.kts') ||
        exists('settings.gradle') ||
        exists('app/build.gradle.kts') ||
        exists('app/build.gradle') ||
        exists('gradlew')
    ) {
        return { type: 'android-gradle', label: 'Android Gradle (Kotlin/Java)', root, hasWorkflow };
    }
    if (exists('package.json')) {
        let entry = null;
        try {
            const pkg = JSON.parse(fs.readFileSync(path.join(root, 'package.json'), 'utf8'));
            entry = pkg.main || (exists('index.js') ? 'index.js' : null);
        } catch {}
        return { type: 'node', label: 'Node.js', root, entry, hasWorkflow };
    }
    if (exists('pyproject.toml') || exists('requirements.txt') || exists('setup.py')) {
        return { type: 'python', label: 'Python', root, hasWorkflow };
    }
    if (exists('index.html')) {
        return { type: 'static-web', label: 'Web Static / HTML', root, hasWorkflow };
    }
    return { type: 'unknown', label: 'Unknown Project', root, hasWorkflow };
}

module.exports = { detectProjectType, findProjectRoot };
