// @vitest-environment happy-dom
import { beforeEach, describe, expect, it } from 'vitest'
import { offerIncludedPlan, readIncludedPlan } from './included-plan.ts'

const answer = (body, ok = true) => async () => ({ ok, text: async () => body })
const plan = '{"opengym_plan":1,"routines":[]}'

describe('the plan built into the app', () => {
  beforeEach(() => localStorage.clear())
  it('is read on the phone only', async () => {
    expect(await readIncludedPlan(true, answer(plan))).toBe(plan)
    expect(await readIncludedPlan(false, answer(plan))).toBeNull()
  })
  it('is nothing when the app has none: a 404, the page itself, other JSON, no answer', async () => {
    expect(await readIncludedPlan(true, answer('', false))).toBeNull()
    expect(await readIncludedPlan(true, answer('<!doctype html>'))).toBeNull()
    expect(await readIncludedPlan(true, answer('{"a":1}'))).toBeNull()
    expect(await readIncludedPlan(true, async () => { throw new Error('x') })).toBeNull()
  })
  it('is offered once, and again when it changed', () => {
    expect(offerIncludedPlan(plan)).toBe(true)
    expect(offerIncludedPlan(plan)).toBe(false)
    expect(offerIncludedPlan(plan + ' ')).toBe(true)
  })
})
