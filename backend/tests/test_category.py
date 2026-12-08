"""课程分类功能测试。"""
from __future__ import annotations

import pytest

from conftest import Client, assert_ok


def test_category_tree(user_client: Client):
    """默认返回两级分类树，顶级节点带 children，节点字段为 name。"""
    data = assert_ok(user_client.get("/api/category/list"), "查询分类树")
    assert isinstance(data, list) and data, "分类树为空"
    top = data[0]
    assert "children" in top, f"分类树节点缺少 children：{top}"
    assert top.get("name"), f"分类树节点缺少名称：{top}"
    for child in top.get("children") or []:
        assert child.get("name"), f"子分类缺少名称：{child}"


def test_category_flat(user_client: Client):
    """flat=true 返回扁平列表，包含子分类。"""
    tree = assert_ok(user_client.get("/api/category/list")) or []
    flat = assert_ok(user_client.get("/api/category/list", params={"flat": "true"}), "查询扁平分类")
    assert isinstance(flat, list) and flat
    flat_ids = {item["id"] for item in flat}
    for top in tree:
        for child in top.get("children") or []:
            assert child["id"] in flat_ids, f"扁平列表缺少子分类 {child['name']}"


def test_category_requires_login(anon: Client):
    """分类接口要求登录（前端请求均携带 token）。"""
    resp = anon.get("/api/category/list")
    assert resp.status_code == 401, f"未登录访问分类应返回 401：{resp}"


def test_category_name_not_empty(user_client: Client):
    """所有分类都有名称，避免前端出现空白分类。"""
    flat = assert_ok(user_client.get("/api/category/list", params={"flat": "true"})) or []
    if not flat:
        pytest.skip("分类库为空")
    empty = [item for item in flat if not (item.get("name") or "").strip()]
    assert not empty, f"存在名称为空的分类：{empty}"
