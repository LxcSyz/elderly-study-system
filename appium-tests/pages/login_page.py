# -*- coding: utf-8 -*-
"""登录页 Page Object（对应前端 frontend/src/views/Login.vue）。"""

from appium.webdriver.common.appiumby import AppiumBy

from core.base_page import BasePage, Locator


class LoginPage(BasePage):
    """登录页面封装。

    说明：以下定位器基于 NATIVE_APP + UiAutomator2 可访问性树编写，
    首次连接真机/模拟器时建议使用 Appium Inspector 校准。
    """

    # 账号 / 密码输入框（WebView 中的 <input> 通常映射为 android.widget.EditText）
    USERNAME_INPUT: Locator = (AppiumBy.XPATH, "(//android.widget.EditText)[1]")
    PASSWORD_INPUT: Locator = (AppiumBy.XPATH, "(//android.widget.EditText)[2]")

    # 登录按钮（若设备 WebView 未将其映射为 android.widget.Button，可改用下方备选定位器）
    # 备选 XPATH: (AppiumBy.XPATH, '//*[@text="登录"]') 或 BasePage.by_text("登录")
    LOGIN_BTN: Locator = (
        AppiumBy.ANDROID_UIAUTOMATOR,
        'new UiSelector().text("登录").className("android.widget.Button")',
    )

    REGISTER_BTN: Locator = BasePage.by_text("注册新账号")
    WELCOME_TEXT: Locator = BasePage.by_text("欢迎回来")

    def is_loaded(self, timeout: int = 15) -> bool:
        """判断登录页是否加载完成。"""
        return self.is_displayed(self.WELCOME_TEXT, timeout=timeout)

    def input_username(self, username: str) -> None:
        """输入账号。"""
        self.input_text(self.USERNAME_INPUT, username)

    def input_password(self, password: str) -> None:
        """输入密码。"""
        self.input_text(self.PASSWORD_INPUT, password)

    def click_login(self) -> None:
        """点击登录按钮。"""
        self.hide_keyboard()
        self.click(self.LOGIN_BTN)

    def login(self, username: str, password: str) -> None:
        """执行完整登录操作：输入账号、输入密码、点击登录。"""
        self.input_username(username)
        self.input_password(password)
        self.click_login()

    def click_register(self) -> None:
        """点击“注册新账号”按钮进入注册页。"""
        self.hide_keyboard()
        self.click(self.REGISTER_BTN)

    def get_error_tips(self, expected_text: str, timeout: int = 5) -> bool:
        """判断指定校验提示文案（如“请输入账号”、“请输入密码”）是否展示。"""
        return self.is_displayed(self.by_text(expected_text), timeout=timeout)
