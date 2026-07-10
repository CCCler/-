import { describe, expect, it } from 'vitest'
import { labModelUrl } from './panoramaModels'

describe('panorama model registry', () => {
  it('uses the complete laboratory GLB as the only scene asset', () => {
    expect(labModelUrl).toBe('/models/lab.glb')
  })
})
