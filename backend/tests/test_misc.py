"""陪伴、周报、字典、TTS、学情分析等辅助功能测试。"""
from __future__ import annotations

import pytest

from conftest import Client, assert_ok, page_records


def test_daily_tip(user_client: Client):
    """今日贴心推荐返回对象，至少包含问候或建议之一。"""
    data = assert_ok(user_client.get("/api/companion/daily-tip"), "查询今日推荐")
    assert isinstance(data, dict), f"今日推荐应为对象：{data}"
    assert any(key in data for key in ("greeting", "tip", "courses")), f"推荐内容缺少字段：{data}"


def test_companion_scripts(user_client: Client):
    """陪伴话术列表只返回启用中的话术。"""
    data = assert_ok(user_client.get("/api/companion/list"), "查询陪伴话术")
    assert isinstance(data, list)
    for item in data:
        assert item.get("content"), f"话术缺少内容：{item}"
        assert item.get("enabled") == 1, f"返回了未启用话术：{item}"


def test_companion_by_scene(user_client: Client):
    """按场景取话术，结果场景一致。"""
    scripts = assert_ok(user_client.get("/api/companion/list")) or []
    scenes = [item.get("scene") for item in scripts if item.get("scene")]
    if not scenes:
        pytest.skip("没有可用的陪伴话术场景")
    scene = scenes[0]
    data = assert_ok(
        user_client.get("/api/companion/scene", params={"scene": scene}),
        "按场景查询话术",
    )
    assert isinstance(data, list)
    assert all(item.get("scene") == scene for item in data), "返回了其他场景的话术"


def test_weekly_brief(user_client: Client):
    """个人学习周报返回对象数据。"""
    data = assert_ok(user_client.get("/api/brief/latest"), "查询学习周报")
    assert isinstance(data, dict), f"周报应为对象：{data}"


def test_dict_items(admin_client: Client):
    """字典类型与字典项可读，项编码与查询编码一致。"""
    types = assert_ok(admin_client.get("/api/dict/types"), "查询字典类型")
    if not types:
        pytest.skip("字典类型为空")
    code = types[0]["dictCode"]
    items = assert_ok(admin_client.get("/api/dict/items", params={"code": code}), "查询字典项")
    assert isinstance(items, list)
    assert all(item.get("dictCode") == code for item in items), "字典项编码与查询条件不一致"


def test_tts_voices(user_client: Client):
    """语音包列表可读，包含音色编码。"""
    data = assert_ok(user_client.get("/api/tts/voices"), "查询语音包")
    packs = data.get("packs") if isinstance(data, dict) else None
    assert isinstance(packs, list) and packs, f"语音包为空：{data}"
    assert any(pack.get("voices") for pack in packs), "语音包缺少可用音色"


def test_tts_segments(user_client: Client):
    """长文本可拆分为多句，供前端逐句朗读。"""
    text = "今天天气很好。我们一起去公园散步吧。记得带上水杯。"
    data = assert_ok(user_client.post("/api/tts/segments", json={"text": text}), "文本分句")
    segments = data.get("segments") if isinstance(data, dict) else None
    assert isinstance(segments, list) and len(segments) >= 2, f"分句结果异常：{data}"


def test_faq_admin_page(admin_client: Client):
    """审核问答库分页可读。"""
    data = assert_ok(
        admin_client.get("/api/faq/admin/page", params={"page": 1, "size": 10}),
        "查询审核问答",
    )
    assert isinstance(page_records(data), list)


@pytest.mark.parametrize(
    "path",
    [
        "/api/analysis/result",
        "/api/analysis/courseHot",
        "/api/analysis/categoryShare",
        "/api/analysis/studyTrend",
        "/api/analysis/wordFreq",
        "/api/analysis/association",
        "/api/analysis/regionStats",
        "/api/analysis/textClassify",
    ],
)
def test_analysis_results_for_admin(admin_client: Client, path: str):
    """学情分析结果接口可读（只读已落库结果，不触发 Spark）。"""
    resp = admin_client.get(path)
    data = assert_ok(resp, f"查询 {path}")
    assert isinstance(data, (list, dict)), f"{path} 返回结构异常：{type(data)}"


def test_analysis_forbidden_for_user(user_client: Client):
    """普通学员访问学情分析返回 403。"""
    resp = user_client.get("/api/analysis/courseHot")
    assert resp.status_code == 403, f"普通用户应收到 403：{resp}"


@pytest.mark.external
def test_ai_chat(user_client: Client):
    """AI 问答返回非空答案（依赖大模型或本地知识库）。"""
    resp = user_client.post(
        "/api/ai/chat",
        json={"question": "高血压平时需要注意什么？"},
        timeout=60,
    )
    data = assert_ok(resp, "AI 问答")
    assert data.get("answer"), f"AI 未返回答案：{data}"
    assert data.get("source"), "AI 未返回答案来源"


@pytest.mark.external
def test_tts_generate(user_client: Client):
    """文本转语音返回可访问的音频地址（依赖本地 ChatTTS 服务）。"""
    resp = user_client.post(
        "/api/tts/generate",
        json={"text": "你好，欢迎使用老年素养学习系统。"},
        timeout=120,
    )
    data = assert_ok(resp, "语音合成")
    assert data.get("url"), f"语音合成未返回地址：{data}"


@pytest.mark.external
def test_weather_current(user_client: Client):
    """天气接口返回数据或明确的不可用提示（依赖外部天气服务）。"""
    resp = user_client.get("/api/weather/current", timeout=40)
    data = assert_ok(resp, "查询天气")
    assert isinstance(data, dict), f"天气返回结构异常：{data}"
    assert data.get("weatherAvailable") is not None or data.get("message"), f"天气数据缺少可用性标识：{data}"
