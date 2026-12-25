export function getErrorMessage(err, fallback = 'Request failed. Please try again.') {
  if (err?.response) {
    const { status, data } = err.response;
    if (data && typeof data === 'object' && data.message) {
      return data.message;
    }
    if (typeof data === 'string' && data.trim()) {
      return `Server error (${status}): ${data}`;
    }
    if (status >= 500) {
      return `Backend service unavailable (HTTP ${status}). Check that AuthService, UserService, and MySQL are running.`;
    }
    return `Request failed with HTTP ${status}.`;
  }
  if (err?.request) {
    return 'Cannot reach the server. Check that the backend services are running.';
  }
  return err?.message || fallback;
}
