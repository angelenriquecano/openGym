// The plans built into the phone app (included-plan.json beside index.html), for someone who builds
// the app for one person: no file to find in Android's picker. Each is a plan file like any other
// (lib/plan-share.js parsePlan) and goes through the same import sheet. The file holds one plan, or
// several as { "opengym_plans": [...] } with the one to offer first. It is never in the repository;
// an app built without one has nothing here.
export const INCLUDED_PLAN_URL = 'included-plan.json'
const SEEN_KEY = 'og_included_plan'

/** The built-in plans' texts, [] for none. A phone's local server answers a missing file with the page. */
export async function readIncludedPlans(mobile: boolean, fetchImpl: typeof fetch = fetch): Promise<string[]> {
  if (!mobile) return []
  try {
    const res = await fetchImpl(INCLUDED_PLAN_URL)
    if (!res.ok) return []
    const text = await res.text()
    const data = JSON.parse(text)
    if (data?.opengym_plan) return [text]
    if (!Array.isArray(data?.opengym_plans)) return []
    return data.opengym_plans.filter((p: { opengym_plan?: unknown } | null) => p?.opengym_plan).map((p: unknown) => JSON.stringify(p))
  } catch { return [] }
}

// Enough to tell one version of the plan from the next.
const markOf = (text: string): string => {
  let h = 0
  for (let i = 0; i < text.length; i++) h = (h * 31 + text.charCodeAt(i)) | 0
  return text.length + ':' + h
}

/** Whether this plan has yet to be offered on this phone; true once per version of it. */
export function offerIncludedPlan(text: string): boolean {
  const mark = markOf(text)
  try {
    if (localStorage.getItem(SEEN_KEY) === mark) return false
    localStorage.setItem(SEEN_KEY, mark)
    return true
  } catch { return false }
}
