require('dotenv').config();
const { TelegramClient } = require('telegram');
const { StringSession } = require('telegram/sessions');
const { NewMessage } = require('telegram/events');
const { CallbackQuery } = require('telegram/events/CallbackQuery');
const { Button } = require('telegram/tl/custom/button');
const simpleGit = require('simple-git');
const axios = require('axios');
const AdmZip = require('adm-zip');
const fs = require('fs-extra');
const path = require('path');
const { detectProjectType } = require('./detectProject');

const apiId = parseInt(process.env.TELEGRAM_API_ID || '0', 10);
const apiHash = (process.env.TELEGRAM_API_HASH || '').trim();
const botToken = (process.env.TELEGRAM_BOT_TOKEN || '').trim();
const sessionStr = (process.env.TELEGRAM_SESSION || '').trim();

const githubToken = (process.env.GITHUB_TOKEN || '').trim();
const owner = (process.env.GITHUB_OWNER || '').trim();
const repo = (process.env.GITHUB_REPO || '').trim();
const branch = (process.env.GITHUB_BRANCH || 'main').trim() || 'main';

if (!apiId || !apiHash || !botToken) {
    console.error('[ERROR] TELEGRAM_API_ID, TELEGRAM_API_HASH, dan TELEGRAM_BOT_TOKEN wajib diisi di .env');
    process.exit(1);
}
if (!githubToken || !owner || !repo) {
    console.error('[ERROR] GITHUB_TOKEN, GITHUB_OWNER, dan GITHUB_REPO wajib diisi di .env');
    process.exit(1);
}

const client = new TelegramClient(new StringSession(sessionStr), apiId, apiHash, {
    connectionRetries: 5,
});

const WORKSPACE_DIR = path.join(__dirname, 'repo-workspace');
const TMP_DIR = path.join(__dirname, 'tmp-work');
const repoUrl = `https://x-access-token:${githubToken}@github.com/${owner}/${repo}.git`;
const git = simpleGit();

const githubApi = axios.create({
    baseURL: 'https://api.github.com',
    headers: {
        Authorization: `Bearer ${githubToken}`,
        Accept: 'application/vnd.github+json',
        'X-GitHub-Api-Version': '2022-11-28',
    },
    timeout: 30000,
});

const userStates = new Map();
const activeBuilds = new Map();

