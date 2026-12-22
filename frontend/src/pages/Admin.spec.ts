import { describe, expect, it } from 'vitest'
import { fireEvent, render, waitFor } from '@testing-library/vue'
import fixtures from 'src/utils/test/fixtures'
import { renderOptions, setupMockServer } from 'src/utils/test/test.utils'
import AppNavigation from 'src/components/AppNavigation.vue'
import Admin from './Admin.vue'

const withRole = (role: string) => ({ initialState: { user: { user: { ...fixtures.user, role } } } })

describe('# Admin page', () => {
  const server = setupMockServer()

  it.each([['User', false], ['Moderator', false], ['Admin', true]])('is available to %s: %s', (role, available) => {
    const page = render(Admin, renderOptions(withRole(role)))
    expect(!!page.queryByRole('button', { name: 'Change role' })).toBe(available)
    const navigation = render(AppNavigation, renderOptions(withRole(role)))
    expect(!!navigation.queryByRole('link', { name: 'Admin' })).toBe(available)
  })

  it('changes a role and shows the result', async () => {
    server.use(['PUT', '/api/user/*/role', { user: { username: 'a b', role: 'Moderator' } }])
    const { getByLabelText, getByRole } = render(Admin, renderOptions(withRole('Admin')))
    await fireEvent.update(getByLabelText('Username'), ' a b ')
    await fireEvent.update(getByLabelText('New role'), 'Moderator')
    const pending = server.waitForRequest('PUT', '/api/user/*/role')
    await fireEvent.click(getByRole('button', { name: 'Change role' }))

    const request = await pending
    expect(new URL(request.url).pathname).toBe('/api/user/a%20b/role')
    expect(await request.json()).toEqual({ user: { role: 'Moderator' } })
    await waitFor(() => expect(getByRole('status')).toHaveTextContent('a b now has the role Moderator.'))
  })

  it('shows a server error', async () => {
    server.use(['PUT', '/api/user/*/role', 400, { errors: { body: ['You cannot change your own role'] } }])
    const { getByLabelText, getByRole } = render(Admin, renderOptions(withRole('Admin')))
    await fireEvent.update(getByLabelText('Username'), 'mutoe')
    await fireEvent.click(getByRole('button', { name: 'Change role' }))
    await waitFor(() => expect(getByRole('alert')).toHaveTextContent('You cannot change your own role'))
  })
})
