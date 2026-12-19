# -*- coding: utf-8 -*-
"""日志封装模块：基于 loguru，同时输出到控制台和按日切分的日志文件。"""

import sys
from datetime import datetime

from loguru import logger

from config.settings import LOG_DIR

_INITIALIZED = False


def setup_logger() -> None:
    """初始化 loguru 日志处理器（幂等，重复调用不会重复绑定）。"""
    global _INITIALIZED
    if _INITIALIZED:
        return

    logger.remove()
    log_format = (
        "<green>{time:YYYY-MM-DD HH:mm:ss}</green> | "
        "<level>{level: <8}</level> | "
        "<cyan>{name}</cyan>:<cyan>{function}</cyan>:<cyan>{line}</cyan> - "
        "<level>{message}</level>"
    )

    # 控制台输出
    logger.add(sys.stdout, level="INFO", format=log_format, enqueue=False)

    # 按日文件输出：logs/test_YYYY-MM-DD.log
    today = datetime.now().strftime("%Y-%m-%d")
    log_file = LOG_DIR / f"test_{today}.log"
    logger.add(
        str(log_file),
        level="DEBUG",
        format="{time:YYYY-MM-DD HH:mm:ss} | {level: <8} | {name}:{function}:{line} - {message}",
        encoding="utf-8",
        rotation="00:00",
        retention="7 days",
    )

    _INITIALIZED = True


setup_logger()

__all__ = ["logger", "setup_logger"]
