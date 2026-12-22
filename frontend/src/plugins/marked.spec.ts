// DOMPurify does not sanitize in happy-dom.
// @vitest-environment jsdom
import { describe, expect, it } from 'vitest'
import renderMarkdown from './marked'

describe('# renderMarkdown', () => {
  it.each([
    ['<script>alert(1)</script>', 'script'],
    ['<img src="x" onerror="alert(1)">', 'onerror'],
    ['[link](javascript:alert(1))', 'javascript:'],
    ['<a href="&#106;avascript:alert(1)">x</a>', 'script:'],
    ['<iframe src="https://example.test"></iframe>', 'iframe'],
    ['<svg><a xlink:href="javascript:alert(1)">x</a></svg>', 'svg'],
    ['<p style="position:fixed" class="x" id="y">x</p>', 'style'],
    ['<img src="data:image/svg+xml,x">', 'data:'],
    ['<input type="text" name="password">', 'input'],
  ])('should remove unsafe content from %s', (markdown, unsafe) => {
    expect(renderMarkdown(markdown)).not.toContain(unsafe)
  })

  it('should keep formatting, safe links and task lists', () => {
    expect(renderMarkdown('**bold**')).toContain('<strong>bold</strong>')
    expect(renderMarkdown('[a](https://example.test/x)')).toContain('href="https://example.test/x"')
    expect(renderMarkdown('[a](/about)')).toContain('href="/about"')
    expect(renderMarkdown('```js\n1\n```')).toContain('class="language-js"')
    expect(renderMarkdown('- [x] done')).toContain('type="checkbox"')
  })
})
