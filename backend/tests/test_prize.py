"""福利奖品与兑换功能测试。"""
from __future__ import annotations

import pytest

from conftest import TempUser, assert_business_error, assert_ok, page_records


def test_prize_list(user_client):
    """老人端奖品列表可读，字段完整。"""
    data = assert_ok(user_client.get("/api/prize/list"), "查询奖品列表")
    assert isinstance(data, list)
    for item in data:
        for field in ("id", "name", "pointsCost", "stock"):
            assert field in item, f"奖品缺少字段 {field}：{item}"


def test_my_exchanges(temp_user: TempUser):
    """我的兑换记录返回数组。"""
    data = assert_ok(temp_user.client.get("/api/prize/my"), "查询我的兑换记录")
    assert isinstance(data, list)


def test_exchange_not_exists(temp_user: TempUser):
    """兑换不存在的奖品返回业务错误。"""
    resp = temp_user.client.post("/api/prize/exchange/99999999")
    assert_business_error(resp, "奖品不存在")


def test_exchange_insufficient_points(temp_user: TempUser):
    """积分不足时兑换被拒绝，且不生成兑换记录。"""
    client = temp_user.client
    points = assert_ok(client.get("/api/point/summary"), "查询积分")["totalPoints"]
    prizes = assert_ok(client.get("/api/prize/list"), "查询奖品") or []
    expensive = [p for p in prizes if p.get("stock", 0) > 0 and p.get("pointsCost", 0) > points]
    if not expensive:
        pytest.skip("没有高于当前积分的在售奖品，无法验证积分不足场景")

    before = len(assert_ok(client.get("/api/prize/my")) or [])
    resp = client.post(f"/api/prize/exchange/{expensive[0]['id']}")
    assert_business_error(resp, "积分不足")
    after = len(assert_ok(client.get("/api/prize/my")) or [])
    assert after == before, "兑换失败却生成了兑换记录"


def test_exchange_list_requires_admin(user_client):
    """普通学员访问兑换管理列表被拒绝。"""
    resp = user_client.get("/api/exchange/page")
    assert resp.status_code == 403, f"普通用户应收到 403：{resp}"


def test_exchange_page_for_admin(admin_client):
    """管理员可查看兑换明细分页。"""
    data = assert_ok(
        admin_client.get("/api/exchange/page", params={"page": 1, "size": 10}),
        "管理员查询兑换明细",
    )
    assert isinstance(page_records(data), list)
