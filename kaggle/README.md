# Personal Kaggle notebook for Aether

Import Aether.ipynb as a private Kaggle notebook. Use only where Kaggle permits your workload and network route. Enable internet and a T4. Attach a Kaggle Secret named AETHER_API_KEY containing a fresh random 32-byte hex string. Never reuse a Kaggle credential.

In Aether select HTTPS or Tor, then Kaggle Notebook. Enter owner/slug and your Kaggle API token. Start requests interactive compute with internet access. Check for an existing session first. Open Kaggle and run the first three code cells in the allocated session. The first run downloads Qwen3-8B and loads it in 4-bit NF4 on GPU 0.

The server listens only on notebook loopback. For phone access you need a permitted private HTTPS route. The optional fourth code cell uses your own Cloudflare Tunnel. Configure a dedicated hostname with Access service authentication routing to http://127.0.0.1:8000. Attach a trusted official Linux amd64 cloudflared executable as a private notebook input, adjust its path, and enable a second secret AETHER_TUNNEL_TOKEN. Run this cell and call `start_tunnel()` once in a new cell. Keep the tunnel token in Kaggle.

In Aether choose Cloudflare Tunnel, enter the hostname, Access service credentials and AETHER_API_KEY as the model key. Select aether-qwen3-8b. Prompts and the previous cloud turn pass through that route. Reopen Kaggle Notebook and tap Refresh hardware usage for a snapshot of GPU 0 utilization, VRAM, CPU and RAM percentages from the selected server and weekly account hours from Kaggle. Server readings depend on your chosen route and do not prove which notebook is behind it.

Define the cleanup function and call `cleanup()` when done. This closes the server only. Use Stop session with the numeric kernel session ID if available. Kaggle may return only an operation name. In that case use Kaggle's session manager if you cannot obtain the ID. Verify termination in Kaggle to avoid further quota use. Disconnecting Aether or stopping a chat leaves compute running.
