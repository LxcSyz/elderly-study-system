"""文件上传功能测试（课程封面、头像等场景）。"""
from __future__ import annotations

import base64

import requests

from conftest import DEFAULT_TIMEOUT, Client, assert_business_error, assert_ok

# 1x1 透明 PNG，用于验证图片上传链路
PIXEL_PNG = base64.b64decode(
    "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg=="
)


def test_upload_image(user_client: Client):
    """上传 PNG 成功，返回的地址可被匿名访问。"""
    resp = user_client.post(
        "/api/upload",
        files={"file": ("qa_pixel.png", PIXEL_PNG, "image/png")},
    )
    data = assert_ok(resp, "上传图片")
    url = data.get("url") or ""
    assert url.startswith("/uploads/images/"), f"图片地址不符合预期：{data}"

    raw = requests.get(f"{user_client.base_url}{url}", timeout=DEFAULT_TIMEOUT)
    assert raw.status_code == 200, f"上传后的图片无法访问：{url} -> HTTP {raw.status_code}"
    assert raw.content == PIXEL_PNG, "上传后的图片内容与原文件不一致"


def test_upload_reject_unsupported_type(user_client: Client):
    """不支持的文件类型被拒绝。"""
    resp = user_client.post(
        "/api/upload",
        files={"file": ("qa_note.txt", b"hello", "text/plain")},
    )
    assert_business_error(resp, "仅支持")


def test_upload_reject_empty_file(user_client: Client):
    """空文件被拒绝。"""
    resp = user_client.post(
        "/api/upload",
        files={"file": ("qa_empty.png", b"", "image/png")},
    )
    assert_business_error(resp, "不能为空")


def test_upload_requires_login(anon: Client):
    """未登录不能上传文件。"""
    resp = anon.post(
        "/api/upload",
        files={"file": ("qa_pixel.png", PIXEL_PNG, "image/png")},
    )
    assert resp.status_code == 401, f"未登录上传应返回 401：{resp}"
