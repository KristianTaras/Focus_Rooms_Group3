import { describe, expect, it } from 'vitest'
import { validatePasswordChange } from './passwordValidation'

const valid = { currentPassword: 'Sunflower#482', newPassword: 'Maple!Leaf93', confirmPassword: 'Maple!Leaf93' }

describe('validatePasswordChange', () => {
  it('ispravan unos nema grešaka', () => {
    expect(validatePasswordChange(valid)).toEqual({})
  })

  it('traži trenutnu lozinku', () => {
    expect(validatePasswordChange({ ...valid, currentPassword: '' }).currentPassword).toBeTruthy()
  })

  it('nova lozinka mora imati 8 do 20 znakova', () => {
    expect(validatePasswordChange({ ...valid, newPassword: 'short', confirmPassword: 'short' }).newPassword)
      .toBe('Lozinka mora imati od 8 do 20 znakova')
    const long = 'a'.repeat(21)
    expect(validatePasswordChange({ ...valid, newPassword: long, confirmPassword: long }).newPassword).toBeTruthy()
  })

  it('nova lozinka mora biti drugačija od trenutne', () => {
    const same = { currentPassword: 'Sunflower#482', newPassword: 'Sunflower#482', confirmPassword: 'Sunflower#482' }
    expect(validatePasswordChange(same).newPassword).toBe('Nova lozinka mora biti drugačija od trenutne')
  })

  it('ponovljena lozinka mora biti ista', () => {
    expect(validatePasswordChange({ ...valid, confirmPassword: 'Other!Pass1' }).confirmPassword)
      .toBe('Lozinke se ne podudaraju')
  })
})
