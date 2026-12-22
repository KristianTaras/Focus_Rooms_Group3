import { afterEach, describe, expect, it, vi } from 'vitest'
import { cleanup, render, screen } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { AuthContext } from '../../context/authContext'
import AppLayout from './AppLayout'

vi.mock('./Sidebar', () => ({ default: () => <aside>Bočna traka</aside> }))

afterEach(cleanup)

function renderLayout(user, path = '/') {
  render(
    <AuthContext.Provider value={{ user, login: vi.fn(), logout: vi.fn() }}>
      <MemoryRouter initialEntries={[path]}>
        <Routes>
          <Route element={<AppLayout />}>
            <Route index element={<p>Početna stranica</p>} />
            <Route path="povijest" element={<p>Povijest soba</p>} />
          </Route>
        </Routes>
      </MemoryRouter>
    </AuthContext.Provider>,
  )
}

const obicanKorisnik = { id: 7, username: 'ana_k', role: 'USER' }

describe('AppLayout', () => {
  it('prikazuje naziv aplikacije, izbornik i sadržaj stranice', () => {
    renderLayout(obicanKorisnik)

    expect(screen.getByText('Focus Rooms')).toBeTruthy()
    expect(screen.getByText('Početna stranica')).toBeTruthy()
    expect(screen.getByText('Bočna traka')).toBeTruthy()

    for (const label of ['Početna', 'Nova soba', 'Pronađi ljude', 'Povijest', 'Moj profil', 'Postavke']) {
      expect(screen.getByRole('link', { name: label })).toBeTruthy()
    }
  })

  it('običnom korisniku ne nudi administratorski popis', () => {
    renderLayout(obicanKorisnik)
    expect(screen.queryByRole('link', { name: 'Sve sobe' })).toBeNull()
  })

  it('administratoru dodaje "Sve sobe"', () => {
    renderLayout({ ...obicanKorisnik, role: 'ADMIN' })
    expect(screen.getByRole('link', { name: 'Sve sobe' })).toBeTruthy()
  })

  it('radi i kad korisnik nema podatke o ulozi', () => {
    renderLayout({ id: 7, username: 'ana_k' })
    expect(screen.queryByRole('link', { name: 'Sve sobe' })).toBeNull()
  })

  it('označava aktivnu stavku izbornika', () => {
    renderLayout(obicanKorisnik, '/povijest')

    expect(screen.getByRole('link', { name: 'Povijest' }).className).toContain('is-active')
    expect(screen.getByRole('link', { name: 'Početna' }).className).not.toContain('is-active')
  })
})
