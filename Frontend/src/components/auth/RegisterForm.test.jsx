import { afterEach, describe, expect, it, vi } from 'vitest'
import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import RegisterForm from './RegisterForm'
import { registerAndLogin } from '../../api/authApi'

vi.mock('../../api/authApi', () => ({ registerAndLogin: vi.fn() }))

afterEach(() => {
  cleanup()
  vi.resetAllMocks()
})

function fillForm({ username = 'ana_k', email = 'ana@algebra.hr', password = 'Sunflower#482', confirm = 'Sunflower#482' } = {}) {
  fireEvent.change(screen.getByLabelText('Korisničko ime'), { target: { value: username } })
  fireEvent.change(screen.getByLabelText('Email'), { target: { value: email } })
  fireEvent.change(screen.getByLabelText('Lozinka'), { target: { value: password } })
  fireEvent.change(screen.getByLabelText('Ponovi lozinku'), { target: { value: confirm } })
}

describe('RegisterForm', () => {
  it('prikazuje sva polja', () => {
    render(<RegisterForm onSuccess={vi.fn()} />)

    expect(screen.getByLabelText('Korisničko ime')).toBeTruthy()
    expect(screen.getByLabelText('Email')).toBeTruthy()
    expect(screen.getByLabelText('Lozinka')).toBeTruthy()
    expect(screen.getByLabelText('Ponovi lozinku')).toBeTruthy()
  })

  it('ispravan unos šalje registraciju i javlja uspjeh', async () => {
    registerAndLogin.mockResolvedValue({ id: 7, username: 'ana_k' })
    const onSuccess = vi.fn()
    render(<RegisterForm onSuccess={onSuccess} />)

    fillForm()
    fireEvent.click(screen.getByRole('button', { name: 'Dalje →' }))

    await vi.waitFor(() => expect(onSuccess).toHaveBeenCalledWith({ id: 7, username: 'ana_k' }))
    expect(registerAndLogin).toHaveBeenCalledWith({
      username: 'ana_k',
      email: 'ana@algebra.hr',
      password: 'Sunflower#482',
      confirmPassword: 'Sunflower#482',
    })
  })

  it('neispravan unos ne šalje ništa nego prikazuje greške', () => {
    render(<RegisterForm onSuccess={vi.fn()} />)

    fillForm({ username: 'ab', email: 'nije-email', password: 'kratka', confirm: 'druga' })
    fireEvent.click(screen.getByRole('button', { name: 'Dalje →' }))

    expect(registerAndLogin).not.toHaveBeenCalled()
    expect(screen.getByText('Korisničko ime mora imati 3 do 20 znakova')).toBeTruthy()
    expect(screen.getByText('Email nije ispravan')).toBeTruthy()
    expect(screen.getByText('Lozinka mora imati 8 do 20 znakova')).toBeTruthy()
    expect(screen.getByText('Lozinke se ne podudaraju')).toBeTruthy()
  })

  it('prikazuje poruku servera kad registracija ne uspije', async () => {
    registerAndLogin.mockRejectedValue(new Error('Taj email je već registriran'))
    render(<RegisterForm onSuccess={vi.fn()} />)

    fillForm()
    fireEvent.click(screen.getByRole('button', { name: 'Dalje →' }))

    expect(await screen.findByText('Taj email je već registriran')).toBeTruthy()
  })
})
