## Aether 0.17.0 · Android 12+ ARM64

This signed build updates 0.16.1. Back up important chats before upgrading.

- New cloud providers in Connections → Cloud and the model picker: **Kilo Gateway** (no key needed, free models only, 200 requests/hour per IP), **Requesty** (free-account key, known free models, 200 requests/day), **Cloudflare Workers AI** (account ID + token, 10,000 free Neurons/day) and **OVH AI Endpoints** (anonymous, 2 requests/minute per IP and model). Kilo and OVH keys are optional; an OVH token switches to paid billing.
- Mistral is now labelled paid: its free Experiment plan includes no API usage.
- **Developer → Allow screenshots** turns screenshot and recents-preview blocking off or back on. Credential forms, the passphrase sheet, the terminal and the Tor reader stay blocked.

Host tests cover the new provider filtering, keyless connections and encrypted round trips for all 15 connection types. Physical Android testing and live provider verification remain pending.

## Aether 0.16.1 · Android 12+ ARM64

This signed build updates 0.16.0 and Preview 0.15.0. Back up important chats before upgrading.

- Removed the ChatGPT and OpenAI provider shortcuts.
- Choose AI workspace → Deploy & run to submit a private Kaggle batch job directly. Read the template descriptions or save the files for editing. Interactive model serving remains a separate setup.
- Open Terminal → Connect Termux for an interactive command line in Aether using your installed Termux environment. Follow the one-time Python and permission instructions in the app. Only trusted apps should have permission to run Termux commands.
- Normal mode opens direct HTTPS links in Aether with JavaScript, uploads, fullscreen video, a desktop option and Android-managed downloads. Website restrictions on embedded browsers still apply.

Tests cover host-side policy, request construction, loopback proxy behavior, terminal rendering and shell state. Physical Android testing and live Kaggle verification remain pending.

## Aether 0.16.0 for Android 12 and newer, ARM64

Install Aether-0.16.0.apk over Preview 0.15.0. Back up important chats first. Aether Lab and Alpha remain separate installations.

- Open AI workspace for ChatGPT, OpenAI API access, Kaggle controls and downloadable notebooks. OpenAI API billing is separate from ChatGPT.
- Request a Kaggle T4 and check weekly accelerator hours. Run cells on Kaggle. Stopping requires a numeric session ID. Check Kaggle to confirm that compute has ended. Hardware snapshots require a connected notebook server.
- Choose Normal for JavaScript and persistent cookies or Isolated for filtered, script-free browsing. Both use direct HTTPS. Tor remains separate.
- Run individual commands in an isolated Android shell or draft a question in chat. Device restrictions may prevent shell execution.

