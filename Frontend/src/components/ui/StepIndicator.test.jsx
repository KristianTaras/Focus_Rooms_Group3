import { afterEach, describe, expect, it } from 'vitest'
import { cleanup, render, screen } from '@testing-library/react'
import StepIndicator from './StepIndicator'

afterEach(cleanup)

describe('StepIndicator', () => {
  it('prikazuje tekst koraka', () => {
    render(<StepIndicator step={1} total={2} label="Korisnički račun" />)
    expect(screen.getByText('Korak 1 od 2 – Korisnički račun')).toBeTruthy()
  })

  it('traka se puni prema broju koraka', () => {
    const { container } = render(<StepIndicator step={1} total={2} label="Prvi" />)
    expect(container.querySelector('.step-indicator__fill').style.width).toBe('50%')

    cleanup()
    const zadnji = render(<StepIndicator step={2} total={2} label="Drugi" />)
    expect(zadnji.container.querySelector('.step-indicator__fill').style.width).toBe('100%')
  })
})
