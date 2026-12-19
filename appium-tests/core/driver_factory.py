# -*- coding: utf-8 -*-
"""Appium WebDriver 工厂模块。"""

from pathlib import Path
from typing import Any, Dict, Optional

from appium import webdriver
from appium.options.android import UiAutomator2Options

from config.settings import Settings, settings as default_settings
from core.logger import logger


def create_driver(
    cfg: Settings = default_settings,
    extra_caps: Optional[Dict[str, Any]] = None,
) -> webdriver.Remote:
    """根据配置创建 Android UiAutomator2 Appium WebDriver 实例。

    - 若配置中的 APK 文件不存在，则自动移除 ``app`` 能力键，改用
      ``appPackage`` + ``appActivity`` 启动设备上已安装的 App。
    """
    caps: Dict[str, Any] = dict(cfg.capabilities)
    if extra_caps:
        caps.update(extra_caps)

    app_path_str = caps.get("app")
    if app_path_str:
        app_file = Path(str(app_path_str))
        if not app_file.is_file():
            logger.warning(
                "未找到 APK 文件 ({})，将移除 'app' 能力并尝试通过 appPackage/appActivity 直接启动已安装应用。",
                app_file,
            )
            caps.pop("app", None)
        else:
            caps["app"] = str(app_file.resolve())

    options = UiAutomator2Options().load_capabilities(caps)
    logger.info("正在连接 Appium Server: {} | deviceName={}", cfg.appium_server, caps.get("deviceName"))
    driver = webdriver.Remote(command_executor=cfg.appium_server, options=options)

    if cfg.implicit_timeout > 0:
        driver.implicitly_wait(cfg.implicit_timeout)

    logger.info("Appium 会话创建成功，session_id={}", driver.session_id)
    return driver
