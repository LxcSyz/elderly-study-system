# -*- coding: utf-8 -*-
"""Appium 自动化测试一键运行入口。"""

import argparse
import shutil
import subprocess
import sys
from pathlib import Path

import pytest

from config.settings import REPORT_DIR


def parse_args() -> argparse.Namespace:
    parser = argparse.ArgumentParser(description="运行老年数字素养学习系统 App 自动化测试")
    parser.add_argument(
        "-m",
        "--mark",
        default="",
        help="pytest marker 表达式，例如: smoke、login 或 'smoke or login'",
    )
    parser.add_argument(
        "-k",
        "--keyword",
        default="",
        help="按用例名称关键字过滤，例如: test_empty",
    )
    parser.add_argument(
        "--reruns",
        type=int,
        default=0,
        help="失败重试次数（默认 0）",
    )
    return parser.parse_args()


def generate_allure_report(results_dir: Path, report_dir: Path) -> None:
    """若本机已安装 allure CLI，则自动生成 HTML 报告。"""
    allure_bin = shutil.which("allure")
    if not allure_bin:
        print("[提示] 未检测到 allure 命令，跳过 HTML 报告生成。结果目录:", results_dir)
        return

    cmd = [allure_bin, "generate", str(results_dir), "-o", str(report_dir), "--clean"]
    print(f"[信息] 正在生成 Allure HTML 报告: {' '.join(cmd)}")
    proc = subprocess.run(cmd, check=False)
    if proc.returncode == 0:
        print(f"[成功] Allure 报告已生成: {report_dir / 'index.html'}")
    else:
        print(f"[警告] Allure 报告生成失败，退出码: {proc.returncode}")


def main() -> int:
    args = parse_args()
    results_dir = REPORT_DIR / "allure-results"
    html_dir = REPORT_DIR / "allure-report"

    pytest_args = []
    if args.mark:
        pytest_args.extend(["-m", args.mark])
    if args.keyword:
        pytest_args.extend(["-k", args.keyword])
    if args.reruns > 0:
        pytest_args.extend(["--reruns", str(args.reruns)])

    exit_code = pytest.main(pytest_args)
    if results_dir.exists():
        generate_allure_report(results_dir, html_dir)
    return exit_code


if __name__ == "__main__":
    sys.exit(main())
