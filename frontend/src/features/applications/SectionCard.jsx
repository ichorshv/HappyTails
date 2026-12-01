/** Glass card with a small uppercase title, groups related fields. */
export default function SectionCard({ title, children }) {
  return (
    <section className="rounded-2xl border border-deep/10 bg-paper/60 p-4">
      <h2 className="mb-3 font-sans text-xs font-bold tracking-wider text-deep/70 uppercase">{title}</h2>
      {children}
    </section>
  )
}