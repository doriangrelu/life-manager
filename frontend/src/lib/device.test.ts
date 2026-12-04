import { afterEach, describe, expect, it, vi } from 'vitest'
import { isTouchScreen } from './device'

describe('écran tactile', () => {
  afterEach(() => vi.unstubAllGlobals())

  const withPointer = (coarse: boolean) =>
    vi.stubGlobal('window', {
      matchMedia: (query: string) => ({ matches: coarse && query === '(pointer: coarse)' }),
    })

  it('vrai pour un pointeur grossier (doigt)', () => {
    withPointer(true)
    expect(isTouchScreen()).toBe(true)
  })

  it('faux pour une souris', () => {
    withPointer(false)
    expect(isTouchScreen()).toBe(false)
  })
})
