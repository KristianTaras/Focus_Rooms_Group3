import { afterEach, describe, expect, it, vi } from 'vitest'
import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import Pagination from './Pagination'

afterEach(cleanup)

describe('Pagination', () => {
  it('se ne prikazuje kad postoji samo jedna stranica', () => {
    const { container } = render(<Pagination page={0} totalPages={1} onPageChange={() => {}} />)
    expect(container.innerHTML).toBe('')
  })

  it('prikazuje stranice od 1 i onemogućuje "Prethodna" na prvoj', () => {
    render(<Pagination page={0} totalPages={3} onPageChange={() => {}} />)

    expect(screen.getByText('Stranica 1 od 3')).toBeTruthy()
    expect(screen.getByText('← Prethodna').disabled).toBe(true)
    expect(screen.getByText('Sljedeća →').disabled).toBe(false)
  })

  it('javlja sljedeću i prethodnu stranicu', () => {
    const onPageChange = vi.fn()
    render(<Pagination page={1} totalPages={3} onPageChange={onPageChange} />)

    fireEvent.click(screen.getByText('Sljedeća →'))
    fireEvent.click(screen.getByText('← Prethodna'))

    expect(onPageChange).toHaveBeenNthCalledWith(1, 2)
    expect(onPageChange).toHaveBeenNthCalledWith(2, 0)
  })

  it('onemogućuje "Sljedeća" na zadnjoj stranici', () => {
    render(<Pagination page={2} totalPages={3} onPageChange={() => {}} />)
    expect(screen.getByText('Sljedeća →').disabled).toBe(true)
  })
})
