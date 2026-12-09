import request from '../utils/request'

export interface CourseQuizItem {
  id?: number
  courseId: number
  question: string
  optionA: string
  optionB: string
  optionC?: string | null
  optionD?: string | null
  correctOption: 'A' | 'B' | 'C' | 'D'
  explanation?: string | null
  sortOrder?: number
}

/** 获取课程的课后互动选择题列表 */
export const getCourseQuizzes = (courseId: number | string) =>
  request.get(`/course/${courseId}/quizzes`, { silent: true })

/** 新增课程互动选择题（管理员 / 课程管理员） */
export const createCourseQuiz = (data: CourseQuizItem) =>
  request.post('/course/quiz', data)

/** 修改课程互动选择题（管理员 / 课程管理员） */
export const updateCourseQuiz = (id: number, data: CourseQuizItem) =>
  request.put(`/course/quiz/${id}`, data)

/** 删除课程互动选择题（管理员 / 课程管理员） */
export const deleteCourseQuiz = (id: number) =>
  request.delete(`/course/quiz/${id}`)
