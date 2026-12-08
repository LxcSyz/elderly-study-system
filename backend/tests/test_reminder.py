"""定时提醒功能测试（使用临时账号）。"""
from __future__ import annotations

from conftest import TempUser, assert_business_error, assert_ok


def _list(client) -> list:
    return assert_ok(client.get("/api/reminder/list"), "查询提醒列表")


def test_reminder_crud(temp_user: TempUser):
    """提醒新增 → 查询 → 修改 → 开关 → 删除完整流程。"""
    client = temp_user.client
    payload = {
        "title": "功能测试提醒",
        "content": "该学习啦，记得打卡",
        "remindType": "DAILY",
        "remindTime": "09:30:00",
    }
    created = assert_ok(client.post("/api/reminder", json=payload), "新增提醒")
    reminder_id = created["id"]
    try:
        assert created["enabled"] == 1, f"新建提醒应默认启用：{created}"
        assert created.get("nextTriggerTime"), f"新建提醒应计算下次触发时间：{created}"

        ids = [item["id"] for item in _list(client)]
        assert reminder_id in ids, "提醒列表中找不到新建的提醒"

        # 修改标题与时间
        updated = assert_ok(
            client.put(
                "/api/reminder",
                json={**payload, "id": reminder_id, "title": "功能测试提醒-已改"},
            ),
            "修改提醒",
        )
        assert updated["title"] == "功能测试提醒-已改"
        assert any(item["title"] == "功能测试提醒-已改" for item in _list(client))

        # 关闭提醒
        assert_ok(client.post(f"/api/reminder/{reminder_id}/toggle"), "关闭提醒")
        closed = next(item for item in _list(client) if item["id"] == reminder_id)
        assert closed["enabled"] == 0, f"开关未生效：{closed}"

        # 重新开启
        assert_ok(client.post(f"/api/reminder/{reminder_id}/toggle"), "开启提醒")
        opened = next(item for item in _list(client) if item["id"] == reminder_id)
        assert opened["enabled"] == 1, f"开关未生效：{opened}"

        # 删除并确认
        assert_ok(client.delete(f"/api/reminder/{reminder_id}"), "删除提醒")
        assert reminder_id not in [item["id"] for item in _list(client)], "提醒删除后仍在列表中"
    finally:
        # 断言失败时也清理，避免测试提醒残留
        client.delete(f"/api/reminder/{reminder_id}")


def test_reminder_due_list(temp_user: TempUser):
    """到期提醒接口返回数组。"""
    data = assert_ok(temp_user.client.get("/api/reminder/due"), "查询到期提醒")
    assert isinstance(data, list)


def test_reminder_delete_not_exists(temp_user: TempUser):
    """删除不存在的提醒返回业务错误。"""
    resp = temp_user.client.delete("/api/reminder/99999999")
    assert_business_error(resp, "提醒不存在")


def test_reminder_requires_login(anon):
    """提醒接口要求登录。"""
    resp = anon.get("/api/reminder/list")
    assert resp.status_code == 401, f"未登录应返回 401：{resp}"


def test_reminder_template_enabled(user_client):
    """老人端可读取启用中的提醒模板。"""
    data = assert_ok(user_client.get("/api/reminder-template/enabled"), "查询提醒模板")
    assert isinstance(data, list)
