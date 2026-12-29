# Aether • Android 0.5.0 alpha

[Install the ARM64 test APK](https://github.com/Omdas11/aether/releases/download/v0.5.0-alpha/Aether-0.5.0-alpha.apk) · [Release history](https://github.com/Omdas11/aether/releases)

Android 12 or newer. Aether starts offline. It runs Qwen3 locally, with no account and no bundled model.

## Workspace

Tap the menu in the upper left for New chat, Models, Connections, Tools, Profile and Settings. Tap the initials for Profile. Select a theme and toggle live readings in Settings. Screenshots are enabled, so chats may be visible in screen captures and Android task previews. Display name, theme and counters stay local. Live readings refresh about every 1.5 seconds in the foreground.

## Get started

1. Tap Offline to choose HTTPS or built-in Tor. Wait for Tor to establish a circuit before requesting a download. HTTPS uses Android’s active network.
2. Open Models. Pick a verified Q4_K_M download from Hugging Face or import one trusted single-file Qwen3 GGUF under 2.5 GB. Allow notifications to see progress. Downloads require enough space for the old and new models until verification completes. Open Downloads to pause, resume or remove a partial file. A server that ignores a Range request restarts from zero.
3. Choose a thinking limit in the composer beside Models. Off skips Qwen3 thinking. Low, Medium, High, XHigh and Max allow up to 64, 128, 256, 512 and 1,024 thinking tokens. The model can stop early. These are local budgets, independent of any cloud reasoning service. A separate 256-token reply budget applies. Aether remembers one prior exchange for context.
4. Profile shows local model run counts and input, thinking and reply tokens since this update. Input includes formatting and previous context. Partial runs count after prompt processing. Model names and counts persist locally until reset. New chat saves the old conversation. Menu → Chat history lets you open it or use ••• to pin, delete or export.
5. Live profile readings include battery level, battery temperature where available, free RAM and process CPU averaged over available cores. GPU utilization requires readable Qualcomm KGSL counters. Aether performs inference on CPU.
6. Tap + to open Tools. Set a default in Settings → Search provider. Choose DuckDuckGo, Wikipedia or Google Search grounding through an active Gemini model. Grounding can incur charges. Copy a result into Read for static HTML. Recap prepares a summary prompt. Review before sending. Save accepts direct HTTPS links up to 100 MB with confirmation. Search providers may challenge automated requests. General downloads do not follow redirects.

## Data and offline controls

Tap the power icon to block new Aether requests, cancel active network calls, pause model transfers and disconnect cloud sessions. Tap again to restore the last route and re-enter API keys as needed. Cold starts are offline. This is an app control, not an OS firewall. It cannot stop traffic already sent, remote sessions already running, the system VPN or other apps.

Profile → Backup & memory manages a local-only instruction and plain JSON exports. Store backups in a private local folder. Restore merges matching IDs and counters, with a 32 MB import limit. Backups exclude model files and API settings. Text typed into chats or memory will still be included. Chat history uses private app storage, without separate app-level encryption. Uninstalling clears local data. Conversations discarded in older releases cannot be recovered.

## Connect a cloud service

Open Menu → Connections → Network and choose HTTPS or Tor. Then open Connections → Cloud. Aether starts offline and never creates a tunnel or provisions a server automatically. Opening an external browser uses that browser’s network policy.

- **Gemini** accepts an AI Studio key. Fetch models, select one supporting text generation and optionally choose Gemini in Search settings for Google grounding. Check AI Studio for quotas.
- **Groq** accepts a Groq API key. Select a chat-capable model. Limits and free access depend on the provider and your account.
- **Custom API** accepts an OpenAI-compatible HTTPS base URL including any required path such as /v1 and an optional bearer token.
- **Cloudflare Tunnel** accepts an existing HTTPS URL for an OpenAI-compatible server behind your tunnel. Use a model API key or Cloudflare Access service credentials if required. Configure the Access policy on your server. Never enter a tunnel management token.
- **GitHub Codespaces** accepts an existing forwarded URL (https://NAME-PORT.app.github.dev) with its Codespace GITHUB_TOKEN. Use only your own trusted Codespace. A model server token can be supplied separately. See [GitHub port forwarding](https://docs.github.com/en/codespaces/developing-in-a-codespace/forwarding-ports-in-your-codespace).
- **Kaggle Notebook** accepts owner/notebook-slug and a Kaggle API token. Check notebook status, then return to the card to open Kaggle or request an interactive T4 session. Confirm quota use before starting. Run cells and stop the session in Kaggle. Forgetting credentials does not close a remote session. Notebook status is separate from interactive GPU availability and live chat.

For compatible servers, Aether fetches /models and sends non-streaming requests to /chat/completions. Gemini uses generateContent. Switching to a selected model saves your previous chat and starts a fresh one. Remaining quota appears only when providers expose supported rate-limit headers. Menu → Help explains setup. Only new prompts and one previous cloud exchange are sent. Local thinking limits are hidden during cloud chat. Provider-reported usage is counted when available. No credentials are saved to disk. Use Disconnect or Offline to drop connections. Credentials can remain in memory until the process exits. Screenshots are disabled only on credential forms.

Navigation is informed by the [Android Reply Material sample](https://github.com/android/compose-samples/tree/main/Reply). Native Android Views implement the layout. Manrope and Material Icons notices are in assets.

## Network boundaries

In Connections, use the Tor exit test to make an explicit request to check.torproject.org. A circuit alone does not verify every request. Tor applies to Aether’s web tools and model downloads only. Tailscale controls require a separately installed and authenticated Tailscale Android app. Connecting can replace an existing system VPN. Verify status and select an exit node in Tailscale if needed. HTTPS mode does not enforce VPN availability. Selecting Offline stops Aether’s Tor binding but does not disable the system VPN. Document providers and keyboards have independent network policies. No anonymity guarantee or physical-device leak test.

## Development

Linux x86_64 with JDK 17, ANDROID_HOME, platform 35, build tools 35.0.0, NDK 27.2.12479018, CMake 3.31, make, curl, unzip and zip. Run bash build.sh from a clean checkout. The manual Actions build creates a fresh test key. Never commit keys or GGUF files. Packages built with different keys cannot update one another in place.

Native Android views, llama.cpp b6500 and Guardian Project tor-android 0.4.9.18.1. Dependencies are checked against pinned hashes. Physical device QA and security review remain pending. See assets for third-party notices.
