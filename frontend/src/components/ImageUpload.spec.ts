import { describe, expect, it, vi } from 'vitest'
import userEvent from '@testing-library/user-event'
import { render, waitFor } from '@testing-library/vue'
import { api } from 'src/services'
import { renderOptions, setupMockServer } from 'src/utils/test/test.utils'
import ImageUpload from './ImageUpload.vue'

const file = (size = 4) => new File([new Uint8Array(size)], 'picture.png', { type: 'image/png' })

describe('# ImageUpload', () => {
  const server = setupMockServer()

  it('uploads the chosen file and accepts it again', async () => {
    const upload = vi.fn().mockResolvedValue(undefined)
    const { getByLabelText } = render(ImageUpload, renderOptions({ props: { label: 'Picture', upload } }))
    await userEvent.upload(getByLabelText('Picture'), file())
    await waitFor(() => expect(getByLabelText('Picture')).toBeEnabled())
    await userEvent.upload(getByLabelText('Picture'), file())
    expect(upload).toHaveBeenCalledTimes(2)
  })

  it('rejects a large file without a request', async () => {
    const upload = vi.fn()
    const { getByLabelText, getByRole } = render(ImageUpload, renderOptions({ props: { label: 'Picture', upload } }))
    await userEvent.upload(getByLabelText('Picture'), file(2 * 1024 * 1024 + 1))
    expect(upload).not.toHaveBeenCalled()
    expect(getByRole('alert')).toHaveTextContent('2 MB')
  })

  it('sends a form instead of the default JSON type', async () => {
    server.use(['POST', '/api/images', 201, { image: '/api/images/1' }])
    const pending = server.waitForRequest('POST', '/api/images')
    await api.images.uploadProfileImage({ file: file() })
    expect((await pending).headers.get('content-type')).toMatch(/^multipart\/form-data; ?boundary=/)
  })
})
