# -*- coding: utf-8 -*-
"""YAML 文件读取工具。"""

from pathlib import Path
from typing import Any, Union

import yaml


def load_yaml(path: Union[str, Path]) -> Any:
    """以 UTF-8 编码读取 YAML 文件内容。"""
    file_path = Path(path)
    with file_path.open("r", encoding="utf-8") as f:
        return yaml.safe_load(f)
