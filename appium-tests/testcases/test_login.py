# -*- coding: utf-8 -*-
"""登录模块自动化测试用例。"""

import pytest

from config.settings import DATA_DIR, settings
from pages.home_page import HomePage
from pages.login_page import LoginPage
from utils.yaml_util import load_yaml

_LOGIN_DATA = load_yaml(DATA_DIR / "login_data.yaml") or {}
_INVALID_CASES = _LOGIN_DATA.get("invalid_login_cases", [])


@pytest.mark.login
class TestLogin:
    """登录页面功能与校验测试。"""

    @pytest.mark.parametrize(
        "case",
        _INVALID_CASES,
        ids=[item["case_id"] for item in _INVALID_CASES],
    )
    def test_login_required_validation(self, login_page: LoginPage, case: dict) -> None:
        """验证账号或密码为空时触发前端必填校验提示。"""
        assert login_page.is_loaded(), "登录页未加载完成"
        login_page.login(case["username"], case["password"])
        assert login_page.get_error_tips(case["expected_tip"]), (
            f"未检测到预期校验提示: {case['expected_tip']}"
        )

    def test_login_success(self, login_page: LoginPage, home_page: HomePage) -> None:
        """验证使用正确账号密码登录成功后进入首页。

        前提条件：
        1. 前端服务（默认 http://10.0.2.2:5173/）与后端接口服务已启动；
        2. config/config.yaml 中 accounts.normal_user（或环境变量 TEST_USERNAME / TEST_PASSWORD）
           已配置为数据库中真实存在的普通用户账号。
        """
        user = settings.normal_user
        username = user.get("username", "")
        password = user.get("password", "")
        assert username and password, "请先在 config.yaml 或环境变量中配置测试账号与密码"

        assert login_page.is_loaded(), "登录页未加载完成"
        login_page.login(username, password)
        assert home_page.is_loaded(), "登录后未能在超时时间内进入首页"
