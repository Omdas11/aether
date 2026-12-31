# Aether • Android 0.17.0

[Download Preview 0.15.0 (ARM64)](https://raw.githubusercontent.com/Omdas11/aether/v0.15.0-preview/dist/Aether-0.15.0-preview.apk) · [Alpha 0.6 (separate installation)](https://github.com/Omdas11/aether/releases/download/v0.6.0-alpha/Aether-0.6.0-alpha.apk) · [Release history](https://github.com/Omdas11/aether/releases)

Android 12 or newer. Aether starts offline. It runs Qwen3, Qwen2.5, Gemma 4 E2B, Gemma 3 IT and SmolLM2 Instruct locally, with no account and no bundled model.

## Offline tools

Tap **Tools** below the chat composer, or open **Offline tools** in the drawer. The sliders inside the composer still open the chat and web shortcuts. Search by tool name or tap the star inside a tool to pin it. The tools use local Android document pickers and work in airplane mode without a downloaded chat model. Choose files already on your device. Third-party file providers control their own connectivity.

- **PDF maker** fits up to 20 images onto A4 pages in order. Tap a page to reorder or remove it. Images are sampled to 1440 pixels on the long edge.
- **Compress image** adjusts JPEG quality. **Crop image** adjusts aspect ratio and position. Both limit the long edge to 3072 pixels. Preview changes before saving. JPEG flattens transparency onto white.
- **QR codes** creates PNGs and decodes gallery images locally with [ZXing Core 3.5.4](https://github.com/zxing/zxing) (Apache 2.0). Scanned text stays in the preview until copied.
- **Age calculator** compares two dates. **Font styles** offers 20 Unicode styles with a dedicated copy icon on each preview. Glyph coverage varies by device.
- **Encryption** uses AES-256-GCM with PBKDF2-HMAC-SHA256 (600,000 iterations). The AE01 format includes a random 16-byte salt and 12-byte IV followed by ciphertext and a 16-byte tag. Text uses UTF-8 and Base64. Files are limited to 8 MiB. Restore the original file extension when saving decrypted data. Keep your originals until you verify recovery. Hashing and educational encodings are separate from encryption.
- **File type** checks common signatures and reports possible mismatches. It cannot establish safety or fully classify container subtypes.
- **ZIP archives** packs up to 100 selected files or extracts into a new folder in a selected directory. Extraction stops at 500 entries, 24 path levels or 512 MiB. Canceled or failed exports can leave partial files.

## Developer

Open **Developer → Live logs** from the drawer or Settings. Filter by App, Model, Cloud or Errors. Pause freezes the viewer while recording continues. Clear deletes the entire history, including hidden rows. Recording defaults to off. When enabled, it keeps the latest 200 events in private app storage across restarts. Change capacity to 50, 200 or 500 events, or switch recording off. Reducing capacity discards older entries.

Events include app state, transfer outcomes, local inference times and token counts, cloud provider names and HTTP status codes. Imported filenames, remote model IDs, prompts, replies, URLs, credentials and raw errors are excluded. Aether does not upload logs or include them in chat backups.

Developer settings let you select the number of local inference threads up to the available core count, show timing in chat, keep the screen awake during local generation and record detailed progress. Thread changes apply to the next reply. **Developer → Allow screenshots** turns screenshot and recents-preview blocking off or back on; it is the same setting as Settings → Privacy, and credential forms, the passphrase sheet, the terminal and the Tor reader stay blocked either way.

Tap or hold a finished message to reveal the Copy icon and, for replies, Share. The selection icon opens a separate view for copying part of a message. Tap a code block for a code-only copy action. Share opens the Android chooser for the selected response, preserving the original Markdown.

## Model pricing and availability

The model picker prioritizes exact IDs with published free offers. Uncheck **Listed free only** to view other models. Pricing labels are a local reference and may change. A listed model may still be unavailable, or billed on your account. Fetching the list sends no test prompts. See [Gemini pricing](https://ai.google.dev/gemini-api/docs/pricing) and [Groq limits](https://console.groq.com/docs/rate-limits).

Open **Usage & Quota → Provider limits & balances** for the latest session reports, including rate-limit errors and provider consoles. Some providers omit remaining counts. OpenRouter's optional [key budget lookup](https://openrouter.ai/docs/api/reference/limits) checks the spending cap only. Local token counters cannot measure remaining account quota.

Tap the info icon beside any Generation setting for a short explanation.

## Workspace

Tap the menu in the upper left for New chat, your saved chats (tap to open, ••• to rename, pin, export or delete), Models, Connections, Usage & Quota, Tools, Profile and Settings. Tap the avatar for Profile, where you can add a profile photo from this device; it is stored only in Aether's private storage and never uploaded. Tap a chat title or its pencil in the drawer to rename it. The header palette switches between light and dark. In Settings choose Light, Dark or System appearance plus a theme variant, including the new Mint Light. Assistant replies render Markdown (headings, lists, tables, code blocks with copy) and LaTeX math as formatted Unicode, fully offline; the raw text stays copyable and exportable. Screenshot blocking defaults to on; turn it off in Developer → Allow screenshots or Settings → Privacy if you want captures and task previews. Display name, photo, theme and counters stay local. Live readings refresh about every 1.5 seconds in the foreground.

## Get started

1. Tap Offline to choose HTTPS or built-in Tor. Wait for Tor to establish a circuit before requesting a download. HTTPS uses Android’s active network.
2. Open Models. Pick a verified LiteRT-LM or Q4_K_M download from Hugging Face or import one trusted single-file GGUF under 2.5 GB. Keep the family name in imported filenames for prompt selection. Unknown filenames default to Qwen3. The catalog includes two abliterated Qwen3 variants with reduced refusal behavior. Allow notifications to see progress. Downloads require enough space for the old and new models until verification completes. Open Downloads to check available space and app size, pause or resume a transfer, delete a partial file or remove the installed model while keeping chats. A server that ignores a Range request restarts from zero.
3. Tap the model pill in the composer to switch between the downloaded local model and connected cloud models without losing the open chat. Choose a thinking limit beside it. Off skips Qwen3 thinking. Low, Medium, High, XHigh and Max allow up to 64, 128, 256, 512 and 1,024 thinking tokens. The model can stop early. These are local budgets, independent of any cloud reasoning service. Open Generation settings in the model menu or Settings to adjust temperature, repeat penalty, top K, top P and reply length. Replies run until the model stops or you tap Stop unless you set a custom token limit. The old 512-token maximum migrates to automatic length. Other saved limits are preserved. Long replies use a rolling context on compatible models, so earlier generated details may be lost. Settings are saved per local model. The repeat penalty defaults to 1.10 over the latest 128 tokens, including prompt context. Aether includes up to four recent local exchanges within a conservative 1,024-byte history budget, including role overhead.
4. Menu → Usage & Quota shows requests and input, thinking and output tokens by provider and by model, next to known free-tier quotas and the last remaining-quota headers a provider reported. Input includes formatting and previous context. Partial runs count after prompt processing. Model names and counts persist locally until reset. New chat saves the old conversation; saved chats sit in the left menu, one tap to open, ••• to rename, pin, delete or export.
5. Tap the device strip or open Profile → CPU & storage for a five-minute graph and session peak. Samples stay in memory while the activity exists. Storage shows available space, total app size including data, and the installed model size. Live readings include battery level, battery temperature where available, free RAM and process CPU averaged over available cores. GPU utilization requires readable Qualcomm KGSL counters. Aether performs inference on CPU.
6. Tap the sliders icon to open Tools. The current local and cloud chat adapters accept text only. File attachments are disabled. Set a default in Settings → Search provider. Choose DuckDuckGo, Wikipedia or Google Search grounding through an active Gemini model. Grounding can incur charges. Copy a result into Read for static HTML. Recap prepares a summary prompt. Review before sending. Save accepts direct HTTPS links up to 100 MB with confirmation. Search providers may challenge automated requests. General downloads do not follow redirects.

## Data and offline controls

Tap the power icon to block new Aether requests, cancel active network calls, pause model transfers and disconnect cloud sessions. Tap again to restore the last route, then select a saved connection to reconnect. Cold starts are offline. This is an app control, not an OS firewall. It cannot stop traffic already sent, remote sessions already running, the system VPN or other apps.

Profile → Backup & memory offers Protect with passphrase (AE01, PBKDF2-HMAC-SHA256 and AES-GCM) and explicitly unencrypted JSON or Markdown exports. Restore recognizes AE01 automatically. Keep your passphrase safe. Store backups in a private local folder. Restore merges matching IDs and counters, with a 32 MB import limit. Backups exclude model files, the profile photo and API settings. Text typed into chats or memory will still be included. Aether encrypts each chat and the memory note under Android Keystore in the no-backup directory. Migration removes each legacy preference after a successful encrypted readback. Previously exported files are unchanged. Uninstalling clears local data. Conversations discarded in older releases cannot be recovered.

## Gemma 4 and CPU tuning

Open **Models → Google · Gemma → Gemma 4 E2B**. Aether downloads the [2.48 GB LiteRT-LM file](https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm/blob/c6a1202a829ddd234650c1adaebfa7215c935c8b/gemma-4-E2B-it.litertlm) separately. You can also import that exact file offline. Aether checks the SHA-256 hash before replacing your one installed model. Allow additional storage for the runtime cache and keep other apps closed if RAM is low.

Gemma 4 uses [LiteRT-LM 0.20.0](https://developer.android.com/agents/skills/device-ai/litert/litert-lm/skill) for CPU text chat. It shares 4,096 tokens across saved instructions, bounded recent exchanges, your prompt and the reply. Try a new chat if the history is too long. Aether reuses the loaded engine while the app is foregrounded and creates a fresh conversation for each request. Existing GGUF models continue to use llama.cpp.

Tap **Threads** on the live device strip or open Developer settings. When no manual choice is saved, Aether counts the highest-frequency CPUs and falls back to four or fewer available cores. The next local reply uses your selection. The GPU reading is available under CPU & storage. CPU usage averages all cores, so four busy threads can show about 50% on an eight-core device. Android scheduling, memory bandwidth and heat can all affect throughput. Compare a second run of the same prompt after warm-up. The displayed tokens per second include loading and prompt processing.

The local library and cloud pickers group recognized model IDs by family. Search accepts names like Google or Alibaba. Family labels describe the model lineage. The selected provider handles billing and access.

## Connect a cloud service

Open Menu → Connections → Network and choose HTTPS or Tor. Then open Connections → Cloud. Aether starts offline and never creates a tunnel or provisions a server automatically. Opening an external browser uses that browser’s network policy.

**Remember on this device** is enabled by default for all 15 connection types. Enter each key once after upgrading. Earlier versions kept keys only in memory. Aether encrypts one connection per provider using Android Keystore and excludes it from backups. Anyone with access to the unlocked app can use a saved connection. Uncheck the option for a temporary session that leaves any previous saved connection intact.

Aether saves after a successful model list or notebook check. For fallback model lists, it waits for the first successful chat reply. Listing models does not guarantee free access. After reopening, enable your preferred route, select the provider and tap **Fetch models with saved key** or **Check saved notebook**. Use **Replace credentials** for expired tokens or a new endpoint. **Forget saved connection** removes local access without revoking the provider key.

- **Gemini** accepts an AI Studio key. Fetch models, select one supporting text generation and optionally choose Gemini in Search settings for Google grounding. Check AI Studio for quotas.
- **Groq** accepts a Groq API key. Select a chat-capable model. Limits and free access depend on the provider and your account.
- **OpenRouter** accepts an OpenRouter key and lists only $0 models: `:free` variants such as `nvidia/nemotron-3-ultra-550b-a55b:free` and `google/gemma-4-26b-a4b-it:free`, plus the `openrouter/free` auto-router. Free limits are 20 requests/min and 50/day (1,000/day after a one-time $10 credit purchase); no card is needed for the free plan.
- **SambaNova** accepts a SambaCloud key. The free tier applies while no payment method is linked (20 requests/day and 200,000 tokens/day per listed model, preview models for evaluation only).
- **Kilo Gateway** needs no account or key. Aether lists only its free models, `kilo-auto/free` first, at an anonymous limit of 200 requests/hour per IP. An optional account key adds usage tracking. Free routes may log prompts or train on them.
- **Requesty** accepts a free-account key (no card). Aether lists only the known free models, sharing 200 requests/day and 20/minute for new organizations.
- **Cloudflare Workers AI** accepts an API token with the Workers AI permission plus your account ID. Every account gets 10,000 free Neurons/day, resetting at 00:00 UTC; Workers Paid bills beyond that. Aether shows a known-model list and saves after the first successful reply.
- **OVH AI Endpoints** needs no account or key for its anonymous lane (2 requests/minute per IP and model, EU-hosted). Leave the key blank to stay free; a token switches to paid per-token billing.
- **Mistral** accepts a La Plateforme key, but API use is paid: the free Experiment plan includes no API usage.
- **NVIDIA NIM** accepts an `nvapi-` key for preview endpoints (about 40 requests/min, no card; phone verification may apply).
- **Z.ai GLM** accepts a Z.ai key; the GLM Flash models are $0. Other GLM models are paid, so check the model name before sending.
- **Custom API** accepts an OpenAI-compatible HTTPS base URL including any required path such as /v1 and an optional bearer token.
- **Cloudflare Tunnel** accepts an existing HTTPS URL for an OpenAI-compatible server behind your tunnel. Use a model API key or Cloudflare Access service credentials if required. Configure the Access policy on your server. Never enter a tunnel management token.
- **GitHub Codespaces** accepts an existing forwarded URL (https://NAME-PORT.app.github.dev) with its Codespace GITHUB_TOKEN. Use only your own trusted Codespace. A model server token can be supplied separately. See [GitHub port forwarding](https://docs.github.com/en/codespaces/developing-in-a-codespace/forwarding-ports-in-your-codespace).
- **Kaggle Notebook** accepts owner/notebook-slug and a Kaggle API token. Request a T4, cancel by session ID and refresh weekly accelerator usage. For Qwen3-8B chat and live hardware snapshots, follow the [private notebook setup](kaggle/README.md). Interactive sessions require manual cell execution. Batch jobs run automatically. Disconnecting leaves compute active.

For compatible servers, Aether fetches /models and sends non-streaming requests to /chat/completions. Gemini uses generateContent. Switching models keeps the open chat on this device; only the selected cloud session's own previous turn is sent with a new prompt, never your local history. Remaining quota appears only when providers expose supported rate-limit headers. Menu → Help explains setup. Only new prompts and one previous cloud exchange are sent. Local thinking limits are hidden during cloud chat. Provider-reported usage is counted when available. Disconnect and Offline end active connections while keeping saved credentials. Screenshots are disabled on credential forms and in the Tor reader.

Navigation is informed by the [Android Reply Material sample](https://github.com/android/compose-samples/tree/main/Reply). Native Android Views implement the layout. Manrope and Material Icons notices are in assets.

## AI workspace

Open the drawer → AI workspace → Deploy & run. Download a template for editing or submit a private Kaggle batch job. Supply a username and API token, or use the current Kaggle connection. A prompt or passage becomes part of the notebook source. Never submit secrets. For data jobs, enter a dataset reference such as owner/slug. Kaggle charges GPU quota where applicable. Use Refresh saved job status and Open in Kaggle to see results.

- Qwen generates an answer and writes answer.txt on GPU.
- Study summarizes a short passage on CPU.
- Data profiles the first CSV from a dataset on CPU.
- Speech transcribes the first WAV on GPU.
- Aether serves interactive chat and requires manual [Kaggle setup](kaggle/README.md).

## Terminal

Install and initialize Termux from its official distribution. In Aether open Terminal, copy the setup commands, run them in Termux and grant Aether the Run commands permission. Connect Termux starts a Python PTY in Termux through its official command service. The embedded xterm.js renderer uses a separate local WebView. No website or model can dispatch commands. Closing the panel ends the shell. Use tmux for longer sessions.

Termux uses its own permissions, storage and network regardless of Aether's network mode. Only grant the command permission to trusted apps. To disable integration revoke the permission, set allow-external-apps=false in ~/.termux/termux.properties and run termux-reload-settings. The separate basic shell still offers isolated one-shot commands and AI drafting.

## Direct HTTPS browser

Choose Connections → HTTPS, then AI workspace → Browser privacy. Normal allows JavaScript, third-party cookies and persistent storage in a separate WebView profile. Normal mode also supports file selection, full-screen media, desktop view and direct HTTPS downloads through Android Download Manager. These downloads can continue after closing Aether. Searches use Google. Clear cookies & cache signs you out but other storage may remain. Some websites require an external browser. Isolated uses DuckDuckGo for searches. This is a direct connection. Websites can see your public IP. The separate Tor browser remains available without switching to direct HTTPS.

In Isolated mode Android WebView displays pages with images, stylesheets and zoom. The built-in filter checks local ad and analytics domain rules and common tracking paths. It also blocks third-party cookies and sends Global Privacy Control and Do Not Track signals. The counter includes rejected and unavailable requests. Block lists cannot catch all first-party tracking or ads. JavaScript stays off. POST forms, accounts, downloads and dynamic sites may not work. No page content is passed to chat.

TLS protects requests and responses in transit to HTTPS servers with certificate and hostname checks. It does not hide traffic metadata, encrypt system DNS or protect data from the destination site. Only the configured browser traffic is covered. Tor-mode external links require confirmation before opening outside Aether.

## Device privacy and performance

Settings → Block screenshots and recents preview defaults to on; Developer → Allow screenshots is the same switch from the other side. Credential forms and Tor sessions stay protected independently. Copies carry Android’s sensitive clipboard flag. Diagnostics are opt-in. Only leftover cache partials are removed on startup.

GGUF weights are reused while each turn gets a fresh context. Aether frees weights on model replacement, backgrounding and memory pressure. ARM64 devices advertising both dot product and half-precision SIMD on all reported clusters load the optimized library. Other devices use the baseline. Slower updates on low-memory phones reduce redraw and sampling work. RAM suggestions are estimates. No speed gain has been measured on a Moto G40 Fusion.

## Private Tor browser

1. In **Settings → Tor / Privacy**, enable the reader. **Built-in Tor** is the default. Opening the enabled reader starts Aether’s Tor daemon once you have approved a domain. This switches the app network to Tor, pauses active transfers and waits for a circuit and a local SOCKS port. Select Offline to stop the shared daemon. App startup stays offline.
2. To use [Orbot](https://orbot.app/) instead, select **Orbot**, start it via **Open Orbot**, and confirm its SOCKS port (default `socks5h://127.0.0.1:9050`). Enable networking in Connections. Use HTTPS for the general route to avoid conflicts with the embedded daemon. Test connection checks only the local SOCKS greeting and cannot authenticate the listener. There is no automatic fallback.
3. Open the chat sliders → **Private Tor browser**. Enter a public HTTPS URL or a bare domain and tap Go. Onion destinations require prior approval in Tor / Privacy (56 base32 characters plus `.onion`). HTTP is allowed only for approved onion hosts. The content limit defaults to 8,000 characters and can be set from 1 to 32,000.
4. Tap **Reader & local AI**. Read the cleaned passage, then optionally ask the installed local model about it. A question uses only the displayed passage (up to 2,200 characters), with no previous answers or saved memory. The private answer limit is 768 tokens. Use Next for longer pages. Some inline styling is discarded conservatively, including text that might actually be visible.
5. Close the reader, leave the app or tap **Clear Tor session data** to cancel work and discard the private view. Back, Forward and Reload make fresh requests. The browser keeps up to 40 addresses in RAM. Tapping an eligible page link navigates through the selected Tor route. Navigation discards answers from the previous page. Settings and approved domains persist separately. Remove approvals individually.

Android’s Chromium-based System WebView renders a reconstructed document with headings, lists, tables, inline links and pinch zoom. Tap **Reader & local AI** for the length-limited plain text view and local questions. If WebView is unavailable Aether uses reader mode. Full Chrome features and Tor Browser fingerprinting protections are unavailable. Original scripts, styling, forms, remote images and other subresources are blocked. Chromium network loads are disabled. Only user-tapped validated links can return to the Tor fetcher. Websites, Tor software and Android components may retain traces. Each page gets a single SOCKS5 domain-name request with no direct fallback, redirects, cookies, credentials, JavaScript, subresources, attachments or disk cache. HTTP/1.x text responses must be UTF-8 compatible, uncompressed, at most 1,000,000 body bytes and received within 15 seconds. HTTPS uses platform certificate checks. The normal web client and external link handler reject onion hosts. Public HTTPS browsing is protected by these reader controls only inside the private browser.

The isolation boundary is application code in the Aether process. The private inference adapter can load the selected model and return inert text. It has no action dispatcher, browser, file tools, cloud API, transcript storage, diagnostics or backup path. Prompt delimiters cannot guarantee truthful answers or prevent all manipulation of model output. Never act on untrusted instructions. Managed strings may remain until garbage collection. Android keyboards, accessibility services and the proxy are separate trust boundaries. No independent security audit or device-level anonymity guarantee.

## Network boundaries

In Connections, use the Tor exit test to make an explicit request to check.torproject.org. A circuit alone does not verify every request. Tor applies to Aether’s web tools and model downloads only. Tailscale controls require a separately installed and authenticated Tailscale Android app. Connecting can replace an existing system VPN. Verify status and select an exit node in Tailscale if needed. HTTPS mode does not enforce VPN availability. Selecting Offline stops Aether’s Tor binding but does not disable the system VPN. Document providers and keyboards have independent network policies. No anonymity guarantee or physical-device leak test.

## Development

Linux x86_64 with JDK 25, ANDROID_HOME, platform 35, build tools 35.0.0, NDK 27.2.12479018, CMake 3.31, make, curl, unzip and zip. Run bash build.sh from a clean checkout. The manual Actions build creates a fresh test key. Never commit keys or model files. Packages built with different keys cannot update one another in place.

Native Android views, llama.cpp b6500 and Guardian Project tor-android 0.4.9.18.1. Dependencies are checked against pinned hashes. Physical device QA and security review remain pending. See assets for third-party notices.
