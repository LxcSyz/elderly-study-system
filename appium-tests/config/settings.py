# -*- coding: utf-8 -*-
"""配置加载模块：读取 config.yaml 并支持环境变量覆盖。"""

import os
from dataclasses import dataclass
from pathlib import Path
from typing import Any, Dict

import yaml

# 目录路径常量
CONFIG_DIR: Path = Path(__file__).resolve().parent
BASE_DIR: Path = CONFIG_DIR.parent
DATA_DIR: Path = BASE_DIR / "data"
REPORT_DIR: Path = BASE_DIR / "reports"
SCREENSHOT_DIR: Path = BASE_DIR / "screenshots"
LOG_DIR: Path = BASE_DIR / "logs"

# 运行时产物目录自动创建
for _dir in (REPORT_DIR, SCREENSHOT_DIR, LOG_DIR):
    _dir.mkdir(parents=True, exist_ok=True)


@dataclass
class Settings:
    """全局测试配置对象。"""

    appium_server: str
    capabilities: Dict[str, Any]
    timeouts: Dict[str, int]
    accounts: Dict[str, Dict[str, str]]

    @property
    def app_package(self) -> str:
        return str(self.capabilities.get("appPackage", ""))

    @property
    def app_activity(self) -> str:
        return str(self.capabilities.get("appActivity", ""))

    @property
    def explicit_timeout(self) -> int:
        return int(self.timeouts.get("explicit", 15))

    @property
    def implicit_timeout(self) -> int:
        return int(self.timeouts.get("implicit", 0))

    @property
    def page_load_timeout(self) -> int:
        return int(self.timeouts.get("page_load", 30))

    @property
    def normal_user(self) -> Dict[str, str]:
        return self.accounts.get("normal_user", {})


def _resolve_app_path(raw_path: str) -> str:
    """将 APK 路径解析为绝对路径（相对路径基于 appium-tests 根目录）。"""
    path = Path(raw_path)
    if not path.is_absolute():
        path = (BASE_DIR / path).resolve()
    return str(path)


def load_settings(config_path: Path = CONFIG_DIR / "config.yaml") -> Settings:
    """加载 YAML 配置并应用环境变量覆盖。"""
    with config_path.open("r", encoding="utf-8") as f:
        raw: Dict[str, Any] = yaml.safe_load(f) or {}

    appium_server = os.getenv("APPIUM_SERVER") or raw.get("appium_server", "http://127.0.0.1:4723")

    capabilities: Dict[str, Any] = dict(raw.get("capabilities", {}))
    if os.getenv("DEVICE_NAME"):
        capabilities["deviceName"] = os.environ["DEVICE_NAME"]

    app_override = os.getenv("APP_PATH")
    if app_override:
        capabilities["app"] = _resolve_app_path(app_override)
    elif capabilities.get("app"):
        capabilities["app"] = _resolve_app_path(str(capabilities["app"]))

    timeouts: Dict[str, int] = {
        "implicit": int(raw.get("timeouts", {}).get("implicit", 0)),
        "explicit": int(raw.get("timeouts", {}).get("explicit", 15)),
        "page_load": int(raw.get("timeouts", {}).get("page_load", 30)),
    }

    accounts: Dict[str, Dict[str, str]] = {
        k: dict(v) for k, v in (raw.get("accounts") or {}).items()
    }
    normal_user = accounts.setdefault("normal_user", {})
    if os.getenv("TEST_USERNAME"):
        normal_user["username"] = os.environ["TEST_USERNAME"]
    if os.getenv("TEST_PASSWORD"):
        normal_user["password"] = os.environ["TEST_PASSWORD"]

    return Settings(
        appium_server=appium_server,
        capabilities=capabilities,
        timeouts=timeouts,
        accounts=accounts,
    )


settings: Settings = load_settings()
