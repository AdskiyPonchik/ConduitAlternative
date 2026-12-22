import { describe, expect, it } from 'vitest'
import { fireEvent, render } from '@testing-library/vue'
import defaultAvatar from 'src/assets/default-avatar.svg'
import UserAvatar from './UserAvatar.vue'

describe('# UserAvatar', () => {
  it('should show the default avatar when the user has no image', () => {
    const { getByAltText } = render(UserAvatar, { props: { username: 'foo', image: '' } })
    expect(getByAltText('foo')).toHaveAttribute('src', defaultAvatar)
  })

  it('should replace an image that fails to load and try the next one', async () => {
    const { getByAltText, rerender } = render(UserAvatar, { props: { username: 'foo', image: 'https://example.test/a.png' } })
    expect(getByAltText('foo')).toHaveAttribute('src', 'https://example.test/a.png')

    await fireEvent.error(getByAltText('foo'))
    expect(getByAltText('foo')).toHaveAttribute('src', defaultAvatar)

    await rerender({ username: 'foo', image: 'https://example.test/b.png' })
    expect(getByAltText('foo')).toHaveAttribute('src', 'https://example.test/b.png')
  })
})
