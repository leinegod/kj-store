#!/usr/bin/env node
import fs from "node:fs";
import path from "node:path";
import crypto from "node:crypto";
import { execFileSync } from "node:child_process";
import { fileURLToPath } from "node:url";

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const projectRoot = path.resolve(__dirname, "..");

function loadDotEnv(envPath) {
  if (!fs.existsSync(envPath)) return;
  const content = fs.readFileSync(envPath, "utf8");
  for (const rawLine of content.split(/\r?\n/)) {
    const line = rawLine.trim();
    if (!line || line.startsWith("#")) continue;
    const eqIndex = line.indexOf("=");
    if (eqIndex <= 0) continue;
    const key = line.slice(0, eqIndex).trim();
    let value = line.slice(eqIndex + 1).trim();
    if (
      (value.startsWith('"') && value.endsWith('"')) ||
      (value.startsWith("'") && value.endsWith("'"))
    ) {
      value = value.slice(1, -1);
    }
    if (!(key in process.env) || process.env[key] === "") {
      process.env[key] = value;
    }
  }
}

function parseArgs(argv) {
  const opts = {
    appId: "",
    apk: "",
    notes: "",
    tag: "",
    repo: "",
    catalog: "",
    dryRun: false,
    push: false,
    help: false,
  };
  for (let i = 0; i < argv.length; i++) {
    const arg = argv[i];
    switch (arg) {
      case "--app-id":
        opts.appId = argv[++i] ?? "";
        break;
      case "--apk":
        opts.apk = argv[++i] ?? "";
        break;
      case "--notes":
        opts.notes = argv[++i] ?? "";
        break;
      case "--tag":
        opts.tag = argv[++i] ?? "";
        break;
      case "--repo":
        opts.repo = argv[++i] ?? "";
        break;
      case "--catalog":
        opts.catalog = argv[++i] ?? "";
        break;
      case "--dry-run":
        opts.dryRun = true;
        break;
      case "--push":
        opts.push = true;
        break;
      case "-h":
      case "--help":
        opts.help = true;
        break;
      default:
        throw new Error(`未知参数: ${arg}`);
    }
  }
  return opts;
}

function printHelp() {
  console.log(`
KJ Store 一键发布工具

用法:
  node tools/publish.mjs --app-id <id> [--apk <path>] [--notes <text>] [--tag <tag>] [--dry-run] [--push]

示例:
  node tools/publish.mjs --app-id milk-frog-arena --notes "修复碰撞手感" --dry-run
  node tools/publish.mjs --app-id milk-frog-arena --apk "..\\milk-frog-arena\\release\\milk-frog-arena-v1.1.3.apk" --notes "首次上架" --push
  node tools/publish.mjs --app-id kj-store --notes "优化更新管理界面" --push
`);
}

function findAapt2() {
  if (process.env.AAPT2_PATH && fs.existsSync(process.env.AAPT2_PATH)) {
    return process.env.AAPT2_PATH;
  }
  const sdkRoot =
    process.env.ANDROID_HOME ||
    process.env.ANDROID_SDK_ROOT ||
    path.join(process.env.LOCALAPPDATA || "C:\\Users\\lenovo\\AppData\\Local", "Android", "Sdk");
  const buildToolsDir = path.join(sdkRoot, "build-tools");
  if (!fs.existsSync(buildToolsDir)) {
    throw new Error(`未找到 Android SDK build-tools 目录: ${buildToolsDir}，请在 .env 设置 AAPT2_PATH`);
  }
  const versions = fs
    .readdirSync(buildToolsDir)
    .filter((name) => fs.statSync(path.join(buildToolsDir, name)).isDirectory())
    .sort((a, b) => b.localeCompare(a, undefined, { numeric: true }));

  for (const ver of versions) {
    const candidate = path.join(buildToolsDir, ver, process.platform === "win32" ? "aapt2.exe" : "aapt2");
    if (fs.existsSync(candidate)) {
      return candidate;
    }
  }
  throw new Error(`在 ${buildToolsDir} 下未找到 aapt2 可执行文件`);
}

