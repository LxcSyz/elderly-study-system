"""站内消息功能测试（使用临时账号）。"""
from __future__ import annotations

from conftest import TempUser, assert_ok, page_records


def test_message_summary(temp_user: TempUser):
    """消息汇总返回未读数且为非负整数。"""
    data = assert_ok(temp_user.client.get("/api/message/summary"), "查询消息汇总")
    assert "unread" in data, f"消息汇总缺少 unread：{data}"
    assert isinstance(data["unread"], int)
    assert data["unread"] >= 0


def test_message_list(temp_user: TempUser):
    """消息列表返回分页结构，字段完整。"""
    data = assert_ok(
        temp_user.client.get("/api/message/list", params={"page": 1, "size": 10}),
        "查询消息列表",
    )
    records = page_records(data)
    assert isinstance(records, list)
    for item in records:
        for field in ("id", "title", "content", "isRead"):
            assert field in item, f"消息缺少字段 {field}：{item}"


def test_mark_all_read(temp_user: TempUser):
    """全部已读后未读数归零。"""
    assert_ok(temp_user.client.post("/api/message/read-all"), "全部已读")
    summary = assert_ok(temp_user.client.get("/api/message/summary"), "查询未读数")
    assert summary["unread"] == 0, f"全部已读后仍有未读消息：{summary}"


def test_mark_single_read(temp_user: TempUser):
    """单条已读接口可正常处理。"""
    records = page_records(
        assert_ok(temp_user.client.get("/api/message/list", params={"page": 1, "size": 20}))
    )
    unread = [item for item in records if item.get("isRead") == 0]
    if not unread:
        return  # 没有未读消息，无需验证
    assert_ok(temp_user.client.post(f"/api/message/read/{unread[0]['id']}"), "标记单条已读")
    latest = page_records(
        assert_ok(temp_user.client.get("/api/message/list", params={"page": 1, "size": 20}))
    )
    matched = [item for item in latest if item["id"] == unread[0]["id"]]
    assert matched and matched[0]["isRead"] == 1, "单条消息未标记为已读"


def test_message_requires_login(anon):
    """消息接口要求登录。"""
    resp = anon.get("/api/message/summary")
    assert resp.status_code == 401, f"未登录应返回 401：{resp}"
