import { useEffect } from 'react'

const SITE_NAME = 'Happy Tails'

export function formatTitle(title) {
  return title ? `${title} – ${SITE_NAME}` : SITE_NAME
}

export default function usePageTitle(title) {
  useEffect(() => {
    if (title) document.title = formatTitle(title)
  }, [title])
}
