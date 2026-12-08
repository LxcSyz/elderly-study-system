"""课程收藏功能测试（使用临时账号，避免污染演示数据）。"""
from __future__ import annotations

from conftest import TempUser, assert_business_error, assert_ok


def test_favorite_flow(temp_user: TempUser, any_course: dict):
    """收藏 → 检查 → 列表 → 取消收藏完整闭环。"""
    client = temp_user.client
    course_id = any_course["id"]

    # 前置：确保未收藏
    client.delete(f"/api/favorite/{course_id}")

    before = assert_ok(client.get(f"/api/favorite/check/{course_id}"), "检查收藏状态")
    assert before["favorite"] is False, f"初始状态不应为已收藏：{before}"

    assert_ok(client.post(f"/api/favorite/add/{course_id}"), "收藏课程")

    after = assert_ok(client.get(f"/api/favorite/check/{course_id}"), "检查收藏状态")
    assert after["favorite"] is True, f"收藏后状态未生效：{after}"

    favorites = assert_ok(client.get("/api/favorite/list"), "查询收藏列表")
    assert any(item["id"] == course_id for item in favorites), "收藏列表中找不到刚收藏的课程"

    assert_ok(client.delete(f"/api/favorite/{course_id}"), "取消收藏")
    final = assert_ok(client.get(f"/api/favorite/check/{course_id}"), "检查收藏状态")
    assert final["favorite"] is False, f"取消收藏后状态未恢复：{final}"


def test_favorite_idempotent(temp_user: TempUser, any_course: dict):
    """重复收藏同一课程不报错，最终只保留一条记录。"""
    client = temp_user.client
    course_id = any_course["id"]
    try:
        assert_ok(client.post(f"/api/favorite/add/{course_id}"))
        assert_ok(client.post(f"/api/favorite/add/{course_id}"), "重复收藏")
        favorites = assert_ok(client.get("/api/favorite/list"))
        count = sum(1 for item in favorites if item["id"] == course_id)
        assert count == 1, f"收藏记录重复：出现 {count} 条"
    finally:
        client.delete(f"/api/favorite/{course_id}")


def test_favorite_not_exists_course(temp_user: TempUser):
    """收藏不存在的课程返回业务错误。"""
    resp = temp_user.client.post("/api/favorite/add/99999999")
    assert_business_error(resp)
