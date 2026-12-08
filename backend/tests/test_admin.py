"""管理端权限、用户与后台维护功能测试。

说明：
    公告一律以草稿状态（status=0）创建，避免触发向全体学员扇出消息；
    分类、课程、公告、奖品均在用例结束后删除。
"""
from __future__ import annotations

import pytest

from conftest import (
    Client,
    TempUser,
    assert_business_error,
    assert_ok,
    page_records,
    unique_name,
)


# ======================== 权限隔离 ========================


@pytest.mark.parametrize(
    "path",
    ["/api/user/list", "/api/role/list", "/api/config/list", "/api/log/page", "/api/menu/list"],
)
def test_admin_api_forbidden_for_user(user_client: Client, path: str):
    """普通学员访问管理员接口返回 403。"""
    resp = user_client.get(path, params={"page": 1, "size": 10})
    assert resp.status_code == 403, f"{path} 应拒绝普通用户，实际：{resp}"


def test_user_cannot_write_course(user_client: Client):
    """普通学员不能新增课程。"""
    resp = user_client.post("/api/course/add", json={"title": "越权课程"})
    assert resp.status_code == 403, f"普通用户新增课程应返回 403：{resp}"


def test_user_cannot_save_announcement(user_client: Client):
    """普通学员不能发布公告。"""
    resp = user_client.post(
        "/api/announcement/admin/save",
        json={"title": "越权公告", "content": "x", "status": 0},
    )
    assert resp.status_code == 403, f"普通用户保存公告应返回 403：{resp}"


# ======================== 管理员基础查询 ========================


def test_admin_user_list(admin_client: Client):
    """用户列表分页正常，且不下发密码。"""
    data = assert_ok(
        admin_client.get("/api/user/list", params={"page": 1, "size": 10}),
        "管理员查询用户",
    )
    records = page_records(data)
    assert isinstance(records, list)
    for item in records:
        assert item.get("password") is None, f"用户列表泄露密码：{item.get('username')}"
        assert item.get("id"), "用户记录缺少 id"


def test_admin_user_search(admin_client: Client, temp_user: TempUser):
    """按用户名搜索可命中临时账号。"""
    data = assert_ok(
        admin_client.get("/api/user/list", params={"page": 1, "size": 10, "keyword": temp_user.username}),
        "搜索用户",
    )
    records = page_records(data)
    assert any(item["username"] == temp_user.username for item in records), "搜索结果缺少临时账号"


def test_admin_role_and_menu(admin_client: Client):
    """角色列表与菜单树可读。"""
    roles = assert_ok(admin_client.get("/api/role/list"), "查询角色")
    assert isinstance(roles, list) and roles
    assert any(role.get("roleKey") for role in roles), "角色缺少 roleKey"

    menus = assert_ok(admin_client.get("/api/menu/list"), "查询菜单树")
    assert isinstance(menus, list) and menus
    assert all(menu.get("menuName") for menu in menus), "菜单节点缺少 menuName"


def test_admin_config_list(admin_client: Client):
    """系统参数列表可读。"""
    data = assert_ok(admin_client.get("/api/config/list"), "查询系统参数")
    assert isinstance(data, list)
    for item in data:
        assert item.get("configKey"), f"系统参数缺少 configKey：{item}"


def test_admin_operation_log_page(admin_client: Client):
    """操作日志分页结构正确。"""
    data = assert_ok(
        admin_client.get("/api/log/page", params={"page": 1, "size": 10}),
        "查询操作日志",
    )
    assert isinstance(page_records(data), list)
    assert "total" in data, f"操作日志缺少 total：{data}"


# ======================== 公告维护 ========================


def _find_announcement(client: Client, title: str) -> dict | None:
    data = assert_ok(
        client.get("/api/announcement/admin/page", params={"page": 1, "size": 100}),
        "查询公告分页",
    )
    for item in page_records(data):
        if item.get("title") == title:
            return item
    return None


