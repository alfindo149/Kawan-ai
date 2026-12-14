# GIA Local System Integration — Safe Audit

Date: 2026-12-14
Repository: alfindo149/Kawan-ai
Baseline: main (d03f2511f2a404d6a7c58ce433565998f831b551)
Working branch: gia/local-system-integration-safe

## Goal
Integrate a practical, dracin-inspired "GIA System" into the existing Android application without creating a second app, changing the installed package identity, losing user data, or depending on Gemini/Supabase.

## Confirmed baseline
- Android namespace and applicationId: `id.gia.assistant`.
- versionCode 6; versionName 1.2.0.
- MainActivity hosts the local HTML interface in a WebView and exposes GiaAutonomyEngine as the `GIA` JavaScript bridge.
- Existing modules include GiaAutonomyEngine, GiaControlBridge, GiaResearchScheduler/Worker, GiaLocalAnalysisScheduler/Worker, AutonomousActivity, LocalAiActivity, and GiaCryptoMarketScheduler/Worker.
- Local inference uses llama.cpp Android binding and a Qwen2.5-1.5B-Instruct Q4_K_M GGUF model. The app has a first-download path; after a verified model is stored locally, inference can run offline.
- Local state is split across SharedPreferences files/namespaces: `gia_autonomy_local` and `gia_control_local`. Model bytes are stored under app-private `filesDir/models`.
- Main manifest requests INTERNET, ACCESS_NETWORK_STATE, and POST_NOTIFICATIONS. INTERNET is currently needed for initial model download and network-backed research/market workers.
- The existing research scheduler requires NetworkType.CONNECTED and schedules periodic research. Therefore "fully offline" research can only analyze already stored material; fetching new web sources requires internet. No Gemini/Supabase service is needed for on-device inference, but this is not the same as no network permission.
- The main branch's Gradle config targets Android SDK 35, minSdk 24, arm64-v8a, Java/Kotlin 17, WorkManager 2.10.1, llama Android 0.1.1, and coroutines 1.9.0.

## Important findings / risks
1. Keep `applicationId id.gia.assistant`, signing key, and existing app data location unchanged for in-place updates. A separate test branch used a different package suffix (`id.gia.assistant.v2`) and is not an in-place update.
2. Do not merge or replace SharedPreferences keys blindly. Inventory keys and add a versioned migration that copies/validates data before any schema change.
3. The local research fetcher and crypto/market worker are network-backed. They must be explicitly disabled or made opt-in for a strict offline profile; preserve stored research and task data.
4. The background local analysis worker loads the 1.5B model in a worker with bounded context. On a 6 GB RAM phone this still needs real-device memory, thermal, battery, and process-lifecycle testing before automatic scheduling is enabled.
5. The model downloader and network research are the only intended network uses to audit first. Search results did not surface Gemini or Supabase references, but a full source audit is still required before claiming every remote dependency is removed.
6. MainActivity's WebView exposes a JavaScript interface. Keep the bridge limited to local, validated operations; do not add arbitrary file, shell, or URL execution methods.

## Integration sequence
1. Freeze baseline and preserve a recoverable APK/data backup; do not uninstall the installed app.
2. Inventory all SharedPreferences keys, files, model checksums, app signing configuration, and current release workflow.
3. Define a versioned local data repository and safe one-time migration for autonomy/control data without deleting source values.
4. Merge the system dashboard into the existing WebView UI and connect it to the existing native bridge.
5. Add the system features as bounded modules: profile/status, mission planner, progress/XP (non-medical and transparent), local memory/search, approval queue, and project task breakdown.
6. Connect local inference to these modules using structured prompts/results; do not claim the model self-trains. Learning means storing user-approved preferences, outcomes, and notes for retrieval/evaluation.
7. Provide two explicit modes: Offline (no network work; use stored knowledge) and Online Research (network fetch, still no Gemini/Supabase). Keep offline as default if user requests strict local operation.
8. Add safeguards: user approval for external actions, task cancellation, storage limits, model unload/release, and clear background-work status.
9. Build debug/release APK without changing package identity; verify signature compatibility and install as an update over the existing app.
10. Test offline startup, chat, mission state persistence, backup/restore, low-memory behavior, restart recovery, and no-network operation on the Vivo device before declaring release ready.

## Current status
This commit is an audit/planning checkpoint only. No production source files, application ID, existing data, model files, or release settings were changed. No new APK is claimed to have been built by this checkpoint.
