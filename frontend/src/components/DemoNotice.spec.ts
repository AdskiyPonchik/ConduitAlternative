import { describe, expect, it } from 'vitest'
import { render } from '@testing-library/vue'
import fixtures from 'src/utils/test/fixtures'
import { renderOptions, setupMockServer } from 'src/utils/test/test.utils'
import DemoNotice from './DemoNotice.vue'

describe('# DemoNotice', () => {
  setupMockServer(['GET', '/api/demo', { enabled: true, message: 'Demo message' }])

  it('should invite visitors to create an account', async () => {
    const { findByText, getByRole } = render(DemoNotice, renderOptions())
    await findByText(/Demo message/)
    expect(getByRole('link')).toHaveTextContent('Create an account')
  })

  it('should not invite a signed-in user to create an account', async () => {
    const { findByText, queryByRole } = render(DemoNotice, renderOptions({ initialState: { user: { user: fixtures.user } } }))
    await findByText(/Demo message/)
    expect(queryByRole('link')).toBeNull()
  })
})