[Notebook setup](https://github.com/Omdas11/aether/blob/v0.16.0/kaggle/README.md)

Verification covered APK signing, alignment, desktop tests, loopback proxy behavior and simulated notebook responses. Android device tests and live Kaggle verification remain pending.

## Aether 0.15.0 Preview · Android 12+ · ARM64

[Download the signed APK](https://raw.githubusercontent.com/Omdas11/aether/v0.15.0-preview/dist/Aether-0.15.0-preview.apk) · [SHA-256 checksum](https://raw.githubusercontent.com/Omdas11/aether/v0.15.0-preview/dist/Aether-0.15.0-preview.apk.sha256)

Install over Preview 0.14.1. Keep a safe backup of important chats before upgrading.

- Choose Connections → HTTPS, then chat sliders → HTTPS browser. Browse public sites directly with TLS for requests and responses, local ad and tracker filters, images, styles and zoom. Direct sites see your IP. Scripts stay disabled, so some sites and sign-ins will not work.
- Tor remains separate. Opening an external link from Tor now requires confirmation.
- Chats and memory migrate to Keystore-backed encrypted files. Protect exports with a passphrase or explicitly export plaintext. Screenshot blocking defaults to on and diagnostics default to off.
- GGUF weight reuse, CPU-specific builds, faster-core defaults, incremental streaming and memory warnings target lower-end devices. Both ARM64 libraries are included. LiteRT components are retained.

Host tests and loopback checks cover the software policies. Physical-device browser, migration, import, cancellation, network-loss, Android Keystore and speed checks remain pending. Blocking is not comprehensive and TLS does not hide DNS or network metadata.

## Aether 0.14.1 Preview · Android 12+ · ARM64

[Download the signed APK](https://raw.githubusercontent.com/Omdas11/aether/v0.14.1-preview/dist/Aether-0.14.1-preview.apk) · [SHA-256 checksum](https://raw.githubusercontent.com/Omdas11/aether/v0.14.1-preview/dist/Aether-0.14.1-preview.apk.sha256)

Install over Preview 0.14.0 or 0.13.1. The new adaptive launcher icon pairs a mint A and two stars with a deep green background. Android 13+ launchers that support themed icons can use the monochrome mark.

Includes the Chromium private browser from 0.14.0. Android System WebView renders reconstructed pages and inline links. Scripts, remote images, forms and downloads stay disabled. Host and mock proxy tests passed for the browser. Device checks for rendering, launcher masks and live Tor are pending.

## Aether 0.14.0 Preview · Android 12+ · ARM64

[Download the signed APK](https://raw.githubusercontent.com/Omdas11/aether/v0.14.0-preview/dist/Aether-0.14.0-preview.apk) · [SHA-256 checksum](https://raw.githubusercontent.com/Omdas11/aether/v0.14.0-preview/dist/Aether-0.14.0-preview.apk.sha256)

Install over Preview 0.13.1. Open the chat sliders → Private Tor browser.

- Android System WebView now renders formatted pages using Chromium. Scroll, zoom and follow inline links through built-in Tor or Orbot.
- Switch to Reader & local AI to ask questions about sanitized passages. Only plain text goes to the local model.
- Aether rebuilds page structure and blocks Chromium network loads. Scripts, original site styles, remote images, forms, redirects and downloads remain disabled. Some sites will be incomplete. This preview cannot guarantee zero traces or provide the full protections of Tor Browser.

Host tests cover HTML reconstruction, active content removal, route validation and mock SOCKS5 requests. Physical Android WebView rendering and live Tor connections remain untested.

## Aether 0.13.1 Preview · Android 12+ · ARM64

[Download the signed APK](https://raw.githubusercontent.com/Omdas11/aether/v0.13.1-preview/dist/Aether-0.13.1-preview.apk) · [SHA-256 checksum](https://raw.githubusercontent.com/Omdas11/aether/v0.13.1-preview/dist/Aether-0.13.1-preview.apk.sha256)

Install over Preview 0.13.0. Open Settings → Tor / Privacy to enable the browser and select a route.

- Chat sliders → Private Tor browser opens a text-only address bar for public HTTPS and approved onion pages. Back, Forward, Reload and page links use the selected proxy. Up to 40 addresses stay in RAM until you clear or leave. Redirects, scripts, cookies and downloads remain blocked. Sites, Android and Tor may retain traces.

- Built-in Tor is the default. Opening the enabled reader with an approved domain starts Aether’s shared Tor daemon, switches the app route to Tor and pauses active transfers. Select Offline to stop it.
- Orbot remains optional with its own saved SOCKS port. The reader never switches routes automatically or connects directly to a page.
- Built-in sessions close on circuit loss or listener changes. Approved domains and the private local-only chat restrictions apply to both routes.

Host policy and loopback SOCKS tests passed. Live Android checks for both daemons, device DNS traffic and model behavior remain pending.

## Aether 0.13.0 Preview · Android 12+ · ARM64

[Download the signed APK](https://raw.githubusercontent.com/Omdas11/aether/v0.13.0-preview/dist/Aether-0.13.0-preview.apk) · [SHA-256 checksum](https://raw.githubusercontent.com/Omdas11/aether/v0.13.0-preview/dist/Aether-0.13.0-preview.apk.sha256)

Install over Preview 0.12.0. The private Tor reader starts disabled with an empty allowlist.

- **Settings → Tor / Privacy** lets you approve exact v3 domains, configure the local SOCKS5 port, test the greeting and set a content limit. Install [Orbot](https://orbot.app/), tap **Open Orbot** and start its Tor daemon. Check its SOCKS port (default 9050). A SOCKS5 response alone cannot verify Tor.
- Open the chat sliders → **Private Tor reader** to read one approved text page. Networking must be enabled. The reader never falls back to the main route. It rejects redirects, attachments and non-text responses.
- Ask questions about the displayed passage with an installed local model. Reader content stays out of ordinary chat, cloud providers, tools, saved memory, logs and backups. Close the window or tap Clear Tor session data to discard the session. Approved domains remain until removed.

This preview uses application-level separation. Model responses can still be misleading. Host tests and loopback mock proxy checks passed. Live onion sites, Orbot on Android, device DNS traffic and physical-device regression checks have not been tested.

## Aether 0.12.0 Preview · Android 12+ · ARM64

[Download the signed APK](https://raw.githubusercontent.com/Omdas11/aether/v0.12.0-preview/dist/Aether-0.12.0-preview.apk) · [SHA-256 checksum](https://raw.githubusercontent.com/Omdas11/aether/v0.12.0-preview/dist/Aether-0.12.0-preview.apk.sha256)

Install over Preview 0.11.0. Model weights are separate from the APK.

- Open **Models → Google · Gemma → Gemma 4 E2B** for local text chat with LiteRT-LM 0.20.0. Download or import the [pinned 2.48 GB file](https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm/blob/c6a1202a829ddd234650c1adaebfa7215c935c8b/gemma-4-E2B-it.litertlm). It replaces the current model after verification. Allow extra storage and RAM. The CPU runtime shares 4,096 tokens between input, history and output.
- Browse 13 local models, including Qwen2.5 1.5B Instruct, Qwen2.5 Coder 0.5B Instruct and SmolLM2 1.7B Instruct. The local library and cloud selectors group recognized families.
- Tap **Threads** beside App CPU to set the thread count for the next local reply. Compare end-to-end tokens per second across settings. GPU readings remain in CPU & storage.

Host tests cover LiteRT configuration, model grouping, downloads, cloud connections and offline tools. ARM64 device checks for inference, stopping, imports, model removal, networking, memory use and speed are pending.

## Aether 0.11.0 Preview · Android 12+ · ARM64

[Download the signed APK](https://raw.githubusercontent.com/Omdas11/aether/v0.11.0-preview/dist/Aether-0.11.0-preview.apk) · [SHA-256 checksum](https://raw.githubusercontent.com/Omdas11/aether/v0.11.0-preview/dist/Aether-0.11.0-preview.apk.sha256)

Install over Preview 0.10.1. Enter each provider key once after updating. Older versions never saved keys.

- Remember one encrypted connection per provider across restarts, including custom endpoints. Android Keystore protects the encryption keys. Saved connections stay out of backups.
- Aether starts offline. Enable your network route and select a saved provider to reconnect. Temporary tokens can still expire.
- Uncheck **Remember on this device** for a temporary session. Disconnect keeps saved credentials. Use **Replace credentials** to update them or **Forget saved connection** to remove them.
- A successful model list or notebook check saves the connection. Fallback lists require one successful chat reply first.

Host tests passed for all 11 connection types, including encrypted round trips, provider isolation and tamper rejection. Android Keystore and restart behavior still need on-device testing.

## Aether 0.10.1 Preview · Android 12+ · ARM64

[Download the signed APK](https://raw.githubusercontent.com/Omdas11/aether/v0.10.1-preview/dist/Aether-0.10.1-preview.apk) · [SHA-256 checksum](https://raw.githubusercontent.com/Omdas11/aether/v0.10.1-preview/dist/Aether-0.10.1-preview.apk.sha256)

Install over Preview 0.10 or 0.9. Open the drawer and look for Preview 0.10.1. The separate Alpha app is unchanged.

- Tap or hold a completed bubble for icon-only actions. Use Select text for a partial selection, or tap code for code-only copying.
- Rename from the chat header, the pencil in the chat list, or the chat options menu.
- Delete an installed model from Models, Downloads or the model picker. Confirmation keeps chats and settings intact. Finish generation or pause a transfer before deleting.

Physical Android testing is pending.

## Aether 0.10.0 Preview · Android 12+ · ARM64

[Download the signed APK](https://raw.githubusercontent.com/Omdas11/aether/v0.10.0-preview/dist/Aether-0.10.0-preview.apk) · [SHA-256 checksum](https://raw.githubusercontent.com/Omdas11/aether/v0.10.0-preview/dist/Aether-0.10.0-preview.apk.sha256)

Install over Preview 0.9. Alpha installations remain separate.

- Tap chat bubbles to reveal copy and share icons. Tap code blocks to copy code separately.
- Pin tools by category and copy any of 20 Unicode text styles.
- Choose automatic local reply length or a custom token budget. The old 512-token ceiling now maps to automatic mode.
- Use themed action dialogs throughout Aether.

Long replies may lose earlier details as context rolls forward. Stop generation manually if a model repeats. Host tests and simulated long generation passed. Physical Android and real-model testing remain pending.

## Aether 0.9.0 Preview · Android 12+ · ARM64

[**Download Aether-0.9.0-preview.apk**](https://raw.githubusercontent.com/Omdas11/aether/455b882f9d2a8ea3bc4296820de1cef9f740fa3b/dist/Aether-0.9.0-preview.apk) · [SHA-256 checksum](https://raw.githubusercontent.com/Omdas11/aether/455b882f9d2a8ea3bc4296820de1cef9f740fa3b/dist/Aether-0.9.0-preview.apk.sha256)

This test build updates Preview 0.8 and installs alongside Alpha 0.6. The two apps keep separate chats and models. No API keys or model weights are bundled.

### What's new
- Nine offline tools with search and favorites. Create PDFs from images, crop and compress photos, generate and read QR codes, style text, compare dates, encrypt files, inspect signatures and manage ZIP archives.
- Expanded local model catalog, generation controls and chat renaming, copying and sharing.
- Provider pricing labels and quota reports, CPU history, storage management and local developer diagnostics.

### Testing and limits
Host tests, APK signature verification and 16 KB alignment checks passed. Physical Android testing is pending, including imports, stopping generation, model removal, connectivity loss and proxy DNS behavior. Test with copies of important files and verify encrypted files can be restored before deleting originals.

SHA-256 of the APK
`59b1f2c73b29a3960c1452d727bd224e3da4a9aac99544f62522e87ff20d207f`

# Aether 0.6.0 alpha

Android 12+ • ARM64 • Same signing certificate as 0.5.0. Install over the existing app to keep local data.

- Choose Light, Dark or System and try the new Mint Light theme.
- Access chat history in the drawer, switch models and add a local profile photo.
- Read Markdown, code blocks, tables and Unicode math offline.
- Explore new cloud presets and the Usage & Quota screen. Provider limits and costs vary.

All six host tests passed. Physical Android and live provider testing are pending. No keys or models are bundled.

SHA-256 `eded556835ab774ab1003d43d2690799ea481f55d7859a9d43603fe318d20154`
