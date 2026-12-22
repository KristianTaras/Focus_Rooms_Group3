import { afterEach, describe, expect, it, vi } from 'vitest'
import { cleanup, render, screen } from '@testing-library/react'
import App from './App'

vi.mock('./pages/LoginPage', () => ({ default: () => <p>Stranica prijave</p> }))
vi.mock('./pages/HomePage', () => ({ default: () => <p>Početna stranica</p> }))
vi.mock('./pages/NewRoomPage', () => ({ default: () => <p>Nova soba</p> }))
vi.mock('./pages/ProfilePage', () => ({ default: () => <p>Profil</p> }))
vi.mock('./pages/OnboardingPage', () => ({ default: () => <p>Dovrši profil</p> }))
vi.mock('./pages/RoomPage', () => ({ default: () => <p>Soba</p> }))
vi.mock('./pages/SettingsPage', () => ({ default: () => <p>Postavke</p> }))
vi.mock('./pages/FindPeoplePage', () => ({ default: () => <p>Pronađi ljude</p> }))
vi.mock('./pages/HistoryPage', () => ({ default: () => <p>Povijest</p> }))
vi.mock('./pages/RoomRecordPage', () => ({ default: () => <p>Zapis sobe</p> }))
vi.mock('./pages/AdminRoomsPage', () => ({ default: () => <p>Sve sobe</p> }))
vi.mock('./components/layout/AppLayout', async () => {
  const { Outlet } = await import('react-router-dom')
  return { default: () => <Outlet /> }
})

afterEach(() => {
  cleanup()
  localStorage.clear()
  window.history.pushState({}, '', '/')
})

describe('App', () => {
  it('neprijavljenog korisnika vodi na prijavu', () => {
    render(<App />)
    expect(screen.getByText('Stranica prijave')).toBeTruthy()
  })

  it('prijavljenom korisniku prikazuje početnu stranicu', () => {
    localStorage.setItem('focusrooms.user', JSON.stringify({ id: 7, username: 'ana_k' }))
    render(<App />)
    expect(screen.getByText('Početna stranica')).toBeTruthy()
  })

  it('otvara stranicu prema adresi', () => {
    localStorage.setItem('focusrooms.user', JSON.stringify({ id: 7, username: 'ana_k' }))
    window.history.pushState({}, '', '/povijest')

    render(<App />)
    expect(screen.getByText('Povijest')).toBeTruthy()
  })

  it('nepoznatu adresu vraća na početnu', () => {
    localStorage.setItem('focusrooms.user', JSON.stringify({ id: 7, username: 'ana_k' }))
    window.history.pushState({}, '', '/ne-postoji')

    render(<App />)
    expect(screen.getByText('Početna stranica')).toBeTruthy()
  })
})
