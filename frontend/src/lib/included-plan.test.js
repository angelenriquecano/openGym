// @vitest-environment happy-dom
import { beforeEach, describe, expect, it } from 'vitest'
import { offerIncludedPlan, readIncludedPlans } from './included-plan.ts'

const answer = (body, ok = true) => async () => ({ ok, text: async () => body })
const plan = '{"opengym_plan":1,"routines":[]}'

describe('the plan built into the app', () => {
  beforeEach(() => localStorage.clear())
  it('is read on the phone only', async () => {
    expect(await readIncludedPlans(true, answer(plan))).toEqual([plan])
    expect(await readIncludedPlans(false, answer(plan))).toEqual([])
  })
  it('is nothing when the app has none: a 404, the page itself, other JSON, no answer', async () => {
    expect(await readIncludedPlans(true, answer('', false))).toEqual([])
    expect(await readIncludedPlans(true, answer('<!doctype html>'))).toEqual([])
    expect(await readIncludedPlans(true, answer('{"a":1}'))).toEqual([])
    expect(await readIncludedPlans(true, async () => { throw new Error('x') })).toEqual([])
  })
  it('may be several, in the file\'s order', async () => {
    const two = '{"opengym_plans":[{"opengym_plan":1,"name":"B"},null,{"opengym_plan":1,"name":"A"}]}'
    expect((await readIncludedPlans(true, answer(two))).map(x => JSON.parse(x).name)).toEqual(['B', 'A'])
  })
  it('is offered once, and again when it changed', () => {
    expect(offerIncludedPlan(plan)).toBe(true)
    expect(offerIncludedPlan(plan)).toBe(false)
    expect(offerIncludedPlan(plan + ' ')).toBe(true)
  })
})
