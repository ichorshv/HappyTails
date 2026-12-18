const observer =
  typeof IntersectionObserver === 'undefined'
    ? null
    : new IntersectionObserver(
        (entries) => {
          entries.forEach((entry) => {
            if (!entry.isIntersecting) return
            entry.target.classList.add('is-visible')
            observer.unobserve(entry.target)
          })
        },
        { threshold: 0.15, rootMargin: '0px 0px -8% 0px' },
      )

export default function reveal(element) {
  if (!element) return
  element.classList.add('reveal')
  if (observer) observer.observe(element)
  else element.classList.add('is-visible')
}
