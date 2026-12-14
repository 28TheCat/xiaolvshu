// Match complete JSON strings first, so digits inside user content remain untouched.
const token = /"(?:[^"\\]|\\.)*"|-?\d+(?:\.\d+)?(?:[eE][+-]?\d+)?/g

export function parseApiJson(text) {
  const safe = text.replace(token, value =>
    /^-?\d{16,}$/.test(value) && !Number.isSafeInteger(Number(value)) ? '"' + value + '"' : value
  )
  return JSON.parse(safe)
}
