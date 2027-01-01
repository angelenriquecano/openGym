// A plan built into the phone app (included-plan.json beside index.html), for someone who builds
// the app for one person: no file to find in Android's picker. It is a plan file like any other
// (lib/plan-share.js parsePlan) and goes through the same import sheet. The file is never in the
// repository; an app built without one has nothing here.
export const INCLUDED_PLAN_URL = 'included-plan.json'
const SEEN_KEY = 'og_included_plan'

/** The built-in plan's text, or null. A phone's local server answers a missing file with the page. */
export async function readIncludedPlan(mobile: boolean, fetchImpl: typeof fetch = fetch): Promise<string | null> {
  if (!mobile) return null
  try {
    const res = await fetchImpl(INCLUDED_PLAN_URL)
    if (!res.ok) return null
    const text = await res.text()
    return JSON.parse(text)?.opengym_plan ? text : null
  } catch { return null }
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
