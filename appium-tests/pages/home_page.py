# -*- coding: utf-8 -*-
"""首页 Page Object（对应前端 frontend/src/views/Home.vue）。"""

from core.base_page import BasePage, Locator


class HomePage(BasePage):
    """学习系统首页封装。

    说明：定位器为初始示例，请根据实际页面使用 Appium Inspector 校准。
    """

    # 根据实际页面用 Appium Inspector 校准
    TAB_HOME: Locator = BasePage.by_text("首页")
    TAB_COURSES: Locator = BasePage.by_text("课程")
    TAB_MINE: Locator = BasePage.by_text("我的")

    def is_loaded(self, timeout: int = 15) -> bool:
        """判断首页是否加载完成（底部导航“首页”或“我的”任一可见）。"""
        return self.is_displayed(self.TAB_HOME, timeout=timeout) or self.is_displayed(
            self.TAB_MINE, timeout=5
        )
