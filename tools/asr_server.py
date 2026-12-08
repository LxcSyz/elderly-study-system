"""本地 FunASR 语音识别服务。

启动前安装依赖（建议复用 ChatTTS 的 Python 环境）：
    pip install funasr modelscope fastapi uvicorn python-multipart

启动：
    python asr_server.py [--port 10096] [--model paraformer-zh]

接口：
    GET  /ping        -> {"status":"ok"}
    POST /transcribe  body 为 16kHz 单声道 WAV 字节 -> {"text":"识别结果"}

首次启动会自动下载模型，约 1GB，请保持网络畅通。
"""

import argparse
import io
import json
import logging
import tempfile
import threading
import wave
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

import numpy as np

LOGGER = logging.getLogger("asr_server")

MODEL = None
MODEL_NAME = "paraformer-zh"
MODEL_LOCK = threading.Lock()
MAX_AUDIO_BYTES = 20 * 1024 * 1024  # 20MB 上限，防止大包导致 OOM


def load_model(name):
    """加载 FunASR 中文识别模型，带语音端点检测和标点恢复。"""
    from funasr import AutoModel

    LOGGER.info("正在加载 FunASR 模型：%s（首次运行需要下载，请稍候）", name)
    return AutoModel(
        model=name,
        vad_model="fsmn-vad",
        punc_model="ct-punc",
        disable_update=True,
    )


def parse_wav(raw):
    """校验并解析 WAV，返回 16bit PCM 的 numpy 数组。"""
    with wave.open(io.BytesIO(raw), "rb") as wf:
        if wf.getsampwidth() != 2:
            raise ValueError("只支持 16bit PCM WAV")
        frames = wf.readframes(wf.getnframes())
    return np.frombuffer(frames, dtype=np.int16)


def recognize(raw):
    """识别一段 WAV 字节，返回文字。"""
    samples = parse_wav(raw)
    if samples.size == 0:
        return ""
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as tmp:
        path = tmp.name
    try:
        with wave.open(path, "wb") as wf:
            wf.setnchannels(1)
            wf.setsampwidth(2)
            wf.setframerate(16000)
            wf.writeframes(samples.tobytes())
        with MODEL_LOCK:
            result = MODEL.generate(input=path, batch_size_s=60)
    finally:
        import os

        try:
            os.unlink(path)
        except OSError:
            pass
    if not result:
        return ""
    first = result[0]
    if isinstance(first, dict):
        text = first.get("text", "")
    else:
        text = str(first)
    return str(text).replace("<|nospeech|>", "").strip()


class Handler(BaseHTTPRequestHandler):
    def log_message(self, fmt, *args):
        LOGGER.info("%s - %s", self.address_string(), fmt % args)

    def _json(self, code, payload):
        body = json.dumps(payload, ensure_ascii=False).encode("utf-8")
        self.send_response(code)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def do_GET(self):
        if self.path == "/ping":
            self._json(200, {"status": "ok", "model": MODEL_NAME})
        else:
            self._json(404, {"error": "not found"})

    def do_POST(self):
        if self.path != "/transcribe":
            self._json(404, {"error": "not found"})
            return
        try:
            length = int(self.headers.get("Content-Length", "0"))
            if length <= 0:
                self._json(400, {"error": "empty body"})
                return
            if length > MAX_AUDIO_BYTES:
                self._json(413, {"error": "audio payload too large"})
                return
            raw = self.rfile.read(length)
            text = recognize(raw)
            self._json(200, {"text": text})
        except Exception as error:  # noqa: BLE001
            LOGGER.exception("识别失败")
            self._json(500, {"error": str(error)})


def main():
    global MODEL, MODEL_NAME
    parser = argparse.ArgumentParser()
    parser.add_argument("--port", type=int, default=10096)
    parser.add_argument("--model", default="paraformer-zh")
    args = parser.parse_args()
    logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s %(message)s")
    MODEL_NAME = args.model
    MODEL = load_model(MODEL_NAME)
    server = ThreadingHTTPServer(("127.0.0.1", args.port), Handler)
    LOGGER.info("FunASR 服务已启动：http://127.0.0.1:%s/transcribe", args.port)
    server.serve_forever()


if __name__ == "__main__":
    main()
