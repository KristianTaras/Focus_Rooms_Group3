import { afterEach, describe, expect, it, vi } from 'vitest'
import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import RatingModal from './RatingModal'

afterEach(cleanup)

describe('RatingModal', () => {
  it('se ne prikazuje dok soba nije zatvorena', () => {
    render(<RatingModal open={false} onSkip={() => {}} />)

    expect(screen.queryByRole('dialog')).toBeNull()
  })

  it('prikazuje se kad se soba zatvori', () => {
    render(<RatingModal open onSkip={() => {}} />)

    expect(screen.getByRole('dialog')).toBeTruthy()
    expect(screen.getByText('Soba je završila')).toBeTruthy()
    expect(screen.getByRole('button', { name: 'Preskoči' })).toBeTruthy()
  })

  it('gumb Preskoči zatvara prozor', () => {
    const onSkip = vi.fn()
    render(<RatingModal open onSkip={onSkip} />)

    fireEvent.click(screen.getByRole('button', { name: 'Preskoči' }))

    expect(onSkip).toHaveBeenCalledOnce()
  })

  it('tipka Escape isto preskače', () => {
    const onSkip = vi.fn()
    render(<RatingModal open onSkip={onSkip} />)

    fireEvent.keyDown(window, { key: 'Escape' })

    expect(onSkip).toHaveBeenCalledOnce()
  })

  it('prikazuje sadržaj koji dobije, npr. formu za ocjenu', () => {
    render(
      <RatingModal open onSkip={() => {}}>
        <p>Forma za ocjenu</p>
      </RatingModal>,
    )

    expect(screen.getByText('Forma za ocjenu')).toBeTruthy()
  })
})
