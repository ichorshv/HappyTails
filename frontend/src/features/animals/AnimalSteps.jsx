const STEPS = ['Данни', 'Снимки', 'Публикуване']

export default function AnimalSteps({ current }) {
  return (
    <ol aria-label="Стъпки" className="mb-6 flex items-center gap-2 text-sm font-bold">
      {STEPS.map((label, index) => {
        const done = index < current
        const active = index === current
        return (
          <li
            key={label}
            aria-current={active ? 'step' : undefined}
            className="flex items-center gap-2 last:flex-none"
          >
            <span
              className={`flex size-7 shrink-0 items-center justify-center rounded-full text-xs ${
                done
                  ? 'bg-teal text-white'
                  : active
                    ? 'bg-deep text-white'
                    : 'border border-deep/20 text-deep/50'
              }`}
            >
              {done ? '✓' : index + 1}
            </span>
            <span className={active ? 'text-deep' : done ? 'text-deep/80' : 'text-deep/50'}>{label}</span>
            {index < STEPS.length - 1 && (
              <span aria-hidden="true" className={`h-px w-3 sm:w-12 ${done ? 'bg-teal' : 'bg-deep/15'}`} />
            )}
          </li>
        )
      })}
    </ol>
  )
}
