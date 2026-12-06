import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import AvatarUpload from './AvatarUpload'

beforeEach(() => {
  // Korisnik još nema sliku
  globalThis.fetch = vi.fn().mockResolvedValue({ ok: false, status: 404 })
  globalThis.URL.createObjectURL = vi.fn(() => 'blob:preview')
  globalThis.URL.revokeObjectURL = vi.fn()
})

afterEach(() => {
  cleanup()
  vi.restoreAllMocks()
})

function selectFile(file) {
  fireEvent.change(screen.getByTestId('avatar-input'), { target: { files: [file] } })
}

describe('AvatarUpload', () => {
  it('bez slike prikazuje inicijale', async () => {
    render(<AvatarUpload userId={7} username="emma_w" />)

    expect(await screen.findByText('EM')).toBeTruthy()
  })

  it('neispravna datoteka prikazuje grešku i ne nudi spremanje', () => {
    render(<AvatarUpload userId={7} username="emma_w" />)

    selectFile(new File(['tekst'], 'notes.txt', { type: 'text/plain' }))

    expect(screen.getByRole('alert').textContent).toBe('Dopuštene su samo PNG, JPG, GIF i WEBP slike')
    expect(screen.queryByRole('button', { name: 'Spremi sliku' })).toBeNull()
  })

  it('ispravna slika prikazuje pregled prije spremanja', () => {
    render(<AvatarUpload userId={7} username="emma_w" />)

    selectFile(new File(['png'], 'me.png', { type: 'image/png' }))

    expect(screen.getByAltText('Pregled nove slike').getAttribute('src')).toBe('blob:preview')
    expect(screen.getByRole('button', { name: 'Spremi sliku' })).toBeTruthy()
  })

  it('spremanje šalje sliku na server', async () => {
    render(<AvatarUpload userId={7} username="emma_w" />)
    selectFile(new File(['png'], 'me.png', { type: 'image/png' }))
    globalThis.fetch.mockResolvedValueOnce({
      ok: true, status: 200, json: () => Promise.resolve({ url: '/api/users/7/avatar?v=1' }),
    })

    fireEvent.click(screen.getByRole('button', { name: 'Spremi sliku' }))

    await waitFor(() => expect(screen.getByText('Slika spremljena')).toBeTruthy())
    const [url, options] = globalThis.fetch.mock.calls.at(-1)
    expect(url).toBe('/api/users/7/avatar')
    expect(options.method).toBe('PUT')
    expect(options.body.get('file').name).toBe('me.png')
  })
})
