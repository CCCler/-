import { describe, expect, it } from 'vitest'
import submissionViewSource from './TeachingSubmissionManagementView.vue?raw'
import reviewViewSource from './TeachingReviewView.vue?raw'

describe('TeachingSubmissionManagementView action layout', () => {
  it('keeps detail, review and return actions on one row', () => {
    expect(submissionViewSource).toContain('data-test="submission-row-actions"')
    expect(submissionViewSource).toMatch(/\.submission-actions\s*\{[^}]*display:\s*flex[^}]*flex-wrap:\s*nowrap[^}]*white-space:\s*nowrap[^}]*\}/)
  })

  it('offers attachment downloads in both detail and review views', () => {
    expect(submissionViewSource).toContain('data-test="download-submission-file"')
    expect(reviewViewSource).toContain('data-test="download-submission-file"')
  })
})