function inspectApk(aapt2Path, apkPath) {
  const output = execFileSync(aapt2Path, ["dump", "badging", apkPath], {
    encoding: "utf8",
    maxBuffer: 10 * 1024 * 1024,
  });

  const pkgMatch = output.match(/package:\s*name='([^']+)'\s+versionCode='([^']+)'\s+versionName='([^']+)'/);
  if (!pkgMatch) {
    throw new Error("无法从 aapt2 输出中解析 package / versionCode / versionName");
  }
  const minSdkMatch = output.match(/(?:minSdkVersion|sdkVersion):'([^']+)'/);

  const stat = fs.statSync(apkPath);
  const hash = crypto.createHash("sha256");
  hash.update(fs.readFileSync(apkPath));
  const sha256 = hash.digest("hex");

  return {
    packageName: pkgMatch[1],
    versionCode: Number.parseInt(pkgMatch[2], 10),
    versionName: pkgMatch[3],
    minSdk: minSdkMatch ? Number.parseInt(minSdkMatch[1], 10) : 26,
    sizeBytes: stat.size,
    sha256,
  };
}

function formatBeijingTimestamp(date = new Date()) {
  const pad = (n) => String(n).padStart(2, "0");
  const tzOffsetMs = 8 * 60 * 60 * 1000;
  const local = new Date(date.getTime() + tzOffsetMs);
  const yyyy = local.getUTCFullYear();
  const mm = pad(local.getUTCMonth() + 1);
  const dd = pad(local.getUTCDate());
  const hh = pad(local.getUTCHours());
  const mi = pad(local.getUTCMinutes());
  const ss = pad(local.getUTCSeconds());
  return {
    iso: `${yyyy}-${mm}-${dd}T${hh}:${mi}:${ss}+08:00`,
    date: `${yyyy}-${mm}-${dd}`,
  };
}

async function ghRequest(url, options, token) {
  const headers = {
    Accept: "application/vnd.github+json",
    "User-Agent": "kj-store-publisher/1.0",
    "X-GitHub-Api-Version": "2022-11-28",
    Authorization: `Bearer ${token}`,
    ...(options.headers || {}),
  };
  const resp = await fetch(url, { ...options, headers });
  return resp;
}

async function ensureRelease(repo, tag, title, notes, token) {
  const getResp = await ghRequest(
    `https://api.github.com/repos/${repo}/releases/tags/${encodeURIComponent(tag)}`,
    { method: "GET" },
    token
  );
  if (getResp.status === 200) {
    return await getResp.json();
  }
  if (getResp.status !== 404) {
    const errText = await getResp.text();
    throw new Error(`查询 Release 失败 (${getResp.status}): ${errText}`);
  }

  const createResp = await ghRequest(
    `https://api.github.com/repos/${repo}/releases`,
    {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        tag_name: tag,
        name: title,
        body: notes || `发布 ${title}`,
        draft: false,
        prerelease: false,
      }),
    },
    token
  );
  if (!createResp.ok) {
    const errText = await createResp.text();
    throw new Error(`创建 Release 失败 (${createResp.status}): ${errText}`);
  }
  return await createResp.json();
}

async function uploadReleaseAsset(repo, release, apkPath, assetName, token) {
  const existingAsset = (release.assets || []).find((a) => a.name === assetName);
  if (existingAsset) {
    const delResp = await ghRequest(
      `https://api.github.com/repos/${repo}/releases/assets/${existingAsset.id}`,
      { method: "DELETE" },
      token
    );
    if (!delResp.ok && delResp.status !== 404) {
      throw new Error(`删除旧同名资产失败 (${delResp.status}): ${await delResp.text()}`);
    }
  }

  const uploadBase = release.upload_url.replace(/\{\?.*\}$/, "");
  const uploadUrl = `${uploadBase}?name=${encodeURIComponent(assetName)}`;
  const fileBuffer = fs.readFileSync(apkPath);

  const uploadResp = await ghRequest(
    uploadUrl,
    {
      method: "POST",
      headers: {
        "Content-Type": "application/vnd.android.package-archive",
        "Content-Length": String(fileBuffer.length),
      },
      body: fileBuffer,
    },
    token
  );
  if (!uploadResp.ok) {
    const errText = await uploadResp.text();
    throw new Error(`上传 APK 资产失败 (${uploadResp.status}): ${errText}`);
  }
  return await uploadResp.json();
}

