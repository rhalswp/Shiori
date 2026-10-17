// A malformed percent escape in a shared URL is still a search term, not a
// reason to take down the application shell.
export function decodeRouteSegment(value = '') {
  try {
    return decodeURIComponent(value);
  } catch {
    return value;
  }
}
