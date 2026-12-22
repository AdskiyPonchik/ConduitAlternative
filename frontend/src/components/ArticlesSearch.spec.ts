import { describe, expect, it } from 'vitest'
import { fireEvent, render } from '@testing-library/vue'
import fixtures from 'src/utils/test/fixtures'
import { asyncWrapper, createTestRouter, flushPromises, renderOptions, setupMockServer } from 'src/utils/test/test.utils'
import AppNavigation from './AppNavigation.vue'
import ArticlesList from './ArticlesList.vue'

describe('# Article search', () => {
  const server = setupMockServer(
    ['GET', '/api/search*', { articles: [fixtures.article], articlesCount: 1 }],
  )

  it('should open the search page from the navigation field', async () => {
    const router = createTestRouter()
    await router.push('/')
    const { getByRole } = render(AppNavigation, renderOptions({ router }))
    const field = getByRole('searchbox', { name: 'Search articles' })

    await fireEvent.update(field, '   ')
    await fireEvent.submit(field)
    await flushPromises()
    expect(router.currentRoute.value.name).toBe('global-feed')

    await fireEvent.update(field, '  c++ & java ')
    await fireEvent.submit(field)
    await flushPromises()
    expect(router.currentRoute.value).toMatchObject({ name: 'search', query: { q: 'c++ & java' } })
  })

  it('should request and show matching articles', async () => {
    const options = await renderOptions({ initialRoute: { name: 'search', query: { q: 'c++ & java' } } })
    const request = server.waitForRequest('GET', '/api/search*')
    const { container } = render(asyncWrapper(ArticlesList, { useSearchFeed: true }), options)

    const params = new URL((await request).url).searchParams
    expect(params.get('query')).toBe('c++ & java')
    expect(params.get('limit')).toBe('10')
    expect(container).toHaveTextContent('Search: c++ & java')
    expect(container).toHaveTextContent(fixtures.article.title)
  })

  it('should explain an empty result', async () => {
    server.use(['GET', '/api/search*', { articles: [], articlesCount: 0 }])
    const { findByText } = render(asyncWrapper(ArticlesList, { useSearchFeed: true }),
      await renderOptions({ initialRoute: { name: 'search', query: { q: 'nothing' } } }))
    expect(await findByText('No articles match your search.')).toBeVisible()
  })
})
