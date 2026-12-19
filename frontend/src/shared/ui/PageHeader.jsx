import { EYEBROW } from './styles'

export default function PageHeader({ eyebrow, title, children }) {
  return (
    <header className="flex flex-col gap-2 pt-4 md:pt-8">
      {eyebrow && <p className={EYEBROW}>{eyebrow}</p>}
      <h1 className="text-4xl leading-tight font-bold text-deep md:text-5xl">{title}</h1>
      {children && <p className="max-w-2xl font-sans text-lg text-deep/80">{children}</p>}
    </header>
  )
}
