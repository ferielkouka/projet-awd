import { useCallback, useSyncExternalStore } from 'react'

// Offres en favoris, gardées dans le navigateur (localStorage)
const KEY = 'studhire.saved'
const listeners = new Set()
const read = () => localStorage.getItem(KEY) || '[]'

export function useSaved() {
  const raw = useSyncExternalStore((cb) => { listeners.add(cb); return () => listeners.delete(cb) }, read)
  const ids = JSON.parse(raw)
  const toggle = useCallback((id) => {
    const cur = JSON.parse(read())
    const next = cur.includes(id) ? cur.filter((x) => x !== id) : [...cur, id]
    localStorage.setItem(KEY, JSON.stringify(next))
    listeners.forEach((l) => l())
  }, [])
  return { ids, isSaved: (id) => ids.includes(id), toggle }
}
