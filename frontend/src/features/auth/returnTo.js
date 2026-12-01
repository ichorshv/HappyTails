/**
 * Where to go after login or registration: the page that sent the visitor here
 * (ProtectedRoute puts it in location.state.from), with its ?query, or the home page.
 * The query matters: /applications/new?animalId=5 is useless without it.
 */
export function returnTo(location) {
  const from = location.state?.from
  return from ? `${from.pathname}${from.search ?? ''}` : '/'
}
