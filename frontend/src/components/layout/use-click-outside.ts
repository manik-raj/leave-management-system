import { useEffect, type RefObject } from 'react'

/** Calls handler on a click outside `ref` or on Escape - used by popovers/menus. */
export function useClickOutside(ref: RefObject<HTMLElement | null>, active: boolean, handler: () => void) {
  useEffect(() => {
    if (!active) return
    const onPointer = (e: MouseEvent) => {
      if (ref.current && !ref.current.contains(e.target as Node)) handler()
    }
    const onKey = (e: KeyboardEvent) => e.key === 'Escape' && handler()
    document.addEventListener('mousedown', onPointer)
    document.addEventListener('keydown', onKey)
    return () => {
      document.removeEventListener('mousedown', onPointer)
      document.removeEventListener('keydown', onKey)
    }
  }, [ref, active, handler])
}
