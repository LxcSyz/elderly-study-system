"""老年素养学习系统功能测试公共配置。

运行方式（在项目根目录执行）：
    D:\\Anaconda\\python.exe -m pytest backend/tests -v
    D:\\Anaconda\\python.exe -m pytest backend/tests -v -m "not external"

可选环境变量：
    API_BASE_URL       后端地址，默认 http://127.0.0.1:8081
    QA_USER            老年学员账号，默认 demo_laoren
    QA_PASSWORD        老年学员密码，默认 123456
    QA_ADMIN           管理员账号，默认 demo_admin
    QA_ADMIN_PASSWORD  管理员密码，默认 123456

说明：
    1. 默认跳过标记为 external 的用例（AI 问答、天气等依赖外部服务），
       需要时追加 --run-external。
    2. 会改动数据的用例统一使用临时账号，并在会话结束时删除该账号。
    3. 创建的分类、课程、公告、奖品、提醒等资源由用例自身清理。
"""
from __future__ import annotations

import os
import random
import string
import time
from dataclasses import dataclass

import pytest
import requests

BASE_URL = os.getenv("API_BASE_URL", "http://127.0.0.1:8081").rstrip("/")
USER_NAME = os.getenv("QA_USER", "demo_laoren")
USER_PASSWORD = os.getenv("QA_PASSWORD", "123456")
ADMIN_NAME = os.getenv("QA_ADMIN", "demo_admin")
ADMIN_PASSWORD = os.getenv("QA_ADMIN_PASSWORD", "123456")

DEFAULT_TIMEOUT = 15


def pytest_addoption(parser: pytest.Parser) -> None:
    parser.addoption(
        "--run-external",
        action="store_true",
        default=False,
        help="运行依赖外部服务（AI 问答、天气等）的用例",
    )


def pytest_collection_modifyitems(config: pytest.Config, items: list[pytest.Item]) -> None:
    if config.getoption("--run-external"):
        return
    skip_external = pytest.mark.skip(reason="依赖外部服务，需要时加 --run-external")
    for item in items:
        if "external" in item.keywords:
            item.add_marker(skip_external)


@dataclass
class ApiResponse:
    """统一响应：HTTP 状态码 + body（{code, msg, data}）。"""

    status_code: int
    body: dict

    @property
    def code(self) -> int | None:
        return self.body.get("code")

    @property
    def msg(self) -> str:
        return self.body.get("msg") or ""

    @property
    def data(self):
        return self.body.get("data")

    def __repr__(self) -> str:  # pragma: no cover - 仅用于失败信息
        text = str(self.body)
        if len(text) > 500:
            text = text[:500] + "..."
        return f"<ApiResponse HTTP {self.status_code} {text}>"


class Client:
    """携带 token 的接口客户端。"""

    def __init__(self, base_url: str = BASE_URL, token: str | None = None) -> None:
        self.base_url = base_url
        self.token = token
        self.session = requests.Session()

    def request(self, method: str, path: str, *, timeout: int = DEFAULT_TIMEOUT, **kwargs) -> ApiResponse:
        headers = kwargs.pop("headers", {})
        if self.token:
            headers["Authorization"] = f"Bearer {self.token}"
        url = f"{self.base_url}{path}"
        try:
            raw = self.session.request(method, url, headers=headers, timeout=timeout, **kwargs)
        except requests.RequestException as exc:
            pytest.fail(f"请求 {method} {url} 失败：{exc}；请确认后端已在 {self.base_url} 启动")
        try:
            body = raw.json()
        except ValueError:
            body = {"_raw": raw.text}
        if not isinstance(body, dict):
            body = {"_data": body}
        return ApiResponse(raw.status_code, body)

    def get(self, path: str, **kwargs) -> ApiResponse:
        return self.request("GET", path, **kwargs)

    def post(self, path: str, **kwargs) -> ApiResponse:
        return self.request("POST", path, **kwargs)

    def put(self, path: str, **kwargs) -> ApiResponse:
        return self.request("PUT", path, **kwargs)

    def delete(self, path: str, **kwargs) -> ApiResponse:
        return self.request("DELETE", path, **kwargs)

    def login(self, username: str, password: str) -> dict:
        resp = self.post("/api/login", json={"username": username, "password": password})
        assert resp.code == 200, f"账号 {username} 登录失败：{resp}"
        assert resp.data and resp.data.get("token"), f"登录响应缺少 token：{resp}"
        self.token = resp.data["token"]
        return resp.data


