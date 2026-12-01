/** Selectable card/chip used by the questionnaire (yes/no answers). */
export default function ChoiceCard({ selected, onClick, children, rounded = 'rounded-2xl' }) {
  return (
    <button
      type="button"
      aria-pressed={selected}
      onClick={onClick}
      className={`${rounded} px-5 py-3 text-center font-bold font-sans transition focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-leaf ${
        selected ? 'bg-linear-to-r from-leaf to-teal text-white' : 'border border-deep/15 bg-white text-deep hover:border-teal/50'
      }`}
    >
      {children}
    </button>
  )
}