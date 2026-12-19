# -*- coding: utf-8 -*-
"""Page Object 基类封装：统一显式等待、手势滑动、截图与 Context 切换。"""

import re
from datetime import datetime
from pathlib import Path
from typing import List, Optional, Tuple

from appium.webdriver.common.appiumby import AppiumBy
from appium.webdriver.webdriver import WebDriver
from appium.webdriver.webelement import WebElement
from selenium.common.exceptions import TimeoutException, WebDriverException
from selenium.webdriver.common.actions import interaction
from selenium.webdriver.common.actions.action_builder import ActionBuilder
from selenium.webdriver.common.actions.pointer_input import PointerInput
from selenium.webdriver.support import expected_conditions as EC
from selenium.webdriver.support.ui import WebDriverWait

from config.settings import SCREENSHOT_DIR, settings
from core.logger import logger

Locator = Tuple[str, str]


class BasePage:
    """所有页面对象的基类。"""

    def __init__(self, driver: WebDriver, timeout: Optional[int] = None) -> None:
        self.driver = driver
        self.timeout = timeout if timeout is not None else settings.explicit_timeout

    # ------------------------------------------------------------------
    # 定位器辅助方法（默认 NATIVE_APP + UiAutomator2）
    # ------------------------------------------------------------------
    @staticmethod
    def _escape_uiautomator_text(text: str) -> str:
        return text.replace("\\", "\\\\").replace('"', '\\"')

    @classmethod
    def by_text(cls, text: str) -> Locator:
        """生成按精确文本匹配的 UiSelector 定位器。"""
        escaped = cls._escape_uiautomator_text(text)
        return (AppiumBy.ANDROID_UIAUTOMATOR, f'new UiSelector().text("{escaped}")')

    @classmethod
    def by_text_contains(cls, text: str) -> Locator:
        """生成按包含文本匹配的 UiSelector 定位器。"""
        escaped = cls._escape_uiautomator_text(text)
        return (AppiumBy.ANDROID_UIAUTOMATOR, f'new UiSelector().textContains("{escaped}")')

    # ------------------------------------------------------------------
    # 元素查找与交互
    # ------------------------------------------------------------------
    def find(self, locator: Locator, timeout: Optional[int] = None) -> WebElement:
        """显式等待元素可见并返回。"""
        wait_sec = self.timeout if timeout is None else timeout
        return WebDriverWait(self.driver, wait_sec).until(
            EC.visibility_of_element_located(locator)
        )

    def finds(self, locator: Locator, timeout: Optional[int] = None) -> List[WebElement]:
        """显式等待至少一个匹配元素出现并返回元素列表。"""
        wait_sec = self.timeout if timeout is None else timeout
        return WebDriverWait(self.driver, wait_sec).until(
            EC.presence_of_all_elements_located(locator)
        )

    def click(self, locator: Locator, timeout: Optional[int] = None) -> None:
        """等待元素可见后点击。"""
        logger.info("点击元素: {}", locator)
        element = self.find(locator, timeout=timeout)
        element.click()

    def input_text(
        self,
        locator: Locator,
        text: str,
        clear: bool = True,
        timeout: Optional[int] = None,
    ) -> None:
        """向输入框输入文本（默认先清空）。"""
        logger.info("向元素 {} 输入文本 (len={})", locator, len(text))
        element = self.find(locator, timeout=timeout)
        element.click()
        if clear:
            element.clear()
        if text:
            element.send_keys(text)

    def get_text(self, locator: Locator, timeout: Optional[int] = None) -> str:
        """获取元素文本。"""
        return self.find(locator, timeout=timeout).text

    def is_displayed(self, locator: Locator, timeout: int = 5) -> bool:
        """判断元素在指定超时内是否可见，不可见返回 False。"""
        try:
            self.find(locator, timeout=timeout)
            return True
        except TimeoutException:
            return False

    def wait_text_present(self, text: str, timeout: Optional[int] = None) -> bool:
        """等待包含指定文本的元素出现。"""
        wait_sec = self.timeout if timeout is None else timeout
        return self.is_displayed(self.by_text_contains(text), timeout=wait_sec)

    # ------------------------------------------------------------------
    # 手势与系统操作
    # ------------------------------------------------------------------
    def _swipe_coords(
        self, start_x: int, start_y: int, end_x: int, end_y: int, duration_ms: int = 500
    ) -> None:
        """使用 W3C Pointer Actions 执行滑动，兼容 Appium 2 / Selenium 4。"""
        finger = PointerInput(interaction.POINTER_TOUCH, "finger")
        actions = ActionBuilder(self.driver, mouse=finger)
        actions.pointer_action.move_to_location(start_x, start_y)
        actions.pointer_action.pointer_down()
        actions.pointer_action.pause(duration_ms / 1000.0)
        actions.pointer_action.move_to_location(end_x, end_y)
        actions.pointer_action.release()
        actions.perform()

    def swipe_up(self, ratio: float = 0.6, duration_ms: int = 500) -> None:
        """向上滑动屏幕（浏览下方内容）。"""
        size = self.driver.get_window_size()
        x = size["width"] // 2
        start_y = int(size["height"] * (0.5 + ratio / 2))
        end_y = int(size["height"] * (0.5 - ratio / 2))
        self._swipe_coords(x, start_y, x, end_y, duration_ms)

    def swipe_down(self, ratio: float = 0.6, duration_ms: int = 500) -> None:
        """向下滑动屏幕（下拉刷新或回到顶部）。"""
        size = self.driver.get_window_size()
        x = size["width"] // 2
        start_y = int(size["height"] * (0.5 - ratio / 2))
        end_y = int(size["height"] * (0.5 + ratio / 2))
        self._swipe_coords(x, start_y, x, end_y, duration_ms)

    def swipe_left(self, ratio: float = 0.6, duration_ms: int = 500) -> None:
        """向左滑动屏幕。"""
        size = self.driver.get_window_size()
        y = size["height"] // 2
        start_x = int(size["width"] * (0.5 + ratio / 2))
        end_x = int(size["width"] * (0.5 - ratio / 2))
        self._swipe_coords(start_x, y, end_x, y, duration_ms)

    def swipe_right(self, ratio: float = 0.6, duration_ms: int = 500) -> None:
        """向右滑动屏幕。"""
        size = self.driver.get_window_size()
        y = size["height"] // 2
        start_x = int(size["width"] * (0.5 - ratio / 2))
        end_x = int(size["width"] * (0.5 + ratio / 2))
        self._swipe_coords(start_x, y, end_x, y, duration_ms)

    def scroll_to_text(self, text: str) -> WebElement:
        """通过 UiScrollable 滚动查找指定文本的元素。"""
        escaped = self._escape_uiautomator_text(text)
        uiautomator_expr = (
            "new UiScrollable(new UiSelector().scrollable(true))"
            f'.scrollIntoView(new UiSelector().text("{escaped}"))'
        )
        return self.find((AppiumBy.ANDROID_UIAUTOMATOR, uiautomator_expr))

    def back(self) -> None:
        """触发系统返回键。"""
        logger.info("点击系统返回键")
        self.driver.back()

    def hide_keyboard(self) -> None:
        """尝试收起软键盘，键盘未弹出时忽略异常。"""
        try:
            self.driver.hide_keyboard()
        except WebDriverException:
            pass

    # ------------------------------------------------------------------
    # 截图与 Context 切换
    # ------------------------------------------------------------------
    def screenshot(self, name: str = "screenshot") -> Path:
        """截取当前屏幕并保存到 screenshots/ 目录，返回文件路径。"""
        safe_name = re.sub(r"[^0-9A-Za-z_\-\u4e00-\u9fff]+", "_", name).strip("_") or "shot"
        timestamp = datetime.now().strftime("%Y%m%d_%H%M%S_%f")[:-3]
        file_path = SCREENSHOT_DIR / f"{safe_name}_{timestamp}.png"
        self.driver.save_screenshot(str(file_path))
        logger.info("已保存截图: {}", file_path)
        return file_path

    def switch_to_webview(self, timeout: int = 10) -> bool:
        """尝试切换到 WEBVIEW 上下文。

        注意：被测 App 当前未开启 WebView.setWebContentsDebuggingEnabled(true)，
        因此在未开启调试的构建上此方法会返回 False。
        """
        def _find_webview(drv: WebDriver) -> Optional[str]:
            for ctx in drv.contexts:
                if "WEBVIEW" in ctx.upper():
                    return ctx
            return None

        try:
            webview_ctx = WebDriverWait(self.driver, timeout).until(_find_webview)
            if webview_ctx:
                self.driver.switch_to.context(webview_ctx)
                logger.info("已切换到 WEBVIEW 上下文: {}", webview_ctx)
                return True
        except TimeoutException:
            logger.warning(
                "未发现可用的 WEBVIEW 上下文（当前 contexts={}），请确认 debug 包已开启 WebView 调试。",
                self.driver.contexts,
            )
        return False

    def switch_to_native(self) -> None:
        """切换回 NATIVE_APP 原生上下文。"""
        self.driver.switch_to.context("NATIVE_APP")
        logger.info("已切换回 NATIVE_APP 上下文")