# ======================== 断言与取值工具 ========================


def assert_ok(resp: ApiResponse, action: str = "") -> object:
    """断言接口成功，返回 data。"""
    prefix = f"{action} " if action else ""
    assert resp.status_code == 200, f"{prefix}HTTP 状态异常：{resp}"
    assert resp.code == 200, f"{prefix}业务失败：{resp}"
    return resp.data


def assert_business_error(resp: ApiResponse, keyword: str | None = None) -> ApiResponse:
    """断言业务失败（HTTP 200 + body.code != 200）。"""
    assert resp.status_code == 200, f"预期业务失败，实际 HTTP 状态异常：{resp}"
    assert resp.code != 200, f"预期业务失败，实际成功：{resp}"
    if keyword:
        assert keyword in resp.msg, f"错误提示未包含「{keyword}」：{resp}"
    return resp


def page_records(data) -> list:
    """取分页结果中的记录数组，兼容 records/list 或直接数组。"""
    if isinstance(data, list):
        return data
    if isinstance(data, dict):
        return data.get("records") or data.get("list") or []
    return []


def unique_name(prefix: str) -> str:
    """生成带时间戳的随机名称，避免与历史数据冲突。"""
    stamp = time.strftime("%m%d%H%M%S")
    suffix = "".join(random.choices(string.ascii_lowercase + string.digits, k=4))
    return f"{prefix}_{stamp}_{suffix}"


# ======================== 会话级夹具 ========================


@pytest.fixture(scope="session")
def anon() -> Client:
    """未登录客户端。"""
    return Client()


@pytest.fixture(scope="session")
def user_client() -> Client:
    """老年学员客户端（demo_laoren）。"""
    client = Client()
    client.login(USER_NAME, USER_PASSWORD)
    return client


@pytest.fixture(scope="session")
def admin_client() -> Client:
    """管理员客户端（demo_admin）。"""
    client = Client()
    client.login(ADMIN_NAME, ADMIN_PASSWORD)
    return client


@dataclass
class TempUser:
    client: Client
    user_id: int
    username: str
    password: str


@pytest.fixture(scope="session")
def temp_user(admin_client: Client) -> TempUser:
    """注册一个临时老年学员，用于写操作用例，结束后删除。"""
    username = unique_name("qa")
    password = "123456"
    resp = Client().post(
        "/api/register",
        json={"username": username, "password": password, "nickname": "功能测试老人"},
    )
    assert_ok(resp, "注册临时账号")

    client = Client()
    info = client.login(username, password)
    user_id = info["userInfo"]["id"]

    yield TempUser(client=client, user_id=user_id, username=username, password=password)

    # 清理：删除临时账号（即使用例失败也执行）
    admin_client.delete(f"/api/user/delete/{user_id}")


@pytest.fixture(scope="session")
def any_course(user_client: Client) -> dict:
    """取一门已上架课程，供依赖课程的用例复用。"""
    resp = user_client.get("/api/course/list", params={"page": 1, "size": 20})
    courses = page_records(assert_ok(resp, "查询课程列表"))
    if not courses:
        pytest.skip("课程库为空，跳过依赖课程的用例")
    return courses[0]


@pytest.fixture(scope="session")
def category_id(user_client: Client) -> int:
    """取一个可用分类 ID。"""
    resp = user_client.get("/api/category/list", params={"flat": "true"})
    categories = assert_ok(resp, "查询分类列表") or []
    if not categories:
        pytest.skip("分类库为空，跳过依赖分类的用例")
    return categories[0]["id"]
