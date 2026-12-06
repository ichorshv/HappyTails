/**
 * Looks of the public site (home page) reused in the admin panel, so both feel like one product.
 */

/** Frosted glass surface: the side menu, cards, the table. */
export const GLASS =
  'border border-white/70 bg-white/45 shadow-[inset_0_1px_0_0_rgb(255_255_255/0.8),0_8px_32px_-8px_rgb(1_55_64/0.25)] backdrop-blur-[48px] backdrop-saturate-150'

/** Main call-to-action: green gradient with a soft colored glow, as on the home page. */
export const CTA =
  'inline-flex h-11 cursor-pointer items-center justify-center rounded-pill bg-linear-to-r from-leaf to-teal px-6 font-sans font-bold whitespace-nowrap text-white shadow-[0_6px_18px_-8px_color-mix(in_oklab,var(--color-teal)_60%,transparent)] transition duration-200 hover:-translate-y-px hover:shadow-[0_10px_24px_-8px_color-mix(in_oklab,var(--color-teal)_70%,transparent)] focus-visible:outline-2 focus-visible:outline-offset-4 focus-visible:outline-leaf disabled:cursor-not-allowed disabled:opacity-60'

/** Small secondary button (row actions, pagination). */
export const SMALL_BUTTON =
  'inline-flex h-11 cursor-pointer items-center justify-center rounded-pill border border-deep/10 bg-white/70 px-4 text-sm font-bold whitespace-nowrap transition hover:bg-white sm:h-8 disabled:cursor-default disabled:opacity-50'

/** "Мария Иванова" → "МИ", for the round avatars. */
export function initials(fullName) {
  return fullName
    .split(/\s+/)
    .filter(Boolean)
    .slice(0, 2)
    .map((part) => part[0].toUpperCase())
    .join('')
}
