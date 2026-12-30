"""Run from the repository root with Flask and psutil installed."""
import json
from pathlib import Path
from unittest.mock import patch

cells = json.loads(Path("kaggle/Aether.ipynb").read_text())["cells"]
key = "a"*64
def answer(messages):
    return "hello", 4, 1

for cell in cells:
    source = "".join(cell["source"])
    if cell["cell_type"] == "code" and not source.startswith("%"):
        compile(source, "notebook", "exec")
        if "@app.before_request" in source:
            exec(source.split("logging.getLogger")[0])

client = app.test_client()
headers = {"Authorization": "Bearer "+key}
assert client.get("/v1/hardware").status_code == 401
assert client.get("/v1/models", headers=headers).json["data"][0]["id"] == name
with patch("subprocess.check_output", return_value="40, 512, 2048"):
    assert client.get("/v1/hardware", headers=headers).json["VRAM"] == 25
body = dict(model=name, messages=[dict(role="user", content="Hi")])
assert client.post("/v1/chat/completions", json=body, headers=headers).json["usage"]["prompt_tokens"] == 4
print("Notebook contract passed")
