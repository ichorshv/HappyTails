const STATUS = {
  DRAFT: ['Чернова', 'bg-deep/10 text-deep', 'bg-ink/40'],
  AVAILABLE: ['Свободен', 'bg-mint text-deep', 'bg-leaf'],
  RESERVED: ['Резервиран', 'bg-peach/25 text-deep', 'bg-peach'],
  ADOPTED: ['Осиновен', 'bg-teal/15 text-deep', 'bg-teal'],
}

/** Status of an animal in the admin panel, as a small colored pill. */
export default function StaffStatusBadge({ status }) {
  const [label, colors, dot] = STATUS[status] ?? [status, 'bg-deep/10 text-deep', 'bg-ink/40']
  return (
    <span
      className={`inline-flex shrink-0 items-center gap-1.5 rounded-pill px-2.5 py-0.5 text-xs font-bold ${colors}`}
    >
      <span aria-hidden="true" className={`size-1.5 rounded-full ${dot}`} />
      {label}
    </span>
  )
}
