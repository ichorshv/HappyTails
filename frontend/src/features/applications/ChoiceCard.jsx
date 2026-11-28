/** Selectable card/chip used by the questionnaire (yes/no answers). */
export default function ChoiceCard({ selected, onClick, children, rounded = 'rounded-[24px]' }) {
  return (
    <button
      type="button"
      aria-pressed={selected}
      onClick={onClick}
      className={`${rounded} px-5 py-3 text-center font-bold shadow-soft transition focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-ink ${
        selected ? 'bg-[#4a5e2a] text-white' : 'bg-white/50 text-ink hover:bg-white/80'
      }`}
    >
      {children}
    </button>
  )
}