async function main() {
  loadDotEnv(path.join(projectRoot, ".env"));
  const opts = parseArgs(process.argv.slice(2));
  if (opts.help || !opts.appId) {
    printHelp();
    process.exit(opts.help ? 0 : 1);
  }

  const configPath = path.join(__dirname, "apps-config.json");
  const config = JSON.parse(fs.readFileSync(configPath, "utf8"));
  const appMeta = config.apps?.[opts.appId] || {};
  const isStoreSelf = Boolean(appMeta.isStoreSelf || opts.appId === "kj-store");

  const repo = opts.repo || process.env.GITHUB_REPO || config.defaultRepo || "leinegod/kj-store";
  const catalogPath = opts.catalog
    ? path.resolve(opts.catalog)
    : process.env.PORTFOLIO_REPO_DIR
      ? path.join(process.env.PORTFOLIO_REPO_DIR, "store", "apps.json")
      : path.resolve(projectRoot, config.defaultCatalogPath);

  const apkPath = opts.apk
    ? path.resolve(opts.apk)
    : appMeta.defaultApkPath
      ? path.resolve(projectRoot, appMeta.defaultApkPath)
      : "";
  if (!apkPath) {
    throw new Error(`请通过 --apk 指定 APK 路径（apps-config.json 中未配置 ${opts.appId} 的默认路径）`);
  }
  if (!fs.existsSync(apkPath)) {
    throw new Error(`APK 文件不存在: ${apkPath}`);
  }

  const aapt2Path = findAapt2();
  const meta = inspectApk(aapt2Path, apkPath);
  const tag = opts.tag || `${opts.appId}-v${meta.versionName}`;
  const assetName = `${opts.appId}-v${meta.versionName}.apk`;
  const ts = formatBeijingTimestamp();
  const notes = opts.notes || `更新至 v${meta.versionName} (build ${meta.versionCode})`;
  const simulatedUrl = `https://github.com/${repo}/releases/download/${tag}/${assetName}`;

  console.log("=== APK 元信息解析完成 ===");
  console.log(`作品 ID     : ${opts.appId}${isStoreSelf ? " (商店本体自更新)" : ""}`);
  console.log(`APK 路径    : ${apkPath}`);
  console.log(`目标仓库    : ${repo}`);
  console.log(`Release Tag : ${tag}`);
  console.log(`资产文件名  : ${assetName}`);
  console.log(`包名        : ${meta.packageName}`);
  console.log(`版本        : v${meta.versionName} (versionCode=${meta.versionCode})`);
  console.log(`最低 SDK    : API ${meta.minSdk}`);
  console.log(`体积        : ${meta.sizeBytes} bytes`);
  console.log(`SHA-256     : ${meta.sha256}`);
  console.log(`清单路径    : ${catalogPath}`);

  let catalog = { schemaVersion: 1, updatedAt: ts.iso, store: null, apps: [] };
  if (fs.existsSync(catalogPath)) {
    catalog = JSON.parse(fs.readFileSync(catalogPath, "utf8"));
    if (!Array.isArray(catalog.apps)) catalog.apps = [];
  }

  const applyUpdate = (downloadUrl) => {
    const nextCatalog = structuredClone(catalog);
    nextCatalog.schemaVersion = nextCatalog.schemaVersion || 1;
    nextCatalog.updatedAt = ts.iso;

    if (isStoreSelf) {
      nextCatalog.store = {
        name: appMeta.name || "KJ 商店",
        packageName: meta.packageName,
        versionCode: meta.versionCode,
        versionName: meta.versionName,
        downloadUrl,
        sha256: meta.sha256,
        sizeBytes: meta.sizeBytes,
        releasedAt: ts.date,
        releaseNotes: notes,
      };
    } else {
      const idx = nextCatalog.apps.findIndex((a) => a.id === opts.appId);
      const prev = idx >= 0 ? nextCatalog.apps[idx] : {};
      const entry = {
        id: opts.appId,
        name: prev.name || appMeta.name || opts.appId,
        tagline: prev.tagline || appMeta.tagline || "",
        description: prev.description || appMeta.description || "",
        packageName: meta.packageName,
        iconUrl: prev.iconUrl ?? appMeta.iconUrl ?? "",
        accentColor: prev.accentColor || appMeta.accentColor || "#2563EB",
        tags: Array.isArray(prev.tags) && prev.tags.length > 0 ? prev.tags : appMeta.tags || [],
        versionCode: meta.versionCode,
        versionName: meta.versionName,
        minSdk: meta.minSdk,
        downloadUrl,
        sha256: meta.sha256,
        sizeBytes: meta.sizeBytes,
        releasedAt: ts.date,
        releaseNotes: notes,
        sourceUrl: prev.sourceUrl || appMeta.sourceUrl || `https://github.com/${repo}`,
      };
      if (idx >= 0) {
        nextCatalog.apps[idx] = entry;
      } else {
        nextCatalog.apps.push(entry);
      }
    }
    return nextCatalog;
  };

  if (opts.dryRun) {
    const preview = applyUpdate(simulatedUrl);
    console.log("\n=== DRY-RUN 模式：将写入的清单节点预览（未发起网络请求、未改动文件）===");
    const targetNode = isStoreSelf
      ? preview.store
      : preview.apps.find((a) => a.id === opts.appId);
    console.log(JSON.stringify(targetNode, null, 2));
    return;
  }

  const token = process.env.GITHUB_TOKEN;
  if (!token) {
    throw new Error("缺少 GITHUB_TOKEN。请复制 .env.example 为 .env 并填入 Fine-grained Personal Access Token。");
  }

  const title = `${appMeta.name || opts.appId} v${meta.versionName}`;
  console.log(`\n[1/3] 正在创建/获取 Release: ${tag} ...`);
  const release = await ensureRelease(repo, tag, title, notes, token);

  console.log(`[2/3] 正在上传 APK 资产: ${assetName} ...`);
  const asset = await uploadReleaseAsset(repo, release, apkPath, assetName, token);
  const downloadUrl = asset.browser_download_url;
  console.log(`上传成功: ${downloadUrl}`);

  console.log(`[3/3] 正在更新清单: ${catalogPath} ...`);
  const updatedCatalog = applyUpdate(downloadUrl);
  fs.mkdirSync(path.dirname(catalogPath), { recursive: true });
  fs.writeFileSync(catalogPath, `${JSON.stringify(updatedCatalog, null, 2)}\n`, "utf8");

  if (opts.push) {
    const portfolioDir = path.dirname(path.dirname(catalogPath));
    console.log(`\n正在提交并推送 ${portfolioDir} ...`);
    execFileSync("git", ["-C", portfolioDir, "add", "store/apps.json"], { stdio: "inherit" });
    execFileSync(
      "git",
      ["-C", portfolioDir, "commit", "-m", `store: release ${opts.appId} v${meta.versionName}`],
      { stdio: "inherit" }
    );
    execFileSync("git", ["-C", portfolioDir, "push"], { stdio: "inherit" });
    console.log("已推送上线！稍等 GitHub Pages 刷新后，手机端下拉刷新 KJ 商店即可看到新版本。");
  } else {
    console.log("清单已更新到本地（未自动 git push）。如需立即上线请加 --push 参数。");
  }
}

main().catch((err) => {
  console.error(`\n[发布失败] ${err.message}`);
  process.exit(1);
});
