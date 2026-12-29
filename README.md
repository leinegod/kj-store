# KJ 商店（KJ Store）

个人 Android APK 应用商店，配套电脑端一键发布工具。

## 核心特点
- **自主选择更新**：所有新版本（包括 KJ 商店自身）仅推送到商店展示提醒，**绝不强制弹窗或自动安装**，你可以随时查看更新日志后决定是否升级，或继续打开当前版本。
- **零服务器成本**：目录清单托管在 GitHub Pages（`https://leinegod.github.io/store/apps.json`），APK 托管在公开 GitHub Releases（`leinegod/kj-store`），手机端免登录、免 Token。
- **安全校验**：下载完成后自动校验 `SHA-256`，不匹配会自动拦截并清理损坏文件。
- **国内网络友好**：设置页内置可开关、可自定义的 GitHub 下载加速镜像前缀（默认 `https://ghfast.top/`）。

## 首次配置（上架作品前只需做一次）

1. 在 GitHub 新建公开仓库：`https://github.com/leinegod/kj-store`。
2. 生成一个 Fine-grained Personal Access Token：
   - Repository access：仅选 `kj-store`
   - Permissions：`Contents` → `Read and write`
3. 复制 `.env.example` 为 `.env`（已被 `.gitignore` 忽略，不会提交到 Git），填入 `GITHUB_TOKEN`。
4. **重要**：请妥善备份本地 `keystore/kj-store-release.jks` 与 `keystore.properties`，确保未来 `KJ 商店` 每次都能平滑覆盖自更新。

## 日常一键发布工作流

### 演练检查（不联网、不改文件）
```powershell
.\tools\publish.ps1 -AppId milk-frog-arena -ApkPath "..\milk-frog-arena\release\milk-frog-arena-v1.1.3.apk" -Notes "优化操作手感" -DryRun
```

### 正式发布并推送目录上线
```powershell
.\tools\publish.ps1 -AppId milk-frog-arena -ApkPath "..\milk-frog-arena\release\milk-frog-arena-v1.1.3.apk" -Notes "优化操作手感" -Push
```

### 发布 KJ 商店自身新版本（触发手机端自更新提示）
1. 在 `app/build.gradle.kts` 中把 `versionCode` 加 1、更新 `versionName`。
2. 编译并复制到桌面手机共享文件夹：
   ```powershell
   .\tools\build-apk.ps1
   ```
3. 推送到商店：
   ```powershell
   .\tools\publish.ps1 -AppId kj-store -Notes "新增某某优化" -Push
   ```
4. 手机打开旧版 KJ 商店刷新，即可自主选择是否更新自己。
