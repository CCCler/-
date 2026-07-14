import { mount } from '@vue/test-utils'
import { beforeEach,describe,expect,it,vi } from 'vitest'
import FaceCamera from './FaceCamera.vue'

describe('FaceCamera',()=>{
  const stop=vi.fn()
  beforeEach(()=>{
    stop.mockClear()
    Object.defineProperty(window,'isSecureContext',{value:true,configurable:true})
    Object.defineProperty(navigator,'mediaDevices',{value:{getUserMedia:vi.fn().mockResolvedValue({getTracks:()=>[{stop}]})},configurable:true})
    HTMLMediaElement.prototype.play=vi.fn().mockResolvedValue(undefined)
  })
  it('opens the front camera and stops every track on leave',async()=>{
    const wrapper=mount(FaceCamera,{props:{action:'BLINK'},global:{stubs:{ElButton:true}}})
    await vi.waitFor(()=>expect(navigator.mediaDevices.getUserMedia).toHaveBeenCalledWith({video:{facingMode:'user'},audio:false}))
    wrapper.unmount()
    expect(stop).toHaveBeenCalledOnce()
  })
  it('captures a neutral baseline before guiding the action',async()=>{
    vi.useFakeTimers()
    const blob=new Blob(['jpeg'],{type:'image/jpeg'})
    vi.spyOn(HTMLCanvasElement.prototype,'getContext').mockReturnValue({drawImage:vi.fn()} as unknown as CanvasRenderingContext2D)
    vi.spyOn(HTMLCanvasElement.prototype,'toBlob').mockImplementation(callback=>callback(blob))
    const wrapper=mount(FaceCamera,{props:{action:'OPEN_MOUTH'},global:{stubs:{ElButton:true}}})
    await Promise.resolve();await Promise.resolve()
    expect(wrapper.text()).toContain('点击开始后先保持正脸')

    const capture=wrapper.vm.capture()
    await vi.advanceTimersByTimeAsync(1000)
    expect(wrapper.text()).toContain('请张开嘴巴')
    await vi.advanceTimersByTimeAsync(2500);await capture

    expect(wrapper.emitted('captured')?.[0]?.[0]).toHaveLength(10)
    wrapper.unmount();vi.useRealTimers();vi.restoreAllMocks()
  })
})
