const managerPages = new Set([
  '/admin/courses', '/admin/categories', '/admin/announcements',
  '/admin/prizes', '/admin/gov', '/admin/companion', '/admin/dict',
  '/admin/spark-tasks', '/admin/classification-review', '/admin/profile'
])

export const isManagementRole = (role: string) => role === 'admin' || role === 'course_manager'
export const managementHome = (role: string) => role === 'course_manager' ? '/admin/courses' : '/admin/dashboard'
export const canAccessAdminPage = (role: string, path: string) =>
  role === 'admin' || (role === 'course_manager' && managerPages.has(path))
