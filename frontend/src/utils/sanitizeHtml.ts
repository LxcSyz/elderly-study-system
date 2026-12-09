import { mediaUrl } from './api-base'

const ALLOWED_TAGS = new Set([
  'p', 'br', 'div', 'span', 'h1', 'h2', 'h3', 'h4', 'h5', 'h6',
  'strong', 'b', 'em', 'i', 'u', 's', 'del', 'blockquote',
  'ul', 'ol', 'li', 'img', 'a', 'table', 'thead', 'tbody', 'tr', 'th', 'td',
  'hr', 'figure', 'figcaption', 'pre', 'code', 'sub', 'sup'
])

const DROP_CONTENT_TAGS = new Set([
  'script', 'style', 'iframe', 'object', 'embed', 'applet',
  'form', 'input', 'button', 'textarea', 'select', 'option',
  'svg', 'math', 'link', 'meta', 'base', 'template', 'noscript'
])

const GLOBAL_ATTRS = new Set(['class', 'title', 'dir', 'lang'])
const TAG_ATTRS: Record<string, Set<string>> = {
  a: new Set(['href', 'target', 'rel']),
  img: new Set(['src', 'alt', 'width', 'height', 'loading']),
  td: new Set(['colspan', 'rowspan']),
  th: new Set(['colspan', 'rowspan'])
}

function isSafeUrl(value: string, allowDataImage: boolean): boolean {
  const trimmed = value.trim()
  if (!trimmed) return false
  if (trimmed.startsWith('/') || trimmed.startsWith('./') || trimmed.startsWith('../') || trimmed.startsWith('#')) {
    return true
  }
  const lower = trimmed.replace(/[\u0000-\u0020]+/g, '').toLowerCase()
  if (lower.startsWith('http://') || lower.startsWith('https://')) {
    return true
  }
  if (allowDataImage && /^data:image\/(png|jpe?g|gif|webp);base64,/i.test(lower)) {
    return true
  }
  return false
}

function cleanStyle(styleValue: string): string {
  const safeParts: string[] = []
  const allowedProps = new Set([
    'color', 'background-color', 'font-size', 'font-weight', 'font-style',
    'text-align', 'text-decoration', 'line-height', 'margin', 'margin-top',
    'margin-bottom', 'margin-left', 'margin-right', 'padding', 'padding-left',
    'border-radius', 'max-width', 'width'
  ])
  for (const decl of styleValue.split(';')) {
    const idx = decl.indexOf(':')
    if (idx <= 0) continue
    const prop = decl.slice(0, idx).trim().toLowerCase()
    const val = decl.slice(idx + 1).trim()
    if (!allowedProps.has(prop)) continue
    if (/expression\s*\(|javascript:|url\s*\(|@import/i.test(val)) continue
    safeParts.push(`${prop}: ${val}`)
  }
  return safeParts.join('; ')
}

function walkAndClean(node: Node) {
  const children = Array.from(node.childNodes)
  for (const child of children) {
    if (child.nodeType === Node.COMMENT_NODE) {
      node.removeChild(child)
      continue
    }
    if (child.nodeType !== Node.ELEMENT_NODE) continue

    const el = child as Element
    const tag = el.tagName.toLowerCase()
    if (DROP_CONTENT_TAGS.has(tag)) {
      node.removeChild(el)
      continue
    }
    if (!ALLOWED_TAGS.has(tag)) {
      walkAndClean(el)
      while (el.firstChild) {
        node.insertBefore(el.firstChild, el)
      }
      node.removeChild(el)
      continue
    }

    const allowedForTag = TAG_ATTRS[tag]
    for (const attr of Array.from(el.attributes)) {
      const name = attr.name.toLowerCase()
      if (name.startsWith('on')) {
        el.removeAttribute(attr.name)
        continue
      }
      if (name === 'style') {
        const cleaned = cleanStyle(attr.value)
        if (cleaned) el.setAttribute('style', cleaned)
        else el.removeAttribute(attr.name)
        continue
      }
      if (!GLOBAL_ATTRS.has(name) && !(allowedForTag && allowedForTag.has(name))) {
        el.removeAttribute(attr.name)
        continue
      }
      if (name === 'href' && !isSafeUrl(attr.value, false)) {
        el.removeAttribute(attr.name)
      } else if (name === 'src') {
        if (!isSafeUrl(attr.value, true)) {
          el.removeAttribute(attr.name)
        } else if (attr.value.trim().startsWith('/uploads/')) {
          el.setAttribute('src', mediaUrl(attr.value.trim()))
        }
      }
    }

    if (tag === 'a' && el.getAttribute('target') === '_blank') {
      el.setAttribute('rel', 'noopener noreferrer')
    }
    walkAndClean(el)
  }
}

/** 净化课程富文本 HTML，过滤脚本、事件处理器与危险协议。 */
export function sanitizeHtml(html: string | null | undefined): string {
  const raw = String(html || '')
  if (!raw) return ''
  if (typeof DOMParser === 'undefined') {
    return raw.replace(/<script[\s\S]*?>[\s\S]*?<\/script>/gi, '')
  }
  const doc = new DOMParser().parseFromString(raw, 'text/html')
  walkAndClean(doc.body)
  return doc.body.innerHTML
}