def test_announcement_crud(admin_client: Client):
    """公告新增、修改、删除闭环（草稿状态）。"""
    title = "功能测试公告" + unique_name("")
    ann_id = None
    try:
        assert_ok(
            admin_client.post(
                "/api/announcement/admin/save",
                json={"title": title, "content": "自动化测试公告内容", "annType": "SYSTEM", "status": 0},
            ),
            "新增公告",
        )
        saved = _find_announcement(admin_client, title)
        assert saved, "新增的公告未出现在管理端列表"
        ann_id = saved["id"]

        new_title = title + "-已改"
        assert_ok(
            admin_client.post(
                "/api/announcement/admin/save",
                json={
                    "id": ann_id,
                    "title": new_title,
                    "content": "自动化测试公告内容",
                    "annType": "SYSTEM",
                    "status": 0,
                },
            ),
            "修改公告",
        )
        assert _find_announcement(admin_client, new_title), "公告标题修改未生效"

        assert_ok(admin_client.delete(f"/api/announcement/admin/delete/{ann_id}"), "删除公告")
        ann_id = None
        assert _find_announcement(admin_client, new_title) is None, "公告删除后仍可查到"
    finally:
        if ann_id:
            admin_client.delete(f"/api/announcement/admin/delete/{ann_id}")


def test_published_announcement_list(user_client: Client):
    """老人端公告列表只展示已发布公告。"""
    data = assert_ok(user_client.get("/api/announcement/list"), "查询已发布公告")
    assert isinstance(data, list)
    for item in data:
        assert item.get("status") == 1, f"老人端出现未发布公告：{item.get('title')}"


# ======================== 分类与课程维护 ========================


def test_category_and_course_crud(admin_client: Client):
    """管理员可新增分类和课程，课程可被前台检索、修改、删除。"""
    category_name = unique_name("测试分类")
    course_title = unique_name("测试课程")
    category_id = None
    course_id = None
    try:
        assert_ok(
            admin_client.post(
                "/api/category/add",
                json={"parentId": 0, "name": category_name, "sort": 999, "status": 1},
            ),
            "新增分类",
        )
        flat = assert_ok(admin_client.get("/api/category/list", params={"flat": "true"}), "查询分类")
        matched = [item for item in flat if item["name"] == category_name]
        assert matched, "新增分类未出现在分类列表中"
        category_id = matched[0]["id"]

        assert_ok(
            admin_client.post(
                "/api/course/add",
                json={
                    "categoryId": category_id,
                    "title": course_title,
                    "intro": "自动化测试课程简介",
                    "duration": 10,
                    "pointsReward": 1,
                    "status": 1,
                },
            ),
            "新增课程",
        )
        page = assert_ok(
            admin_client.get("/api/course/list", params={"page": 1, "size": 20, "keyword": course_title}),
            "检索新增课程",
        )
        records = page_records(page)
        matched_course = [item for item in records if item["title"] == course_title]
        assert matched_course, "新增课程未出现在课程列表"
        course_id = matched_course[0]["id"]
        assert matched_course[0].get("categoryName") == category_name, "课程未带出分类名称"

        detail = assert_ok(admin_client.get(f"/api/course/{course_id}"), "查询新增课程详情")
        assert detail["course"]["id"] == course_id

        updated_title = course_title + "-已改"
        assert_ok(
            admin_client.put(
                "/api/course/update",
                json={"id": course_id, "title": updated_title},
            ),
            "修改课程",
        )
        detail = assert_ok(admin_client.get(f"/api/course/{course_id}"), "查询修改后的课程")
        assert detail["course"]["title"] == updated_title

        assert_ok(admin_client.delete(f"/api/course/delete/{course_id}"), "删除课程")
        course_id = None
        resp = admin_client.get(f"/api/course/{matched_course[0]['id']}")
        assert_business_error(resp, "课程不存在")
    finally:
        if course_id:
            admin_client.delete(f"/api/course/delete/{course_id}")
        if category_id:
            admin_client.delete(f"/api/category/{category_id}")


# ======================== 奖品维护 ========================


def test_prize_crud(admin_client: Client):
    """管理员新增奖品后可在管理列表看到，删除后消失。"""
    name = unique_name("测试奖品")
    prize_id = None
    try:
        assert_ok(
            admin_client.post(
                "/api/prize/admin/save",
                json={"name": name, "pointsCost": 1, "stock": 1, "status": 1, "description": "自动化测试"},
            ),
            "新增奖品",
        )
        prizes = assert_ok(admin_client.get("/api/prize/admin/list"), "查询管理端奖品")
        matched = [item for item in prizes if item["name"] == name]
        assert matched, "新增奖品未出现在管理端列表"
        prize_id = matched[0]["id"]

        assert_ok(admin_client.delete(f"/api/prize/admin/delete/{prize_id}"), "删除奖品")
        prize_id = None
        prizes = assert_ok(admin_client.get("/api/prize/admin/list"))
        assert not [item for item in prizes if item["name"] == name], "奖品删除后仍存在"
    finally:
        if prize_id:
            admin_client.delete(f"/api/prize/admin/delete/{prize_id}")
