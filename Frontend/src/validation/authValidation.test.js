import { describe, expect, it } from 'vitest'
import { validateLogin, validateRegister } from './authValidation'

describe('validateLogin', () => {
  it('ispravan unos nema grešaka', () => {
    expect(validateLogin({ email: 'ana@algebra.hr', password: 'Sunflower#482' })).toEqual({})
  })

  it('traži email', () => {
    expect(validateLogin({ email: '   ', password: 'Sunflower#482' }).email).toBe('Email je obavezan')
  })

  it('odbija neispravan email', () => {
    expect(validateLogin({ email: 'ana(at)algebra', password: 'Sunflower#482' }).email).toBe('Email nije ispravan')
  })

  it('traži lozinku', () => {
    expect(validateLogin({ email: 'ana@algebra.hr', password: '' }).password).toBe('Lozinka je obavezna')
  })
})

const validRegister = {
  username: 'ana_k',
  email: 'ana@algebra.hr',
  password: 'Sunflower#482',
  confirmPassword: 'Sunflower#482',
}

describe('validateRegister', () => {
  it('ispravan unos nema grešaka', () => {
    expect(validateRegister(validRegister)).toEqual({})
  })

  it('korisničko ime mora imati 3 do 20 znakova', () => {
    expect(validateRegister({ ...validRegister, username: 'ab' }).username)
      .toBe('Korisničko ime mora imati 3 do 20 znakova')
    expect(validateRegister({ ...validRegister, username: 'a'.repeat(21) }).username).toBeTruthy()
  })

  it('provjerava email', () => {
    expect(validateRegister({ ...validRegister, email: '' }).email).toBe('Email je obavezan')
    expect(validateRegister({ ...validRegister, email: 'ana@algebra' }).email).toBe('Email nije ispravan')
  })

  it('lozinka mora imati 8 do 20 znakova', () => {
    const short = { ...validRegister, password: 'kratka', confirmPassword: 'kratka' }
    expect(validateRegister(short).password).toBe('Lozinka mora imati 8 do 20 znakova')
    const long = 'a'.repeat(21)
    expect(validateRegister({ ...validRegister, password: long, confirmPassword: long }).password).toBeTruthy()
  })

  it('lozinke se moraju podudarati', () => {
    expect(validateRegister({ ...validRegister, confirmPassword: 'Maple!Leaf93' }).confirmPassword)
      .toBe('Lozinke se ne podudaraju')
  })
})
