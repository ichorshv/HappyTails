/** Glass card with a small uppercase title, groups related fields. */
export default function SectionCard({ title, children }) {
  return (
    <section className="rounded-[24px] bg-white/30 p-4 shadow-soft">
      <h2 className="mb-3 text-[11px] font-bold uppercase tracking-wider text-ink/60">{title}</h2>
      {children}
    </section>
  )
}