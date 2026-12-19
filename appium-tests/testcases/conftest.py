# -*- coding: utf-8 -*-
"""pytest 公共 fixture 与失败自动截图 hook。"""

from typing import Generator

import pytest
from appium.webdriver.webdriver import WebDriver

from config.settings import settings
from core.base_page import BasePage
from core.driver_factory import create_driver
from core.logger import logger
from pages.home_page import HomePage
from pages.login_page import LoginPage

try:
    import allure
except ImportError:  # pragma: no cover
    allure = None


@pytest.fixture(scope="session")
def driver() -> Generator[WebDriver, None, None]:
    """Session 级 Appium WebDriver：整个测试会话复用一个驱动连接。"""
    drv = create_driver(settings)
    yield drv
    logger.info("测试会话结束，关闭 Appium WebDriver。")
    drv.quit()


@pytest.fixture(scope="function", autouse=True)
def reset_app_before_test(driver: WebDriver) -> Generator[None, None, None]:
    """每条用例执行前重启被测 App，保证初始页面状态一致。"""
    pkg = settings.app_package
    if pkg:
        logger.info("用例前置：重启应用 {}", pkg)
        try:
            driver.terminate_app(pkg)
        except Exception as exc:  # noqa: BLE001
            logger.debug("terminate_app 忽略异常: {}", exc)
        driver.activate_app(pkg)
    yield


@pytest.fixture(scope="function")
def login_page(driver: WebDriver) -> LoginPage:
    """返回登录页对象。"""
    return LoginPage(driver)


@pytest.fixture(scope="function")
def home_page(driver: WebDriver) -> HomePage:
    """返回首页对象。"""
    return HomePage(driver)


@pytest.hookimpl(hookwrapper=True, tryfirst=True)
def pytest_runtest_makereport(item: pytest.Item, call: pytest.CallInfo):
    """用例执行失败时自动截图，并在安装 allure 时附加到测试报告。"""
    outcome = yield
    rep = outcome.get_result()

    if rep.when == "call" and rep.failed:
        drv = item.funcargs.get("driver")
        if drv is None:
            return
        try:
            shot_path = BasePage(drv).screenshot(name=f"fail_{item.name}")
            if allure is not None and shot_path.is_file():
                allure.attach.file(
                    str(shot_path),
                    name=f"失败截图 - {item.name}",
                    attachment_type=allure.attachment_type.PNG,
                )
        except Exception as exc:  # noqa: BLE001
            logger.error("失败截图保存异常: {}", exc)
