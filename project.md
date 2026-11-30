# SELFACS — Project Status & Roadmap

> **Last updated:** 2026-11-30  
> **Repository:** https://github.com/faria2177/SELFACS  
> **Branch:** `main`  
> **Status:** Active development — not yet a verified stable release

এই ডকুমেন্টে SELFACS Android Code Studio প্রকল্পে কী কী কাজ যুক্ত হয়েছে, কোনগুলো আংশিক/যাচাই-বাকি এবং পরবর্তী কাজের তালিকা রাখা হয়েছে। প্রতিটি নতুন phase, feature, bug fix, test ও release-এর পর এই ফাইল আপডেট করতে হবে।

## 1. Project overview

SELFACS হলো Android Code Studio-ভিত্তিক Android IDE। মূল লক্ষ্য হলো Android ডিভাইস থেকেই code edit, project manage, AI-assisted development, Flutter/Dart source editing এবং Git/GitHub workflow ব্যবহার করা।

- Upstream project: [Android Code Studio](https://github.com/AndroidCSOfficial/android-code-studio)
- Imported upstream baseline: `24cf7fe1133c35ca3e18a8e30128435482e07709`
- Main Android module: `core:app`
- Current upstream package namespace: `com.tom.rv2ide` (SELFACS namespace migration এখনো করা হয়নি)
- Build toolchain: Gradle wrapper 9.8.2, JDK 21, Android SDK 37
- License: GPL-3.0-or-later; upstream license notices ও attribution অক্ষুণ্ণ রাখতে হবে।

## 2. Status legend

- [x] Repository-তে implementation/কোড যোগ করা হয়েছে।
- [~] আংশিক implementation আছে; পূর্ণ workflow, integration বা device validation বাকি।
- [ ] এখনো সম্পন্ন হয়নি।
- **Verified** মানে সংশ্লিষ্ট automated build/test বা বাস্তব device test সফল হয়েছে। শুধু code commit হওয়া Verified নয়।

## 3. Completed implementation (code present)

### 3.1 Repository foundation & branding
- [x] Android Code Studio source SELFACS repository-তে import করা।
- [x] Upstream baseline commit pin করা এবং upstream import script রাখা।
- [x] SELFACS launcher/app branding ও About website metadata যোগ করা।
- [x] Upstream README ও license/attribution সংরক্ষণ করা।
- [x] Upstream update metadata আলাদা রাখা; verified signed release না হওয়া পর্যন্ত fake release/update দেখানো বন্ধ রাখা।
- [x] Signing key/secret repository থেকে বাদ; CI debug build-এ standard debug signing ব্যবহার।
- [x] CI workflow-তে source preparation, JDK 21, Android SDK 37, tests, debug APK build ও artifact upload ধাপ যোগ।

### 3.2 Dashboard & diagnostics
- [x] Responsive dashboard actions এবং portrait/landscape layout adjustments।
- [x] Local read-only toolchain inventory ও Manage tools shortcut।
- [x] Recycled action long-click state fix।

### 3.3 AI provider extensions
- [x] Groq, OpenRouter, Z.AI/GLM এবং Alibaba Qwen-এর OpenAI-compatible HTTP transport যোগ।
- [x] User-entered model ID support।
- [x] নতুন provider credentials Android Keystore-backed encrypted storage-এ রাখার ব্যবস্থা।
- [x] Minimal prompt connection test; connection test-এ project context পাঠানো হয় না।
- [x] AI write scope current project-এ সীমিত করার ব্যবস্থা, bounded context ও heuristic secret filtering।
- [x] AI manager edit-এর আগে/পরে review ও user approval flow।
- [x] Complete-file fenced parser, bounded snapshot, sensitive path/conflict checks, atomic per-file write, backup ও conflict-aware undo।
- [x] Read-only Ask, Code Review, Project Analysis এবং pasted build-log modes।
- [x] Unit test source যোগ।

**সীমাবদ্ধতা:** secret filtering heuristic; কোনোভাবেই secret leak না হওয়ার নিশ্চয়তা নয়। Existing upstream provider credential storage আলাদা থাকতে পারে। Live provider validation ও বাস্তব ডিভাইস পরীক্ষা বাকি।

### 3.4 Flutter & Dart Studio
- [x] Flutter source-এর জন্য আলাদা workspace structure।
- [x] Flutter starter project: `pubspec.yaml`, `lib/main.dart`, widget test।
- [x] Project/file picker, file open/save এবং new file।
- [x] Sora-based text editor integration।
- [x] ZIP import/export-এ path validation, bounded archive size, conflict handling এবং sensitive/generated file exclusions।
- [x] Flutter analyze/test/debug APK-এর জন্য GitHub Actions workflow template তৈরি করার ব্যবস্থা।
- [x] Workspace unit test source যোগ।

**এখনো নেই/অসম্পূর্ণ:** Android app-এর ভেতরে Flutter SDK bundled নয়; Dart Analysis Server/LSP নেই; Flutter Actions workflow সরাসরি dispatch ও build log streaming নেই; Android device-এ end-to-end test বাকি। তাই এটিকে এখনই পূর্ণ Flutter IDE বলা যাবে না।

### 3.5 Git & GitHub Studio
- [x] Existing JGit local clone/commit/push/pull/branch features রাখা।
- [x] Git client navigation এবং uninitialized repo screen থেকে GitHub Studio entry।
- [x] Fine-grained GitHub Personal Access Token connect flow।
- [x] Token Android Keystore-backed EncryptedSharedPreferences-এ সংরক্ষণ।
- [x] GitHub account/repository list, remote branch list।
- [x] Repository workflows list ও manual workflow_dispatch।
- [x] Recent Actions run history।
- [x] Workflow artifacts list ও ZIP download via Android Storage Access Framework।
- [x] GitHub-এ repository create করার official web flow link।
- [x] Token log-এ না লেখা এবং artifact signed redirect host-এ token forward না করার ব্যবস্থা।
- [x] REST raw-array parsing ও encrypted storage dependency সংক্রান্ত follow-up fix commit।

**সীমাবদ্ধতা:** Fine-grained token-এর permission অনুযায়ী কাজ করবে। Repository creation এখনো app-এর ভিতরে API দিয়ে নয়, GitHub official web flow দিয়ে হয়। Build/device verification বাকি।

## 4. Pending work — priority roadmap

### P0 — Build stability & correctness
- [x] GitHub Actions run সফল (commit `7a9c575`, run 44253742681)।
- [x] GitHub Studio compile failure (`singleLine`) ও build script error ঠিক করা।
- [ ] GitHub API workflow list ও run list-এর response parsing live API response দিয়ে যাচাই করা।
- [~] Flutter workspace ও AI edit planner unit tests CI-তে pass; GitHub validation-এর আলাদা test coverage যাচাই বাকি।
- [~] Debug APK artifact তৈরি হয়েছে; ডিভাইসে install/launch test বাকি।
- [ ] Android 10/11, Android 13+ এবং Android 16-এ smoke test।
- [ ] Low RAM/storage ও network failure handling যাচাই।
- [ ] Build status, artifact link ও test evidence এই ফাইলে লিখে রাখা।

### P1 — Android Code Studio core usability
- [x] Bug (device): সব Android project sync fail — "Null extracted folder for artifact logger-runtime.aar"। কারণ: upstream `.gitignore`-এর জন্য `logger-runtime.aar` APK-তে ছিল না, অথচ IDE সেটা project-এ inject করত। Fix: CI-তে `:external:logwire:bundleReleaseAar` build করে asset-এ রাখা ও APK-তে আছে কিনা যাচাই; app-এ AAR না থাকলে/নষ্ট হলে inject বন্ধ ও stale ফাইল মুছে ফেলা।
- [x] Branding audit (ধাপ ১): সব ভাষার user-facing string-এ "Android Code Studio/AndroidCS/AndroidIDE" → SELFACS (license header ও upstream credit অপরিবর্তিত); About-এ upstream Telegram/email সরিয়ে GitHub Issues ও "Based on Android Code Studio"; Docs/help/crash-report/changelog লিংক SELFACS repo-তে; contributors পাতা upstream-এ (credit)।
- [x] Privacy: upstream (androidide.com)-এ usage statistics পাঠানো সম্পূর্ণ বন্ধ, আগের scheduled upload বাতিল, onboarding-এ stats slide বাদ, default opt-out।
- [ ] Branding ধাপ ২: icon/launcher ও screenshots যাচাই (device)।
- [~] Package/application ID migration — **২০২৬-১১-১৮ সিদ্ধান্ত: আপাতত `com.tom.rv2ide` রাখা হলো।** কারণ: Termux bootstrap-এর ৬৩০টা ফাইলে (৩০৯টা ELF binary) `/data/data/com.tom.rv2ide` prefix compiled; ID বদলালে terminal/JDK/Gradle ভাঙবে। ভবিষ্যৎ বিকল্প: (ক) same-length ID (যেমন `io.selfacs.ide`) + binary prefix patch, (খ) termux-packages দিয়ে নতুন prefix-এ bootstrap ও toolchain rebuild। ID বদলালে বর্তমান install-এ in-app update যাবে না।
- [ ] Project create/open/import/export এবং file tree workflow বাস্তব ডিভাইসে যাচাই।
- [ ] Editor tabs, syntax highlighting, search/replace, terminal, diagnostics ও language server integration regression test।
- [ ] Gradle sync/build/install/logcat workflow নির্ভরযোগ্য করা।
- [ ] Toolchain download/management, SDK/NDK/JDK availability ও storage permission UX যাচাই।
- [ ] Keyboard, touch, external keyboard এবং বিভিন্ন screen size-এ UI পরীক্ষা।

### P2 — AI Studio completion
- [x] Agent tools (ধাপ ১): AI নিজে `READ_FILE` / `LIST_DIR` / `SEARCH` দিয়ে project থেকে তথ্য নেয়, সর্বোচ্চ ৬ round, read-only; path project-এ সীমিত, hidden/build/secret ফাইল বাদ; edit-এর আগে ফাইল পড়ার নিয়ম। `AgentToolsTest`।
- [x] Agent ধাপ ২ক: শেষ Gradle build-এর output memory-তে রাখা (bounded, secrets redacted); AI panel-এ "Fix last build error" mode — error অংশ বের করে, উল্লেখিত ফাইল পড়ে, reviewed fix প্রস্তাব। `BuildErrorsTest`।
- [x] Agent ধাপ ২খ: fix apply হলে user অনুমতিতে একই Gradle task আবার চালানো (শুধু সাধারণ task নাম, কোনো arbitrary command নয়); fail করলে অনুমতি নিয়ে নতুন error দিয়ে আবার fix — সর্বোচ্চ ৩ বার। Fix-এর আগে open editor save, rebuild-এর আগে নয় (AI-এর পরিবর্তন যেন stale buffer-এ না মোছে)।
- [x] Agent ধাপ ৩ক: project-ভিত্তিক AI history (app-private storage, সর্বোচ্চ ৫০টি, project ফোল্ডারে নয়); History বোতাম, পুরোনো request আবার ব্যবহার, history মুছে ফেলা; app খুললে শেষ উত্তর দেখায়। `AIChatHistoryTest`।
- [x] Updater fix (v0.1.5): download progress UI main thread-এ।
- [x] Device bug: OpenRouter-এ "Failed after 2 attempts… check your API key" — আসল কারণ লুকানো ছিল। Fix: provider-এর error message (key মুছে) দেখানো, 404/400 ইত্যাদি retry না করা, শেষ error সহ বার্তা, সাধারণ সমস্যায় সমাধানের ইঙ্গিত (OpenRouter privacy/data policy, ভুল model ID, context বড়)। Reasoning-only/empty উত্তর আলাদা করে চেনা।
- [x] Device: logger fix কাজ করেছে — `Bulk_SMS_Sender_Pro` "CONFIGURE SUCCESSFUL"।
- [x] Multi-model providers: model ঘরে কমা দিয়ে একাধিক model; একটা ব্যর্থ হলে (429/404/5xx/timeout/খালি উত্তর) পরেরটা, key/billing/network-এ থামে। OpenRouter-এ "Choose free models" (public catalog থেকে free model, coder আগে, Select all); Test connection প্রতিটা model আলাদা পরীক্ষা করে ও ব্যর্থগুলো সরানোর অপশন। `ModelListTest`।
- [x] "Check all AI providers" (AI settings): সব configured provider ও প্রতিটা model সমান্তরালে পরীক্ষা, ✅/❌ ও সময়, ব্যর্থ model সরানো; ফল মনে রাখা হয়।
- [x] Auto-switch default চালু; ব্যর্থ হলে বাকি সব provider একে একে (সম্প্রতি কাজ করা আগে, ৩০ মিনিটের মধ্যে ব্যর্থ শেষে)।
- [x] DeepAI: যোগ করা হয়নি — official API-তে chat/text endpoint নেই, API-র জন্য Pro লাগে; "free chat" কোড অননুমোদিত internal endpoint ব্যবহার করে।
- [x] "Plan, then build" mode (Antigravity-ধাঁচের): AI read-only tools দিয়ে project দেখে plan দেয় (STEPS/FILES/RISKS/VERIFY); user plan edit/approve/revise করে; অনুমোদিত plan অনুযায়ী edit প্রস্তাব → আগের review; শেষে walkthrough ও "Build to verify" (fail করলে build-fix loop)। `AgentPlanTest`।
- [x] নতুন free provider (নিজের account, ধার করা credential নয়): "Google AI Studio (free · Gmail)" — Gemini OpenAI-compatible endpoint, key aistudio.google.com/apikey; "GitHub Models (free · GitHub)" — models.github.ai, fine-grained token (Models: Read)। "Choose models" key দিয়ে live model তালিকা আনে (Gemini: Flash আগে, embedding/tts/image বাদ; GitHub: low limit-tier আগে)। Antigravity OAuth পুনর্ব্যবহার করা হয়নি — Google ToS লঙ্ঘন ও account ban-এর ঝুঁকি।
- [x] Device bug: "Proposal rejected: Missing opening code fence" (free model ফরম্যাট ভাঙে)। Fix: parser নমনীয় — bold/backtick header ও path, relative path, fence-এর আগে ফাঁকা লাইন, ~~~/লম্বা fence, block-এর আশেপাশে লেখা; নিরাপত্তা অপরিবর্তিত। ফরম্যাট ভুল হলে AI-কে একবার সঠিক ফরম্যাটে আবার পাঠাতে বলা হয় (path/safety rejection-এ নয়)। EditPlanTest-এ নতুন test।
- [x] FreeLLMAPI (self-hosted router, ব্যক্তিগত ব্যবহার): নতুন provider "FreeLLMAPI (self-hosted · free)" — default `http://127.0.0.1:3001/v1/chat/completions` (Termux-এ `npm run dev`), unified `freellmapi-…` key; model `auto` / `auto:<chain>` / `fusion` / নির্দিষ্ট model। HTTP শুধু localhost ও private IPv4 (LAN 10/172.16/192.168, Tailscale 100.64/10)-এ, public host-এ HTTPS। "Choose models" `/v1/models?available=true` থেকে; `X-Routed-Via` দেখে কোন upstream model উত্তর দিল তা AI panel ও Test connection-এ দেখায়; read timeout 180s; router বন্ধ থাকলে Termux চালু করার ইঙ্গিত। Network security config-এ app-wide cleartext চালু (LAN IP range Android XML-এ দেওয়া যায় না)। `FreeLlmApiTest` (local JVM-এ ৫/৫ pass)। Device test বাকি।
- [x] AI Agent editor-এর ডান-নিচে ভাসমান বোতাম (user-এর চাওয়া জায়গা): চাপলে নিচ থেকে AI panel (৬০%/৯০% উচ্চতা toggle), উপরে code দেখা যায়; Back/✕ দিয়ে লুকায়, লুকালেও চলমান request চলতে থাকে। Drawer-এর পুরোনো AI entry-ও থাকে।
- [x] Device bug: ভাসমান AI বোতাম চাপলে কিছু হতো না। Fix: BottomSheetBehavior/anchor বাদ দিয়ে সাধারণ overlay panel ও বোতাম (উঁচু translationZ); বোতাম টেনে যেকোনো জায়গায় সরানো যায় (অবস্থান মনে রাখে, screen-এর বাইরে যায় না); panel খুলতে error হলে Toast-এ কারণ দেখায়।
- [x] Deep build-failure analysis: error-এর ধরন চেনা (compile, Gradle script, dependency, resource/AAPT, manifest, duplicate class, version mismatch, SDK/NDK missing, memory/dex, network) ও প্রতিটার নির্দিষ্ট নির্দেশনা; error-এর লাইনের ±৮ লাইন কোড (project-এর ভেতরে, secret বাদ) prompt-এ; "ROOT CAUSE:" দিয়ে শুরু। Build fail হলে "Fix with AI" snackbar → ভাসমান AI panel খুলে fix শুরু।
- [x] IDE-র কনফিগারেশন মেনে কোড: প্রতিটা project request-এ JDK, installed SDK platform/build-tools/NDK, project-এর Gradle/AGP/Kotlin/compileSdk/minSdk/targetSdk ও style (Kotlin/Java, Compose/XML, KTS/Groovy, version catalog) + নিয়ম (installed platform-এর বেশি নয়, version না বদলানো, style না বদলানো, অপ্রয়োজনীয় plugin নয়)। `DeepBuildAnalysisTest`।
- [x] Device crash (v0.1.18): অনেকক্ষণ inactive থাকার পর app আবার খুললে "Cannot get project directory" — Android process kill করার পর ChatFragment পুনরায় তৈরি হয় project খোলার আগেই। Fix: project path শুধু ব্যবহারের সময় পড়া হয়; project খোলা না হওয়া পর্যন্ত (৬০ সেকেন্ড) AI chat অপেক্ষা করে।
- [ ] Agent ধাপ ৩খ: streaming response; rate limit-এ Retry-After অনুযায়ী অপেক্ষা।
- [ ] প্রতিটি provider-এর real connection test ও model compatibility matrix।
- [ ] Streaming response, timeout, retry, rate-limit/quota এবং network error handling।
- [ ] Provider/model selector ও usage/error status UX উন্নত করা।
- [ ] AI edit review diff, accept/reject, undo ও multi-file conflict বাস্তব project-এ পরীক্ষা।
- [ ] Sensitive file exclusion/secret filtering আরও শক্ত করা; কোনো credential prompt/log-এ না যাওয়ার test।
- [ ] AI Studio settings, chat/session persistence এবং project context correctness যাচাই।
- [ ] User approval ছাড়া কোনো command/build/run যেন না হয়—security regression tests।

### P3 — Flutter/Dart Studio completion
- [ ] Dart Analysis Server/LSP integration।
- [ ] Flutter SDK setup/detection এবং SDK version management।
- [ ] Flutter project templates ও dependency management।
- [ ] In-app Flutter analyze/test/build trigger ও live log/result।
- [ ] GitHub Actions workflow dispatch এবং run/artifact status integration।
- [ ] APK download/install flow ও build failure diagnostics।
- [ ] Flutter app emulator/device run/debug workflow—যেখানে Android environment সমর্থন করে।
- [ ] Large project ZIP import/export performance ও SAF edge-case testing।

### P4 — GitHub Studio completion
- [ ] GitHub token permission validation ও clearer least-privilege guidance।
- [ ] Repository search/filter/sort এবং pagination।
- [ ] Branch switching/checkout ও remote branch comparison।
- [ ] Commit history/diff viewer।
- [ ] Pull request list, review ও create flow।
- [ ] Workflow run detail, step logs এবং cancel/rerun controls (যথাযথ permission সাপেক্ষে)।
- [ ] Artifact size, expiry ও download error handling।
- [ ] Token revoke/disconnect এবং account switching test।
- [ ] GitHub API rate-limit handling ও pagination tests।

### P5 — Reverse Engineering Studio (planned)
- [ ] APK picker ও safe read-only APK inspection।
- [ ] Package/version/SDK/permissions/components metadata report।
- [ ] APK ZIP structure, DEX, resources, native libraries ও assets inventory।
- [ ] JADX/decompiler integration feasibility, license ও device resource usage review।
- [ ] Manifest/resource viewer এবং exportable analysis report।
- [ ] কোনো APK স্বয়ংক্রিয়ভাবে execute/install না করা; analysis sandboxing ও safety controls।

### P6 — Release readiness
- [ ] Release application ID/package migration সম্পন্ন ও tested।
- [ ] Release signing key নিরাপদভাবে configure (কখনো repository-তে commit নয়)।
- [ ] Reproducible release build ও versioning।
- [ ] GPL-3.0-or-later compliance, upstream notices এবং third-party license report।
- [ ] Privacy/security review: tokens, AI prompts, source code transmission, logs ও local storage।
- [ ] Clean install, upgrade install, uninstall/reinstall test।
- [ ] Release notes, screenshots, known limitations এবং user documentation।
- [ ] Signed APK/AAB এবং verified release tag প্রকাশ।

## 5. Current CI/build status

- Verified commit: `7a9c575` (main)
- Workflow run: [Run 44253742681](https://github.com/faria2177/SELFACS/actions/runs/44253742681) — **success** (2026-11-18)
  - Upstream editor dependency build: সফল
  - AI edit planner + Flutter workspace unit tests: সফল
  - Debug APK assemble: সফল; artifact `SELFACS-debug-apks` (~258 MB, ARM64 + ARMv7)
- আগের failure-এর কারণ ও fix:
  - `core/app/build.gradle.kts`-এ newline-এর জায়গায় literal `\n` → ঠিক করা হয়েছে; duplicate `security-crypto` dependency সরানো।
  - `GitHubStudioFragment.kt`-এ `singleLine` unresolved → `setSingleLine(true)`।
- এখনো বাকি: APK বাস্তব ডিভাইসে install/launch test। Device test ছাড়া কোনো feature **Verified** নয়।


### Release signing
- [x] `selfacs-release.yml`: manual signed release workflow (assembleRelease, apksigner verify, SHA256SUMS, GitHub Release)।
- [x] Dry-run (temporary key) সফল: run 44277226745 — arm64-v8a ও armeabi-v7a release APK build ও sign হয়েছে।
- [x] Repository secrets যোগ করা হয়েছে: `SELFACS_KEYSTORE_BASE64`, `SELFACS_KEYSTORE_PASSWORD`, `SELFACS_KEY_PASSWORD`, `SELFACS_KEY_ALIAS`।
- Release cert SHA-256: `48:78:C6:1B:AC:FB:41:8E:3E:F9:71:E9:FB:17:35:99:5E:03:69:C9:29:71:A7:12:77:B1:9D:F8:35:6A:37:07`
- Signed release: [v0.1.0](https://github.com/faria2177/SELFACS/releases/tag/v0.1.0) (pre-release, run 44283501455, APK Signature v2, cert মিলেছে)।
- Debug release: [v0.1.0-debug.1](https://github.com/faria2177/SELFACS/releases/tag/v0.1.0-debug.1) (debug key)।
- [x] Auto-versioned release: tag ফাঁকা রাখলে পরের patch tag (v0.1.0 → v0.1.1); versionCode = 2000 + (M·10000 + m·100 + p)·10 (+1 armeabi-v7a)।
- [x] [v0.1.1](https://github.com/faria2177/SELFACS/releases/tag/v0.1.1) — versionCode 3010 (APK থেকে যাচাই), release notes commit থেকে।

### In-app updater (code present, device test বাকি)
- [x] GitHub Releases API থেকে নতুন stable tag খোঁজা (pre-release সহ), device ABI অনুযায়ী APK।
- [x] App চালু হলে "Update Available" dialog (Installed → Latest, View Update / Later)।
- [x] Updates স্ক্রিন: header, installed/latest কার্ড, Download & Install, What's New, GitHub link, Auto check toggle।
- [x] Download progress dialog; size + SHA-256 (SHA256SUMS.txt) + signing certificate যাচাই করে তবেই installer খোলা।
- [x] Dashboard-এ "Updates" action; upstream updater launch-এ বন্ধ।
- [x] `SelfacsVersionTest` CI-তে pass।
- [x] Device bug: "GitHub rate limit reached" — unauthenticated API 60/ঘণ্টা/IP, মোবাইল নেটওয়ার্কে shared IP। Fix: release workflow `update-feed` branch-এ `selfacs-update.json` (API-র মতো একই JSON) লেখে; app আগে raw.githubusercontent.com থেকে feed পড়ে, ব্যর্থ হলে API।
- [~] বাস্তব ডিভাইসে update flow: check/What's New কাজ করে (device screenshot); download→install পুরো flow যাচাই বাকি।

- Signing key কখনো repository-তে নয়; `.gitignore`-এ `*.jks`, `*.keystore`, `signing/`।

## 6. Definition of done

কোনো feature-কে **Complete & Verified** বলা যাবে কেবল যখন:
1. Implementation main branch-এ committed।
2. Relevant unit/instrumentation tests pass।
3. CI debug build সফল এবং APK artifact তৈরি।
4. বাস্তব Android device-এ সংশ্লিষ্ট user flow পরীক্ষা করা হয়েছে।
5. Known limitations ও test evidence এই `project.md`-এ নথিভুক্ত।

শুধু source code যোগ বা commit হলেই feature-কে verified বলা যাবে না।

## 7. Development rules

- প্রতিটি code change-এ সম্পূর্ণ file content বজায় রেখে পরিবর্তন করতে হবে; অসম্পূর্ণ snippet দিয়ে ফাইল replace করা যাবে না।
- শুধু প্রয়োজনীয় edited/added files পরিবর্তন করতে হবে।
- প্রতিটি phase শেষে tests/build চালিয়ে ফলাফল যাচাই করতে হবে।
- কোনো build/test না চালালে বা pending থাকলে সেটি স্পষ্টভাবে লিখতে হবে।
- Upstream license ও attribution সংরক্ষণ করতে হবে।
- API token, signing key, keystore password বা অন্য secret source code, commit, workflow log বা documentation-এ রাখা যাবে না।
- নতুন feature যোগের পাশাপাশি regression test করতে হবে এবং এই roadmap update করতে হবে।

---

**Next immediate action:** Run 44253742681-এর debug APK ডিভাইসে install করে launch, AI Studio, Flutter Studio ও GitHub Studio smoke test করা এবং ফলাফল এখানে লেখা; তারপর P1 package migration plan।
