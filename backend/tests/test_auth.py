"""登录、注册与鉴权功能测试。"""
from __future__ import annotations

import time

from conftest import (
    ADMIN_NAME,
    ADMIN_PASSWORD,
    USER_NAME,
    USER_PASSWORD,
    Client,
    assert_business_error,
    assert_ok,
    unique_name,
)


def test_login_success(anon: Client):
    """正确账号密码可登录，返回 token 与用户信息，且不下发密码。"""
    data = assert_ok(
        anon.post("/api/login", json={"username": USER_NAME, "password": USER_PASSWORD}),
        "老年学员登录",
    )
    assert data["token"], "登录未返回 token"
    assert data["userInfo"]["username"] == USER_NAME
    assert data["userInfo"].get("password") is None, "登录响应不应包含密码"


def test_admin_login_has_admin_role(anon: Client):
    """管理员登录后角色标识为 admin。"""
    data = assert_ok(
        anon.post("/api/login", json={"username": ADMIN_NAME, "password": ADMIN_PASSWORD}),
        "管理员登录",
    )
    role_key = (data.get("roleKey") or data["userInfo"].get("roleKey") or "").lower()
    assert role_key == "admin", f"管理员角色标识异常：{data}"


def test_login_unknown_user(anon: Client):
    """不存在的账号登录失败，提示账号不存在。"""
    resp = anon.post("/api/login", json={"username": unique_name("nobody"), "password": "123456"})
    assert_business_error(resp, "账号不存在")


def test_login_wrong_password(anon: Client, user_client: Client):
    """密码错误时登录失败，随后正确登录可清除失败计数。"""
    resp = anon.post("/api/login", json={"username": USER_NAME, "password": "qa_wrong_pwd"})
    assert_business_error(resp, "密码错误")
    # 立即正确登录，避免错误计数累积影响后续用例或人工使用
    assert_ok(anon.post("/api/login", json={"username": USER_NAME, "password": USER_PASSWORD}))


def test_login_blank_params(anon: Client):
    """用户名或密码为空时被参数校验拦截。"""
    resp = anon.post("/api/login", json={"username": "", "password": ""})
    assert_business_error(resp)
    assert resp.msg, "参数校验失败时应返回提示信息"


def test_protected_api_requires_login(anon: Client):
    """未登录访问个人资料接口返回 401。"""
    resp = anon.get("/api/profile")
    assert resp.status_code == 401, f"未登录应返回 HTTP 401：{resp}"
    assert resp.code == 401, f"未登录响应 code 应为 401：{resp}"


def test_invalid_token_rejected(anon: Client):
    """伪造 token 访问受保护接口返回 401。"""
    client = Client(token="invalid.token.value")
    resp = client.get("/api/profile")
    assert resp.status_code == 401, f"无效 token 应返回 HTTP 401：{resp}"


def test_profile_matches_login_user(user_client: Client):
    """携带 token 可读取本人资料，用户名与登录账号一致。"""
    data = assert_ok(user_client.get("/api/profile"), "查询个人资料")
    assert data["username"] == USER_NAME
    assert data.get("password") is None, "个人资料不应返回密码"


def test_profile_update_and_restore(user_client: Client):
    """资料更新接口可保存昵称，用例结束后还原原昵称。"""
    origin = assert_ok(user_client.get("/api/profile"), "查询资料")
    old_nickname = origin.get("nickname")
    new_nickname = "测试昵称" + str(int(time.time()) % 10000)
    try:
        data = assert_ok(user_client.put("/api/profile", json={"nickname": new_nickname}), "更新昵称")
        assert data["nickname"] == new_nickname
    finally:
        if old_nickname:
            assert_ok(user_client.put("/api/profile", json={"nickname": old_nickname}), "还原昵称")


def test_profile_invalid_font_scale(user_client: Client):
    """非法字号参数被拒绝。"""
    resp = user_client.put("/api/profile", json={"fontScale": 999})
    assert_business_error(resp, "字号")


def test_register_duplicate_username(anon: Client, temp_user):
    """重复注册已存在的用户名失败。"""
    resp = anon.post(
        "/api/register",
        json={"username": temp_user.username, "password": "123456"},
    )
    assert_business_error(resp, "用户名已存在")


def test_logout_always_success(user_client: Client):
    """退出登录接口无需服务端会话，直接成功。"""
    assert_ok(user_client.post("/api/logout"), "退出登录")