function escapeHtml(str = '') {
    return String(str)
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;')
        .replace(/'/g, '&#039;');
}

function escapeRegex(str = '') {
    return String(str).replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
}

function formatElapsed(ms) {
    const sec = Math.max(0, Math.floor(ms / 1000));
    const h = Math.floor(sec / 3600);
    const m = Math.floor((sec % 3600) / 60);
    const s = sec % 60;
    const p = (n) => String(n).padStart(2, '0');
    return h > 0 ? `${p(h)}:${p(m)}:${p(s)}` : `${p(m)}:${p(s)}`;
}

async function initWorkspace() {
    await fs.ensureDir(TMP_DIR);
    try {
        if (await fs.pathExists(path.join(WORKSPACE_DIR, '.git'))) {
            const wsGit = simpleGit(WORKSPACE_DIR);
            await wsGit.remote(['set-url', 'origin', repoUrl]);
            await wsGit.fetch('origin', branch);
            await wsGit.checkout(branch).catch(() => wsGit.checkout(['-B', branch, `origin/${branch}`]));
            await wsGit.reset(['--hard', `origin/${branch}`]);
        } else {
            await fs.remove(WORKSPACE_DIR);
            await git.clone(repoUrl, WORKSPACE_DIR, ['--branch', branch]);
        }
        console.log(`[SYSTEM] Workspace siap: ${owner}/${repo} (${branch})`);
    } catch (err) {
        console.error('[SYSTEM] Gagal init workspace:', err.message);
    }
}

function unwrapSingleRoot(extractDir) {
    const entries = fs.readdirSync(extractDir).filter((n) => n !== '__MACOSX');
    if (entries.length === 1) {
        const onlyPath = path.join(extractDir, entries[0]);
        if (fs.statSync(onlyPath).isDirectory()) {
            const tmpMove = `${extractDir}_unwrap`;
            fs.moveSync(onlyPath, tmpMove, { overwrite: true });
            fs.removeSync(extractDir);
            fs.moveSync(tmpMove, extractDir, { overwrite: true });
        }
    }
}

async function processDirectory(currentPath, rootPath, scope, findText, replaceText, editedFiles) {
    const entries = await fs.readdir(currentPath, { withFileTypes: true });
    const regex = new RegExp(escapeRegex(findText), 'g');
    const textExts = new Set(['.dart', '.kt', '.java', '.xml', '.gradle', '.yaml', '.yml', '.json', '.js', '.ts', '.html', '.css', '.txt', '.md', '.env']);

    for (const entry of entries) {
        if (['.git', 'node_modules', 'build', '.dart_tool', '__MACOSX'].includes(entry.name)) continue;
        const fullPath = path.join(currentPath, entry.name);
        if (entry.isDirectory()) {
            await processDirectory(fullPath, rootPath, scope, findText, replaceText, editedFiles);
        } else {
            const rel = path.relative(rootPath, fullPath).replace(/\\/g, '/');
            if (scope === 'manifest' && !rel.endsWith('AndroidManifest.xml')) continue;
            if (scope === 'gradle' && !rel.endsWith('.gradle') && !rel.endsWith('.gradle.kts')) continue;
            const ext = path.extname(entry.name).toLowerCase();
            if (!textExts.has(ext) && entry.name !== 'Dockerfile') continue;
            const content = await fs.readFile(fullPath, 'utf8');
            if (regex.test(content)) {
                const updated = content.replace(regex, replaceText);
                await fs.writeFile(fullPath, updated, 'utf8');
                editedFiles.push(rel);
            }
        }
    }
}

async function checkBuildStatus(chatId, commitSha, title = 'Build') {
    const jobKey = `${chatId}:${commitSha}`;
    if (activeBuilds.has(jobKey)) return;

    const startedAt = Date.now();
    const statusMsg = await client.sendMessage(chatId, {
        message: `⏳ Menunggu GitHub Actions untuk <code>${escapeHtml(commitSha.slice(0, 7))}</code>...\n⏱ Timer: <b>00:00</b>`,
        parseMode: 'html',
    });

    const timer = setInterval(async () => {
        try {
            const elapsed = formatElapsed(Date.now() - startedAt);
            const cur = activeBuilds.get(jobKey);
            if (!cur) return;
            await client.editMessage(chatId, {
                message: statusMsg.id,
                text: `⚙️ <b>${escapeHtml(title)}</b> (${cur.status})\nCommit: <code>${escapeHtml(commitSha.slice(0, 7))}</code>\n⏱ Timer: <b>${elapsed}</b>`,
                parseMode: 'html',
            }).catch(() => {});
        } catch {}
    }, 10000);

    activeBuilds.set(jobKey, { status: 'queued', startedAt });

    try {
        let runId = null;
        for (let i = 0; i < 36; i++) {
            await new Promise((r) => setTimeout(r, 5000));
            try {
                const res = await githubApi.get(`/repos/${owner}/${repo}/actions/runs`, {
                    params: { head_sha: commitSha },
                });
                const runs = res.data.workflow_runs || [];
                if (runs.length > 0) {
                    runId = runs[0].id;
                    activeBuilds.get(jobKey).status = runs[0].status;
                    break;
                }
            } catch {}
        }

        if (!runId) {
            clearInterval(timer);
            activeBuilds.delete(jobKey);
            return client.editMessage(chatId, {
                message: statusMsg.id,
                text: '❌ Tidak menemukan workflow run untuk commit tersebut.',
                parseMode: 'html',
            });
        }

        let completed = false;
        let conclusion = null;

        while (!completed) {
            await new Promise((r) => setTimeout(r, 12000));
            const res = await githubApi.get(`/repos/${owner}/${repo}/actions/runs/${runId}`);
            const st = res.data.status;
            conclusion = res.data.conclusion;
            activeBuilds.get(jobKey).status = st;
            if (st === 'completed') completed = true;
        }

        clearInterval(timer);
        activeBuilds.delete(jobKey);
        const totalTime = formatElapsed(Date.now() - startedAt);

        if (conclusion !== 'success') {
            return client.editMessage(chatId, {
                message: statusMsg.id,
                text: `❌ Build gagal (<b>${escapeHtml(conclusion || 'failed')}</b>) dalam <b>${totalTime}</b>.\nRun #${runId}`,
                parseMode: 'html',
            });
        }

        await client.editMessage(chatId, {
            message: statusMsg.id,
            text: `✅ Build sukses dalam <b>${totalTime}</b>! Mengambil artifact...`,
            parseMode: 'html',
        });

        const artRes = await githubApi.get(`/repos/${owner}/${repo}/actions/runs/${runId}/artifacts`);
        const artifacts = artRes.data.artifacts || [];
        if (!artifacts.length) {
            return client.sendMessage(chatId, { message: '⚠️ Build sukses, tapi tidak ada artifact.' });
        }

        const art = artifacts[0];
        const dl = await axios({
            url: art.archive_download_url,
            method: 'GET',
            responseType: 'arraybuffer',
            headers: { Authorization: `Bearer ${githubToken}` },
        });

        const zipPath = path.join(TMP_DIR, `artifact_${runId}.zip`);
        const outDir = path.join(TMP_DIR, `artifact_${runId}`);
        await fs.writeFile(zipPath, Buffer.from(dl.data));
        await fs.ensureDir(outDir);
        new AdmZip(zipPath).extractAllTo(outDir, true);

        const files = await fs.readdir(outDir);
        let sentApk = false;
        for (const f of files) {
            if (f.toLowerCase().endsWith('.apk')) {
                await client.sendFile(chatId, {
                    file: path.join(outDir, f),
                    caption: `📦 <b>${escapeHtml(f)}</b>\n⏱ Total: <b>${totalTime}</b>`,
                    parseMode: 'html',
                });
                sentApk = true;
            }
        }
        if (!sentApk) {
            await client.sendFile(chatId, {
                file: zipPath,
                caption: `📦 Artifact <code>${escapeHtml(art.name)}.zip</code>\n⏱ Total: <b>${totalTime}</b>`,
                parseMode: 'html',
            });
        }
        await fs.remove(zipPath).catch(() => {});
        await fs.remove(outDir).catch(() => {});
    } catch (err) {
        clearInterval(timer);
        activeBuilds.delete(jobKey);
        await client.sendMessage(chatId, { message: `❌ Error pantau build: ${err.message}` });
    }
}

async function handleZipBuild(chatId, msg) {
    const doc = msg.media?.document;
    const fileName = doc?.attributes?.find((a) => a.fileName)?.fileName || 'project.zip';
    if (!fileName.toLowerCase().endsWith('.zip')) {
        return client.sendMessage(chatId, { message: '⚠️ Kirim file berformat .zip' });
    }

    const stamp = Date.now();
    const zipPath = path.join(TMP_DIR, `upload_${stamp}.zip`);
    const extractDir = path.join(TMP_DIR, `extract_${stamp}`);

    await client.sendMessage(chatId, { message: `⬇️ Mengunduh <code>${escapeHtml(fileName)}</code>...`, parseMode: 'html' });
    const buf = await client.downloadMedia(msg, {});
    await fs.writeFile(zipPath, buf);

    await fs.ensureDir(extractDir);
    new AdmZip(zipPath).extractAllTo(extractDir, true);
    unwrapSingleRoot(extractDir);

    const detected = detectProjectType(extractDir);
    await initWorkspace();

    const wsGit = simpleGit(WORKSPACE_DIR);
    const savedWorkflowDir = path.join(TMP_DIR, `wf_backup_${stamp}`);
    const wsWorkflowDir = path.join(WORKSPACE_DIR, '.github', 'workflows');
    let hadWorkflow = false;
    if (await fs.pathExists(wsWorkflowDir)) {
        await fs.copy(wsWorkflowDir, savedWorkflowDir);
        hadWorkflow = true;
    }

    const entries = await fs.readdir(WORKSPACE_DIR);
    for (const entry of entries) {
        if (entry === '.git') continue;
        await fs.remove(path.join(WORKSPACE_DIR, entry));
    }

    await fs.copy(extractDir, WORKSPACE_DIR, { overwrite: true });
    if (!detected.hasWorkflow && hadWorkflow) {
        await fs.ensureDir(wsWorkflowDir);
        await fs.copy(savedWorkflowDir, wsWorkflowDir, { overwrite: true });
    }

    await wsGit.add(['-A']);
    await wsGit.addConfig('user.name', 'Bot Editor Flutter');
    await wsGit.addConfig('user.email', 'bot@local.invalid');
    const status = await wsGit.status();
    if (status.files.length === 0) {
        return client.sendMessage(chatId, { message: 'ℹ️ Tidak ada perubahan file dibanding repo.' });
    }

    await wsGit.commit(`Upload ${fileName} (${detected.type})`);
    await wsGit.push('origin', branch);

    const logRes = await wsGit.log({ n: 1 });
    const commitSha = logRes.latest.hash;

    await fs.remove(zipPath).catch(() => {});
    await fs.remove(extractDir).catch(() => {});
    await fs.remove(savedWorkflowDir).catch(() => {});

    await client.sendMessage(chatId, {
        message: `✅ Ter-push ke <code>${escapeHtml(owner)}/${escapeHtml(repo)}</code> (${escapeHtml(branch)})\nTipe: <b>${escapeHtml(detected.label)}</b>\nCommit: <code>${commitSha.slice(0, 7)}</code>`,
        parseMode: 'html',
    });

    await checkBuildStatus(chatId, commitSha, fileName);
}

client.addEventHandler(async (event) => {
    const msg = event.message;
    if (!msg || !msg.text) return;
    const chatId = msg.chatId.toString();
    const text = msg.text.trim();

    if (text === '/start' || text === '/menu') {
        return client.sendMessage(chatId, {
            message: `🤖 <b>Bot Editor Flutter</b>\nRepo: <code>${escapeHtml(owner)}/${escapeHtml(repo)}</code> (<code>${escapeHtml(branch)}</code>)\n\nKirim file <b>.zip</b> untuk unwrap & build, atau pilih menu:`,
            parseMode: 'html',
            buttons: [
                [Button.inline('📝 Edit / Replace ZIP', 'mode_edit')],
                [Button.inline('📊 Status Build Terbaru', 'latest_run')],
            ],
        });
    }

    const st = userStates.get(chatId);
    if (st?.mode === 'edit') {
        if (st.step === 'scope') {
            st.scope = text;
            st.step = 'find';
            return client.sendMessage(chatId, { message: 'Masukkan teks yang ingin dicari:' });
        }
        if (st.step === 'find') {
            st.find = text;
            st.step = 'replace';
            return client.sendMessage(chatId, { message: 'Masukkan teks pengganti:' });
        }
        if (st.step === 'replace') {
            st.replace = text;
            st.step = 'wait_zip';
            return client.sendMessage(chatId, { message: 'Sekarang kirim file .zip yang ingin diedit:' });
        }
    }
}, new NewMessage({}));

client.addEventHandler(async (event) => {
    const msg = event.message;
    if (!msg || !msg.media?.document) return;
    const chatId = msg.chatId.toString();
    const st = userStates.get(chatId);

    if (st?.mode === 'edit' && st.step === 'wait_zip') {
        userStates.delete(chatId);
        const stamp = Date.now();
        const inZip = path.join(TMP_DIR, `in_${stamp}.zip`);
        const dir = path.join(TMP_DIR, `ed_${stamp}`);
        const outZip = path.join(TMP_DIR, `out_${stamp}.zip`);
        await fs.writeFile(inZip, await client.downloadMedia(msg, {}));
        await fs.ensureDir(dir);
        new AdmZip(inZip).extractAllTo(dir, true);
        const edited = [];
        await processDirectory(dir, dir, st.scope, st.find, st.replace, edited);
        const z = new AdmZip();
        z.addLocalFolder(dir);
        z.writeZip(outZip);
        await client.sendFile(chatId, {
            file: outZip,
            caption: `✏️ Selesai edit (${edited.length} file diubah).`,
        });
        await fs.remove(inZip).catch(() => {});
        await fs.remove(dir).catch(() => {});
        await fs.remove(outZip).catch(() => {});
        return;
    }

    await handleZipBuild(chatId, msg);
}, new NewMessage({}));

client.addEventHandler(async (event) => {
    const data = event.data?.toString();
    const chatId = event.chatId?.toString();
    if (!chatId || !data) return;

    if (data === 'mode_edit') {
        userStates.set(chatId, { mode: 'edit', step: 'scope' });
        await event.answer({ message: 'Mode edit aktif' });
        return client.sendMessage(chatId, { message: 'Pilih scope: all, manifest, atau gradle' });
    }
    if (data === 'latest_run') {
        await event.answer({ message: 'Mengecek...' });
        const res = await githubApi.get(`/repos/${owner}/${repo}/actions/runs`, { params: { per_page: 1 } });
        const run = res.data.workflow_runs?.[0];
        if (!run) return client.sendMessage(chatId, { message: 'Belum ada workflow run.' });
        return client.sendMessage(chatId, {
            message: `📊 <b>${escapeHtml(run.name)}</b>\nStatus: <code>${run.status}</code> (${run.conclusion || '-'})\nCommit: <code>${run.head_sha.slice(0, 7)}</code>`,
            parseMode: 'html',
        });
    }
}, new CallbackQuery({}));

(async () => {
    await client.start({ botAuthToken: botToken });
    console.log('[BOT] Bot Editor Flutter aktif.');
    await initWorkspace();
})();
