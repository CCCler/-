import { describe, expect, it } from 'vitest'
import submissionViewSource from './TeachingSubmissionManagementView.vue?raw'

describe('TeachingSubmissionManagementView action layout', () => {
  it('keeps detail, review and return actions on one row', () => {
    expect(submissionViewSource).toContain('data-test="submission-row-actions"')
    expect(submissionViewSource).toMatch(/\.submission-actions\{[^}]*display:flex[^}]*flex-wrap:nowrap[^}]*white-space:nowrap[^}]*\}/)
  })
})
