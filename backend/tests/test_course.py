"""课程浏览、搜索、详情与推荐功能测试。"""
from __future__ import annotations

import pytest

from conftest import Client, assert_business_error, assert_ok, page_records


def test_course_list_anonymous(anon: Client):
    """课程列表允许匿名浏览，返回分页结构。"""
    data = assert_ok(anon.get("/api/course/list", params={"page": 1, "size": 10}), "匿名查询课程")
    assert isinstance(data, dict), f"课程分页应为对象：{data}"
    assert isinstance(page_records(data), list)
    assert data.get("size") == 10, f"分页大小未生效：{data}"
    assert isinstance(data.get("total"), int), f"分页结果缺少 total：{data}"


def test_course_list_pagination(user_client: Client):
    """第二页记录与第一页不重复。"""
    page1 = page_records(assert_ok(user_client.get("/api/course/list", params={"page": 1, "size": 2})))
    page2 = page_records(assert_ok(user_client.get("/api/course/list", params={"page": 2, "size": 2})))
    if len(page1) < 2 or not page2:
        return  # 数据不足两页，跳过交叉校验
    ids1 = {item["id"] for item in page1}
    ids2 = {item["id"] for item in page2}
    assert not ids1 & ids2, f"分页出现重复课程：{ids1 & ids2}"


def test_course_list_keyword(user_client: Client, any_course: dict):
    """关键字搜索只返回标题包含关键字的课程。"""
    keyword = any_course["title"][:2]
    data = assert_ok(
        user_client.get("/api/course/list", params={"page": 1, "size": 20, "keyword": keyword}),
        "关键字搜索",
    )
    records = page_records(data)
    assert records, f"关键字「{keyword}」未搜到课程"
    assert all(keyword in item["title"] for item in records), "搜索结果包含不匹配关键字的课程"


def test_course_list_by_category(user_client: Client, category_id: int):
    """按分类筛选时返回课程的分类必须属于该分类或其子分类。"""
    categories = assert_ok(user_client.get("/api/category/list", params={"flat": "true"})) or []
    allowed = {category_id}
    allowed.update(item["id"] for item in categories if item.get("parentId") == category_id)

    data = assert_ok(
        user_client.get("/api/course/list", params={"page": 1, "size": 50, "categoryId": category_id}),
        "分类筛选课程",
    )
    records = page_records(data)
    if not records:
        pytest.skip(f"分类 {category_id} 下没有课程，无法验证筛选")
    mismatched = [item["title"] for item in records if item.get("categoryId") not in allowed]
    assert not mismatched, f"分类筛选返回了其他分类的课程：{mismatched}"


def test_course_detail(user_client: Client, any_course: dict):
    """课程详情返回课程对象与当前用户学习进度。"""
    data = assert_ok(user_client.get(f"/api/course/{any_course['id']}"), "查询课程详情")
    assert data["course"]["id"] == any_course["id"]
    assert data["course"]["title"] == any_course["title"]
    assert "progress" in data, "课程详情缺少学习进度字段"


def test_course_detail_not_exists(user_client: Client):
    """不存在的课程返回明确的业务提示。"""
    resp = user_client.get("/api/course/99999999")
    assert_business_error(resp, "课程不存在")


def test_course_recommend(user_client: Client):
    """推荐接口返回课程数组，元素可包含推荐来源说明。"""
    data = assert_ok(user_client.get("/api/course/recommend"), "查询推荐课程")
    assert isinstance(data, list), f"推荐结果应为数组：{type(data)}"
    for item in data[:5]:
        assert item.get("id"), "推荐课程缺少 id"
