import { mount } from '@vue/test-utils'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { nextTick } from 'vue'
import LoginCharacterStage from './LoginCharacterStage.vue'

describe('LoginCharacterStage', () => {
  afterEach(() => {
    vi.useRealTimers()
    vi.restoreAllMocks()
  })

  it('moves character gaze and bodies with window pointer events and resets on blur', async () => {
    const wrapper = mount(LoginCharacterStage)
    const stage = wrapper.get('[data-test="login-character-stage"]')
    const element = stage.element as HTMLElement

    window.dispatchEvent(
      new MouseEvent('pointermove', {
        clientX: window.innerWidth,
        clientY: window.innerHeight,
      }),
    )

    expect(element.style.getPropertyValue('--eye-x')).toBe('8px')
    expect(element.style.getPropertyValue('--eye-y')).toBe('6px')
    expect(element.style.getPropertyValue('--pupil-x')).toBe('3.5px')
    expect(element.style.getPropertyValue('--pupil-y')).toBe('3px')
    expect(element.style.getPropertyValue('--dot-look-x')).toBe('5px')
    expect(element.style.getPropertyValue('--dot-look-y')).toBe('4px')
    expect(element.style.getPropertyValue('--body-x')).toBe('18px')
    expect(element.style.getPropertyValue('--body-y')).toBe('14px')
    expect(element.style.getPropertyValue('--purple-x')).toBe('18px')
    expect(element.style.getPropertyValue('--black-x')).toBe('13px')
    expect(element.style.getPropertyValue('--orange-x')).toBe('6.5px')
    expect(element.style.getPropertyValue('--yellow-x')).toBe('11px')

    window.dispatchEvent(new Event('blur'))

    expect(element.style.getPropertyValue('--eye-x')).toBe('0px')
    expect(element.style.getPropertyValue('--eye-y')).toBe('0px')
    expect(element.style.getPropertyValue('--pupil-x')).toBe('0px')
    expect(element.style.getPropertyValue('--pupil-y')).toBe('0px')
    expect(element.style.getPropertyValue('--dot-look-x')).toBe('0px')
    expect(element.style.getPropertyValue('--dot-look-y')).toBe('0px')
    expect(element.style.getPropertyValue('--body-x')).toBe('0px')
    expect(element.style.getPropertyValue('--body-y')).toBe('0px')
    expect(element.style.getPropertyValue('--purple-x')).toBe('0px')
    expect(element.style.getPropertyValue('--black-x')).toBe('0px')
    expect(element.style.getPropertyValue('--orange-x')).toBe('0px')
    expect(element.style.getPropertyValue('--yellow-x')).toBe('0px')

    wrapper.unmount()
  })

  it('blinks each white-eyed character independently while keeping both eyes in one character synced', async () => {
    vi.useFakeTimers()
    vi.spyOn(Math, 'random').mockReturnValue(0)

    const wrapper = mount(LoginCharacterStage)
    const purple = wrapper.get('.login-character--purple')
    const black = wrapper.get('.login-character--black')

    expect(purple.classes()).not.toContain('is-blinking')
    expect(black.classes()).not.toContain('is-blinking')
    expect(purple.findAll('.login-character__eye')).toHaveLength(2)
    expect(black.findAll('.login-character__eye')).toHaveLength(2)

    vi.advanceTimersByTime(2400)
    await nextTick()

    expect(purple.classes()).toContain('is-blinking')
    expect(black.classes()).not.toContain('is-blinking')

    vi.advanceTimersByTime(80)
    await nextTick()

    expect(purple.classes()).not.toContain('is-blinking')

    vi.advanceTimersByTime(270)
    await nextTick()

    expect(black.classes()).toContain('is-blinking')

    vi.advanceTimersByTime(80)
    await nextTick()

    expect(black.classes()).not.toContain('is-blinking')

    wrapper.unmount()
    expect(vi.getTimerCount()).toBe(0)
  })

  it('marks curious and password-focus states from props', async () => {
    const wrapper = mount(LoginCharacterStage, {
      props: {
        focusTarget: 'username',
      },
    })
    const stage = wrapper.get('[data-test="login-character-stage"]')

    expect(stage.classes()).toContain('is-username-focus')
    expect(stage.classes()).not.toContain('is-password-focus')

    await wrapper.setProps({ focusTarget: 'password' })

    expect(stage.classes()).toContain('is-password-focus')
    expect(stage.classes()).not.toContain('is-username-focus')

    await wrapper.setProps({ focusTarget: null })

    expect(stage.classes()).not.toContain('is-password-focus')

    wrapper.unmount()
  })

  it('peeks with orange while the other characters shield their eyes', () => {
    const wrapper = mount(LoginCharacterStage, {
      props: {
        isPeekingPassword: true,
      },
    })

    expect(wrapper.get('[data-test="login-character-stage"]').classes()).toContain('is-peeking-password')
    expect(wrapper.get('.login-character--orange').classes()).toContain('is-peeking')
    expect(wrapper.get('.login-character--purple').classes()).toContain('is-shielding')
    expect(wrapper.get('.login-character--black').classes()).toContain('is-shielding')
    expect(wrapper.get('.login-character--yellow').classes()).toContain('is-shielding')

    wrapper.unmount()
  })

  it('shows success and error moods', async () => {
    const wrapper = mount(LoginCharacterStage, {
      props: {
        loginMood: 'success',
      },
    })
    const stage = wrapper.get('[data-test="login-character-stage"]')

    expect(stage.classes()).toContain('is-login-success')
    expect(wrapper.get('.login-character--purple').classes()).toContain('is-celebrating')

    await wrapper.setProps({ loginMood: 'error' })

    expect(stage.classes()).toContain('is-login-error')
    expect(wrapper.get('.login-character--purple').classes()).toContain('is-worried')

    wrapper.unmount()
  })
})
