"""学习进度与学习记录功能测试（使用临时账号）。"""
from __future__ import annotations

from conftest import TempUser, assert_business_error, assert_ok


def _find_record(client, course_id: int, required: bool = True):
    records = assert_ok(client.get("/api/study/record/list"), "查询学习记录")
    for item in records:
        if item.get("courseId") == course_id:
            return item
    if required:
        raise AssertionError(f"学习记录中找不到课程 {course_id}：{records}")
    return None


def test_study_progress_flow(temp_user: TempUser, any_course: dict):
    """上报学习进度后可在记录与课程详情中看到进度和时长。"""
    client = temp_user.client
    course_id = any_course["id"]

    assert_ok(
        client.post("/api/study/record/save", json={"courseId": course_id, "progress": 30, "studyTime": 5}),
        "上报学习进度",
    )
    record = _find_record(client, course_id)
    assert record["progress"] >= 30, f"进度未保存：{record}"
    assert record["studyTime"] >= 5, f"学习时长未累计：{record}"
    assert record.get("courseTitle"), "学习记录缺少课程标题"

    detail = assert_ok(client.get(f"/api/course/{course_id}"), "查询课程详情")
    assert (detail.get("progress") or 0) >= 30, f"课程详情未回显学习进度：{detail}"


def test_study_finish_and_accumulate(temp_user: TempUser, any_course: dict):
    """完成课程后标记完成，时长按会话累加。"""
    client = temp_user.client
    course_id = any_course["id"]
    before = _find_record(client, course_id, required=False)
    before_time = before["studyTime"] if before else 0

    assert_ok(
        client.post("/api/study/record/save", json={"courseId": course_id, "progress": 100, "studyTime": 3}),
        "上报完成进度",
    )
    record = _find_record(client, course_id)
    assert record["progress"] == 100, f"进度应为 100：{record}"
    assert record["isFinish"] == 1, f"完成标记未生效：{record}"
    assert record["studyTime"] == before_time + 3, f"学习时长未正确累加：{record}"


def test_study_progress_clamped(temp_user: TempUser, any_course: dict):
    """超出 0-100 的进度被服务端截断。"""
    client = temp_user.client
    course_id = any_course["id"]
    assert_ok(
        client.post("/api/study/record/save", json={"courseId": course_id, "progress": 150}),
        "上报越界进度",
    )
    record = _find_record(client, course_id)
    assert 0 <= record["progress"] <= 100, f"进度未被限制在 0-100：{record}"


def test_study_course_not_exists(temp_user: TempUser):
    """不存在的课程无法上报学习进度。"""
    resp = temp_user.client.post(
        "/api/study/record/save",
        json={"courseId": 99999999, "progress": 10, "studyTime": 1},
    )
    assert_business_error(resp, "课程不存在")


def test_study_record_requires_login(anon):
    """学习记录接口要求登录。"""
    resp = anon.get("/api/study/record/list")
    assert resp.status_code == 401, f"未登录应返回 401：{resp}"
