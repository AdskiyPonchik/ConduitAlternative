import createDOMPurify from 'dompurify'
import { marked } from 'marked'

const allowedAttributes: Record<string, string[]> = {
  a: ['href', 'name', 'target', 'title'],
  img: ['src', 'alt', 'title'],
  i: ['class'],
  h1: ['id'], h2: ['id'], h3: ['id'], h4: ['id'], h5: ['id'], h6: ['id'],
  ol: ['start'],
  code: ['class'],
  th: ['align', 'rowspan'],
  td: ['align'],
  input: ['disabled', 'type', 'checked'],
}

const purifier = createDOMPurify(window)

// DOMPurify has one attribute list for all tags; this keeps the list separate for each tag.
purifier.addHook('uponSanitizeAttribute', (element, data) => {
  const allowed = allowedAttributes[element.nodeName.toLowerCase()] ?? []
  // DOMPurify accepts data: images regardless of ALLOWED_URI_REGEXP.
  if (!allowed.includes(data.attrName) || /^\s*data:/i.test(data.attrValue)) data.keepAttr = false
})

// Task lists are the only accepted form controls.
purifier.addHook('afterSanitizeAttributes', element => {
  if (element.nodeName.toLowerCase() === 'input'
    && !(element.getAttribute('type') === 'checkbox' && element.hasAttribute('disabled'))) element.remove()
})

function renderMarkdown(markdown?: string): string {
  if (!markdown) return ''

  return purifier.sanitize(marked(markdown, { async: false }), {
    ALLOWED_TAGS: ['a', 'article', 'b', 'blockquote', 'br', 'caption', 'code', 'del', 'details', 'div', 'em',
      'h1', 'h2', 'h3', 'h4', 'h5', 'h6', 'hr', 'i', 'img', 'input', 'ins', 'kbd', 'li', 'main',
      'ol', 'p', 'pre', 'section', 'span', 'strike', 'strong', 'sub', 'summary', 'sup',
      'table', 'tbody', 'td', 'th', 'thead', 'tr', 'u', 'ul', '#text'],
    ALLOWED_ATTR: [...new Set(Object.values(allowedAttributes).flat())],
    ALLOW_DATA_ATTR: false,
    ALLOW_ARIA_ATTR: false,
    // http, https, mailto and relative addresses.
    ALLOWED_URI_REGEXP: /^(?:(?:https?|mailto):|[^a-z]|[a-z+.-]+(?:[^a-z+.\-:]|$))/i,
  })
}

export default renderMarkdown
