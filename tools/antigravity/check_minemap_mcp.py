"""Smoke-test the local MineMap.AI stdio MCP used by Antigravity."""

import json
import os
import queue
import subprocess
import threading
from pathlib import Path


CONFIG = Path.home() / ".gemini" / "config" / "mcp_config.json"


def main():
    server = json.loads(CONFIG.read_text(encoding="utf-8"))["mcpServers"]["minemap-stdio"]
    env = os.environ.copy()
    env.update(server.get("env", {}))
    proc = subprocess.Popen(
        [server["command"], *server["args"]],
        stdin=subprocess.PIPE,
        stdout=subprocess.PIPE,
        stderr=subprocess.PIPE,
        text=True,
        encoding="utf-8",
        env=env,
    )
    responses = queue.Queue()

    def read_stdout():
        for line in proc.stdout:
            responses.put(json.loads(line))

    threading.Thread(target=read_stdout, daemon=True).start()

    def send(message):
        proc.stdin.write(json.dumps(message) + "\n")
        proc.stdin.flush()

    def receive(request_id):
        while True:
            message = responses.get(timeout=20)
            if message.get("id") == request_id:
                if "error" in message:
                    raise RuntimeError(message["error"])
                return message["result"]

    try:
        send({"jsonrpc": "2.0", "id": 1, "method": "initialize", "params": {
            "protocolVersion": "2025-03-26", "capabilities": {},
            "clientInfo": {"name": "bleach-antigravity-smoke", "version": "1.0"},
        }})
        initialized = receive(1)
        send({"jsonrpc": "2.0", "method": "notifications/initialized"})
        send({"jsonrpc": "2.0", "id": 2, "method": "tools/list", "params": {}})
        tools = receive(2)["tools"]
        names = {item["name"] for item in tools}
        required = {"project_info", "render_view", "render_compare", "spec_get"}
        missing = required - names
        if missing:
            raise RuntimeError(f"MineMap tools missing: {sorted(missing)}")
        print(json.dumps({"server": initialized["serverInfo"], "tools": len(tools),
                          "required_present": sorted(required)}, ensure_ascii=False))
    finally:
        proc.terminate()
        try:
            proc.wait(timeout=5)
        except subprocess.TimeoutExpired:
            proc.kill()


if __name__ == "__main__":
    main()
