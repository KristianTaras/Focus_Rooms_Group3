import { afterEach, describe, expect, it, vi } from 'vitest'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { AuthContext } from '../../context/authContext'
import RoomScheduleForm from './RoomScheduleForm'

afterEach(() => {
  cleanup()
  vi.restoreAllMocks()
})

const friends = [{ userId: 8, username: 'kiki' }, { userId: 9, username: 'jan' }]

function json(data, status = 200) {
  return { ok: status < 400, status, json: () => Promise.resolve(data) }
}

// Prijatelji za odabir i odgovor na stvaranje sobe
function mockServer({ friendList = friends, createResponse } = {}) {
  globalThis.fetch = vi.fn((url, options = {}) => {
    if (url.endsWith('/friends')) return Promise.resolve(json(friendList))
    if (options.method === 'POST') return Promise.resolve(createResponse)
    return Promise.resolve(json([]))
  })
}

function createCall() {
  return globalThis.fetch.mock.calls.find(([, options]) => options?.method === 'POST')
}

function renderForm() {
  const user = { id: 7, username: 'emma_w', email: 'emma@example.com' }
  return render(
    <MemoryRouter>
      <AuthContext.Provider value={{ user, login: () => {}, logout: () => {} }}>
        <RoomScheduleForm />
      </AuthContext.Provider>
    </MemoryRouter>,
  )
}

// Odabire datum za par dana i 10:00, da termin sigurno nije u prošlosti
function fillTime() {
  const date = screen.getByLabelText('Datum')
  fireEvent.change(date, { target: { value: date.options[2].value } })
  fireEvent.change(screen.getByLabelText('Sat'), { target: { value: '10' } })
}

const room = { id: 12, startTime: '2026-12-20T09:00:00Z', durationMinutes: 60, hostId: 7, status: 'SCHEDULED' }

describe('RoomScheduleForm – pozivnice', () => {
  it('prikazuje prijatelje i šalje odabrane kao pozvane', async () => {
    mockServer({ createResponse: json(room, 201) })
    renderForm()

    fireEvent.click(await screen.findByLabelText('kiki'))
    fillTime()
    fireEvent.click(screen.getByText('Zakaži sobu'))

    await waitFor(() => expect(createCall()).toBeTruthy())
    expect(JSON.parse(createCall()[1].body)).toMatchObject({ hostId: 7, inviteeIds: [8] })
    expect(await screen.findByText(/poslano pozivnica: 1/)).toBeTruthy()
    expect(screen.getByRole('link', { name: /Otvori sobu #12/ }).getAttribute('href')).toBe('/sobe/12')
  })

  it('ponovni klik poništava odabir prijatelja', async () => {
    mockServer({ createResponse: json(room, 201) })
    renderForm()

    const kiki = await screen.findByLabelText('kiki')
    fireEvent.click(kiki)
    fireEvent.click(kiki)
    fillTime()
    fireEvent.click(screen.getByText('Zakaži sobu'))

    await waitFor(() => expect(createCall()).toBeTruthy())
    expect(JSON.parse(createCall()[1].body).inviteeIds).toEqual([])
    expect(await screen.findByText('Termin je zakazan')).toBeTruthy()
  })

  it('bez prijatelja prikazuje objašnjenje', async () => {
    mockServer({ friendList: [] })
    renderForm()

    expect(await screen.findByText('Još nemaš prijatelja koje možeš pozvati.')).toBeTruthy()
  })

  it('prevodi grešku kad pozvani nije prijatelj', async () => {
    mockServer({ createResponse: json({ error: 'You can only invite your friends' }, 400) })
    renderForm()

    fireEvent.click(await screen.findByLabelText('jan'))
    fillTime()
    fireEvent.click(screen.getByText('Zakaži sobu'))

    expect(await screen.findByText('Možeš pozvati samo prijatelje')).toBeTruthy()
  })
})
