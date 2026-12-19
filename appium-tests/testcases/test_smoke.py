# -*- coding: utf-8 -*-
"""冒烟测试：验证 App 正常拉起且首屏登录页加载成功。"""

import pytest
from appium.webdriver.webdriver import WebDriver

from config.settings import settings
from pages.login_page import LoginPage


@pytest.mark.smoke
class TestSmoke:
    """App 冒烟测试集。"""

    def test_app_launch(self, driver: WebDriver) -> None:
        """验证 App 启动后前台包名为 com.elderly.study。"""
        assert driver.current_package == settings.app_package, (
            f"期望前台包名为 {settings.app_package}，实际为 {driver.current_package}"
        )

    def test_login_page_loaded(self, login_page: LoginPage) -> None:
        """验证未登录状态下首屏正常展示登录页。"""
        assert login_page.is_loaded(), "登录页未在超时时间内完成加载（未找到“欢迎回来”）"
