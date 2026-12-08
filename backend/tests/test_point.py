"""学习积分功能测试（使用临时账号）。"""
from __future__ import annotations

from conftest import TempUser, assert_business_error, assert_ok, page_records


def test_point_rules(user_client):
    """积分规则列表可读，包含规则编码与分值。"""
    rules = assert_ok(user_client.get("/api/point/rules"), "查询积分规则")
    assert isinstance(rules, list) and rules, "积分规则为空"
    assert any(rule.get("ruleCode") for rule in rules), "积分规则缺少 ruleCode"


def test_point_summary(temp_user: TempUser):
    """积分汇总字段完整。"""
    data = assert_ok(temp_user.client.get("/api/point/summary"), "查询积分汇总")
    for field in ("totalPoints", "todayEarned", "checkedIn", "continuousDays"):
        assert field in data, f"积分汇总缺少字段 {field}：{data}"
    assert data["totalPoints"] >= 0
    assert isinstance(data["checkedIn"], bool)


def test_checkin_flow(temp_user: TempUser):
    """打卡成功，重复打卡被拒绝，汇总状态同步。"""
    client = temp_user.client
    before = assert_ok(client.get("/api/point/summary"), "打卡前汇总")
    if before["checkedIn"]:
        # 临时账号理论上不会提前打卡；若已打卡则只验证幂等提示
        resp = client.post("/api/point/checkin")
        assert_business_error(resp, "已经打过卡")
        return

    data = assert_ok(client.post("/api/point/checkin"), "每日打卡")
    assert "earned" in data and "totalPoints" in data, f"打卡返回字段缺失：{data}"

    second = client.post("/api/point/checkin")
    assert_business_error(second, "已经打过卡")

    after = assert_ok(client.get("/api/point/summary"), "打卡后汇总")
    assert after["checkedIn"] is True, f"打卡状态未同步：{after}"
    assert after["totalPoints"] >= before["totalPoints"], "打卡后总积分不应减少"


def test_point_records(temp_user: TempUser):
    """积分明细分页结构正确，打卡后存在打卡记录。"""
    summary = assert_ok(temp_user.client.get("/api/point/summary"), "查询打卡状态")
    if not summary["checkedIn"]:
        assert_ok(temp_user.client.post("/api/point/checkin"), "完成打卡")
    data = assert_ok(
        temp_user.client.get("/api/point/records", params={"page": 1, "size": 10}),
        "查询积分明细",
    )
    records = page_records(data)
    assert isinstance(records, list)
    if records:
        assert any(item.get("changeType") == "CHECKIN" for item in records), "积分明细缺少打卡记录"


def test_point_requires_login(anon):
    """积分接口要求登录。"""
    resp = anon.get("/api/point/summary")
    assert resp.status_code == 401, f"未登录应返回 401：{resp}"
