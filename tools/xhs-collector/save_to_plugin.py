from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from urllib.request import Request, urlopen
from urllib.parse import urlparse
import json
import re

OUTPUT = Path(__file__).with_name("采集结果")
MAX_BODY = 5 * 1024 * 1024


def safe_name(value):
    name = re.sub(r'[<>:"/\\|?*\x00-\x1f]', "_", str(value or "未命名笔记"))
    return name.rstrip(". ")[:70] or "未命名笔记"


class Handler(BaseHTTPRequestHandler):
    def send_json(self, status, data):
        body = json.dumps(data, ensure_ascii=False).encode("utf-8")
        self.send_response(status)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        origin = self.headers.get("Origin", "")
        if origin.startswith("chrome-extension://"):
            self.send_header("Access-Control-Allow-Origin", origin)
            self.send_header("Vary", "Origin")
        self.send_header("Access-Control-Allow-Methods", "POST, OPTIONS")
        self.send_header("Access-Control-Allow-Headers", "Content-Type")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def do_OPTIONS(self):
        self.send_json(200, {})

    def do_GET(self):
        if self.path == "/health":
            return self.send_json(200, {"ok": True, "output": str(OUTPUT)})
        self.send_json(404, {"error": "路径不存在"})

    def do_POST(self):
        if self.path != "/save":
            return self.send_json(404, {"error": "路径不存在"})
        try:
            length = int(self.headers.get("Content-Length", "0"))
            if not 0 < length <= MAX_BODY:
                return self.send_json(413, {"error": "采集数据超过 5 MB"})
            notes = json.loads(self.rfile.read(length)).get("notes", [])
            if not isinstance(notes, list) or len(notes) > 50:
                return self.send_json(400, {"error": "每次最多保存 50 篇笔记"})

            image_saved = image_failed = 0
            for note in notes:
                folder = safe_name(note.get("title")) + "_" + safe_name(note.get("note_id"))
                target = OUTPUT / folder
                target.mkdir(parents=True, exist_ok=True)
                image_refs = []
                for index, image_url in enumerate(note.get("images", []), 1):
                    parsed = urlparse(image_url)
                    host = parsed.hostname or ""
                    if parsed.scheme != "https" or not (host.endswith("xhscdn.com") or host.endswith("xiaohongshu.com")):
                        image_failed += 1
                        continue
                    try:
                        request = Request(image_url, headers={
                            "User-Agent": "Mozilla/5.0",
                            "Referer": "https://www.xiaohongshu.com/"
                        })
                        with urlopen(request, timeout=25) as response:
                            data = response.read(20 * 1024 * 1024 + 1)
                            if len(data) > 20 * 1024 * 1024:
                                raise ValueError("图片过大")
                            suffix = {"image/png": ".png", "image/webp": ".webp", "image/gif": ".gif"}.get(response.headers.get_content_type(), ".jpg")
                        filename = f"图片_{index:02d}{suffix}"
                        (target / filename).write_bytes(data)
                        image_refs.append({"file": filename, "source": image_url})
                        image_saved += 1
                    except Exception:
                        image_failed += 1
                saved_note = {**note, "images": image_refs}
                (target / "笔记内容.json").write_text(json.dumps(saved_note, ensure_ascii=False, indent=2), encoding="utf-8")
            self.send_json(200, {"ok": True, "images_saved": image_saved, "images_failed": image_failed})
        except Exception as error:
            self.send_json(400, {"error": str(error)})

    def log_message(self, fmt, *args):
        print(fmt % args)


if __name__ == "__main__":
    OUTPUT.mkdir(exist_ok=True)
    print(f"采集结果保存到：{OUTPUT}")
    print("服务运行在 http://127.0.0.1:8765")
    ThreadingHTTPServer(("127.0.0.1", 8765), Handler).serve_forever()
