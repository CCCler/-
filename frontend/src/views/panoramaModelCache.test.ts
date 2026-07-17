import { beforeEach, describe, expect, it, vi } from 'vitest'
import {
  clearPanoramaModelCache,
  loadCachedPanoramaModel,
} from './panoramaModelCache'

const loaderMocks = vi.hoisted(() => ({
  loadAsync: vi.fn(),
}))

vi.mock('three/examples/jsm/loaders/GLTFLoader.js', () => ({
  GLTFLoader: class {
    loadAsync = loaderMocks.loadAsync
  },
}))

describe('panoramaModelCache', () => {
  beforeEach(() => {
    clearPanoramaModelCache()
    loaderMocks.loadAsync.mockReset()
  })

  it('reuses a parsed GLB model for repeated visits in the same browser session', async () => {
    const model = { name: 'laboratory' }
    loaderMocks.loadAsync.mockResolvedValue({ scene: model })

    const firstVisit = loadCachedPanoramaModel('/models/lab.glb')
    const secondVisit = loadCachedPanoramaModel('/models/lab.glb')

    await expect(firstVisit).resolves.toBe(model)
    await expect(secondVisit).resolves.toBe(model)
    expect(loaderMocks.loadAsync).toHaveBeenCalledTimes(1)
  })

  it('removes a rejected load so a later visit can retry', async () => {
    const model = { name: 'laboratory' }
    loaderMocks.loadAsync
      .mockRejectedValueOnce(new Error('temporary network failure'))
      .mockResolvedValueOnce({ scene: model })

    await expect(loadCachedPanoramaModel('/models/lab.glb')).rejects.toThrow('temporary network failure')
    await expect(loadCachedPanoramaModel('/models/lab.glb')).resolves.toBe(model)
    expect(loaderMocks.loadAsync).toHaveBeenCalledTimes(2)
  })
})
