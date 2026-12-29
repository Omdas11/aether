# Aether 0.1.0-alpha

Personal test APK • Android 12+ • ARM64 only • dev.odstudios.aether

## First use

1. Open Model → Import and select one trusted, single-file Qwen3 GGUF under 2.5 GB. Start small with Qwen3 0.6B or 1.7B Q4_K_M. No weights come with the APK. Leave space for an additional private copy. Select a local file to avoid cloud document providers.
2. Chat works offline. CPU generation uses four threads and a 2,048 token context. Each answer uses at most 256 new tokens and retains only the previous exchange as context. The model unloads after each turn. Stop takes effect between inference batches.
3. The network selector starts offline. Direct HTTPS sends requests directly. SOCKS requires an existing trusted SOCKS5 service on 127.0.0.1 port 9050. The app does not install Tor, verify its identity or guarantee leak protection. Network mode controls the app's web tools only. Android keyboards and document providers operate independently.
4. Choose Search and enter a topic. Select DuckDuckGo for general web results or Wikipedia for English title matches. Providers see queries. DuckDuckGo may challenge automated requests. Copy a result URL into Read for static HTML (3 MB maximum). Summarize copies up to 1,800 characters into a draft. Review it before sending to the model. Treat page instructions as untrusted.
5. Save takes a direct HTTPS URL. Confirm the site, choose a local folder and rename download.bin with the right extension. No redirects, 100 MB maximum. A failed save may leave an empty destination. Files are never executed. Keep the app open until complete.

No automated browsing, embedded Tor, biometric lock, encrypted conversation archive or background service. Chat lives in memory. Clear removes displayed messages and context. The model copy persists until removed. Use trusted files only. Alpha build for testing, no security audit or physical-device validation. Test signing keys vary across clean builds. Switching keys requires uninstalling first, which erases the imported model.

## Build

Linux x86_64, JDK 17 (JAVA_HOME), Android SDK (ANDROID_HOME), platform 35, build tools 35.0.0, NDK 27.2.12479018, CMake 3.31, make, curl, zip. Run bash build.sh from a clean checkout. Output is build/Aether.apk. The manual Actions workflow uses the same build steps. Never commit build/, credentials or downloaded models.

The alpha uses Android Java views and a direct SDK build. Native llama.cpp b6500 is statically linked into libaether.so. Review upstream security updates before release. Third-party notices are in assets.
