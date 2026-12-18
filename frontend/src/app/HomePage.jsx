import { useEffect, useRef, useState } from 'react'
import { Link } from 'react-router-dom'
import reveal from '../shared/ui/reveal'
import Container from '../shared/ui/Container'
import AnimalCard from '../features/animals/AnimalCard'
import { fetchCatalog } from '../features/animals/api'
import heroPets from '../assets/home/hero-pets.png'
import circle1 from '../assets/home/why/circle-1.svg'
import circle2 from '../assets/home/why/circle-2.svg'
import circle3 from '../assets/home/why/circle-3.svg'
import circle4 from '../assets/home/why/circle-4.svg'
import heart from '../assets/home/why/heart.svg'
import house from '../assets/home/why/house.svg'
import pawToe1 from '../assets/home/why/paw-toe-1.svg'
import pawToe2 from '../assets/home/why/paw-toe-2.svg'
import pawToe3 from '../assets/home/why/paw-toe-3.svg'
import pawToe4 from '../assets/home/why/paw-toe-4.svg'
import pawPad from '../assets/home/why/paw-pad.svg'
import treeCrown from '../assets/home/why/tree-crown.svg'
import treeTrunk from '../assets/home/why/tree-trunk.svg'
import treeBranchLeft from '../assets/home/why/tree-branch-left.svg'
import treeBranchRight from '../assets/home/why/tree-branch-right.svg'

/**
 * Main call-to-action: green gradient with a soft colored glow.
 */
const CTA =
  'flex items-center justify-center rounded-pill bg-linear-to-r from-leaf to-teal font-sans font-bold whitespace-nowrap text-white shadow-[0_6px_18px_-8px_color-mix(in_oklab,var(--color-teal)_60%,transparent)] transition duration-200 hover:-translate-y-px hover:shadow-[0_10px_24px_-8px_color-mix(in_oklab,var(--color-teal)_70%,transparent)] focus-visible:outline-2 focus-visible:outline-offset-4 focus-visible:outline-leaf'

/** Frosted glass surface shared by the hero, the cards and the closing band. */
const GLASS = 'border border-white/70 bg-white/45 shadow-soft backdrop-blur-2xl'

const RESPONSIBILITIES = [
  {
    title: 'Това е ангажимент за години',
    text: 'Кучетата и котките живеят 10–15 години, а често и повече. Осиновяването не е решение за сезон, а обещание за целия живот на животното. Много от тях вече са били изоставени веднъж и второ връщане в приюта им тежи още повече.',
    points: [
      'Помисли къде ще живееш след няколко години и дали животното ще може да дойде с теб.',
      'Ако живееш под наем, провери дали хазяинът позволява домашни любимци.',
      'Реши кой ще се грижи за него, когато пътуваш или си болен.',
    ],
  },
  {
    title: 'Нужни са време и внимание',
    text: 'Животното има нужда от теб всеки ден, не само когато ти е удобно. Кучетата се нуждаят от разходки поне два пъти дневно, а котките от игра и компания. Затова във въпросника питаме колко часа ще остава само.',
    points: [
      'Първите седмици са най-трудни: новият дом е непознат и стресиращ.',
      'Обучението изисква търпение и постоянство, а не наказания.',
      'Животно, което е само по цял ден, често става тревожно или разрушително.',
    ],
  },
  {
    title: 'Грижата струва пари',
    text: 'Освен храна има ваксини, обезпаразитяване, редовни прегледи и неочаквани разходи при болест или инцидент. Планирай ги предварително, за да не се налага животното да се връща в приюта заради пари.',
    points: [
      'Качествената храна е основата на здравето и често спестява разходи за ветеринар.',
      'Заложи месечна сума за непредвидени прегледи и лечение.',
      'Помисли и за нашийник, повод, легло, играчки и транспортна чанта.',
    ],
  },
  {
    title: 'Подготви дома си',
    text: 'Новото място е непознато и плашещо. Преди животното да пристигне, направи дома безопасен и приготви всичко нужно, за да се почувства спокойно от първия ден. Всяко животно в каталога има и изисквания към дома, прочети ги внимателно.',
    points: [
      'Прибери кабели, препарати, лекарства и растения, които са отровни за животни.',
      'Осигури му тихо място за почивка, където никой няма да го безпокои.',
      'Ако имаш деца или други животни, ги запознавай постепенно и под наблюдение.',
    ],
  },
]

/** "Защо да осиновите?" cards. Icon parts are positioned inside the 250px circle from Figma. */
const REASONS = [
  {
    title: 'Даряваш нов живот',
    circle: circle1,
    icon: [{ src: heart, width: 193.5, height: 182.5, x: 26.75, y: 42.75 }],
    text: 'Ти му даваш дом. То ти дава цялото си сърце. За много от животните в приюта това ще е първият истински дом – място, където са в безопасност и обичани.',
    footer: [
      ['Топло място, което', 'да нарече свое'],
      ['Семейство,', 'на което да се довери'],
    ],
  },
  {
    title: 'Някой винаги те чака',
    circle: circle2,
    icon: [{ src: house, width: 162.5, height: 192.5, x: 44.75, y: 19.75 }],
    text: 'Всеки ден у дома ще те посреща някой, който просто се радва, че си там. Без значение какъв ден си имал - опашката ще маха, а мъркането ще те успокои.',
    footer: [
      ['Компания в дългите', 'вечери'],
      ['Повод за', 'разходка всеки ден'],
    ],
  },
  {
    title: 'Правиш място за още един',
    circle: circle3,
    icon: [
      { src: pawToe1, width: 40.5, height: 46.5, x: 70.72, y: 32.72 },
      { src: pawToe2, width: 40.5, height: 46.5, x: 138.73, y: 32.72, flip: true },
      { src: pawToe3, width: 40.5, height: 45.5, x: 26.75, y: 88.7 },
      { src: pawToe4, width: 40.5, height: 45.5, x: 182.75, y: 88.7, flip: true },
      { src: pawPad, width: 138.5, height: 113.5, x: 55.75, y: 98.71 },
    ],
    text: 'Всяко осиновяване освобождава място в приюта за следващото животно в нужда. Така с едно решение помагаш не на едно, а на две животни.',
    footer: [
      ['Едно животно', 'намира своя дом'],
      ['Друго получава', 'място и грижа'],
    ],
  },
  {
    title: 'Опознавате се спокойно',
    circle: circle4,
    icon: [
      { src: treeCrown, width: 157.5, height: 150.5, x: 49.75, y: 26.79 },
      { src: treeTrunk, width: 2.5, height: 137.5, x: 126.71, y: 77.8 },
      { src: treeBranchLeft, width: 26.5, height: 25.5, x: 102.73, y: 100.81 },
      { src: treeBranchRight, width: 27.5, height: 25.5, x: 126.71, y: 128.8 },
    ],
    text: 'Първо излизате заедно на разходка, после решавате - без бързане. Разходката е в приюта и трае около час, за да усетите дали си пасвате.',
    footer: [
      ['Запознанство', 'в позната за него среда'],
      ['Решението е общо -', 'твое и на приюта'],
    ],
  },
]

const ADOPTION_STEPS = [
  { title: 'Избери', text: 'Разгледай животните и избери това, което ти допада.' },
  { title: 'Кандидатствай', text: 'Подай заявление и попълни кратък въпросник за дома си.' },
  { title: 'Изчакай реда си', text: 'Ако всичко е наред, влизаш в опашката и получаваш имейл с мястото си.' },
  { title: 'Запази разходка', text: 'Когато дойде твоят ред, имаш 48 часа да запазиш час за разходка.' },
  { title: 'Одобрение', text: 'След разходката служителите на приюта одобряват заявлението.' },
  { title: 'У дома', text: 'Вземаш новия си приятел у дома.' },
]

const HERO_FACTS = [
  { value: 'около час', label: 'разходка в приюта, преди да решиш' },
  { value: '48 часа', label: 'да запазиш час, когато дойде редът ти' },
  { value: 'Заедно', label: 'решението е твое и на приюта' },
]

const EYEBROW = 'text-lg font-semibold text-deep/70 sm:text-xl'
const SOFT = 'reveal-soft'

const FULL = 'ml-[calc(50%-50vw)] w-screen'

const STEP_ICONS = [
  <>
    <circle cx="11" cy="11" r="7" />
    <path d="m21 21-4.3-4.3" />
  </>,
  <>
    <path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z" />
    <path d="M14 2v6h6M8 13h8M8 17h5" />
  </>,
  <>
    <path d="M5 22h14M5 2h14M17 22v-4.172a2 2 0 0 0-.586-1.414L12 12l-4.414 4.414A2 2 0 0 0 7 17.828V22M7 2v4.172a2 2 0 0 0 .586 1.414L12 12l4.414-4.414A2 2 0 0 0 17 6.172V2" />
  </>,
  <>
    <rect width="18" height="18" x="3" y="4" rx="2" />
    <path d="M8 2v4M16 2v4M3 10h18M9 16l2 2 4-4" />
  </>,
  <>
    <path d="M20 13c0 5-3.5 7.5-7.66 8.95a1 1 0 0 1-.67-.01C7.5 20.5 4 18 4 13V6a1 1 0 0 1 1-1c2 0 4.5-1.2 6.24-2.72a1.17 1.17 0 0 1 1.52 0C14.51 3.81 17 5 19 5a1 1 0 0 1 1 1z" />
    <path d="m9 12 2 2 4-4" />
  </>,
  <>
    <path d="m3 9 9-7 9 7v11a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z" />
    <path d="M9 22V12h6v10" />
  </>,
]

const STEPS_SCROLL = 55
const REASONS_SCROLL = 65

function useScrollProgress(kind, count = 0) {
  const ref = useRef(null)
  const [active, setActive] = useState(0)

  useEffect(() => {
    const element = ref.current
    if (!element) return undefined

    let frame = 0
    let last = -1
    const update = () => {
      frame = 0
      const rect = element.getBoundingClientRect()
      const height = window.innerHeight
      let p
      if (kind === 'pin') p = -rect.top / Math.max(rect.height - height, 1)
      else if (kind === 'out') p = -rect.top / rect.height
      else p = (height - rect.top) / height
      p = Math.min(Math.max(p, 0), 1)
      element.style.setProperty('--p', p.toFixed(4))
      element.style.setProperty('--in', Math.min(Math.max((height - rect.top) / height, 0), 1).toFixed(4))

      if (count) {
        const index = Math.min(count - 1, Math.floor(p * count))
        if (index !== last) {
          last = index
          setActive(index)
        }
      }
    }
    const onScroll = () => {
      if (!frame) frame = requestAnimationFrame(update)
    }

    onScroll()
    window.addEventListener('scroll', onScroll, { passive: true })
    window.addEventListener('resize', onScroll)
    return () => {
      cancelAnimationFrame(frame)
      window.removeEventListener('scroll', onScroll)
      window.removeEventListener('resize', onScroll)
    }
  }, [kind, count])

  const goTo = (index) => {
    const element = ref.current
    const range = element.offsetHeight - window.innerHeight
    const top = element.getBoundingClientRect().top + window.scrollY
    window.scrollTo({ top: top + ((index + 0.5) / count) * range, behavior: 'smooth' })
  }

  return { ref, active, goTo }
}

function useGlowFade(ref) {
  useEffect(() => {
    const root = document.documentElement
    let frame = 0
    const update = () => {
      frame = 0
      const element = ref.current
      if (!element) return
      const p = -element.getBoundingClientRect().top / element.offsetHeight
      root.style.setProperty('--glow', Math.min(Math.max(1 - p * 1.2, 0.2), 1).toFixed(3))
    }
    const onScroll = () => {
      if (!frame) frame = requestAnimationFrame(update)
    }
    onScroll()
    window.addEventListener('scroll', onScroll, { passive: true })
    window.addEventListener('resize', onScroll)
    return () => {
      cancelAnimationFrame(frame)
      window.removeEventListener('scroll', onScroll)
      window.removeEventListener('resize', onScroll)
      root.style.removeProperty('--glow')
    }
  }, [ref])
}

function useWaitingAnimals() {
  const [catalog, setCatalog] = useState(null)

  useEffect(() => {
    let alive = true
    fetchCatalog('')
      .then((data) => alive && setCatalog(data))
      .catch(() => {})
    return () => {
      alive = false
    }
  }, [])

  return catalog
}

const pinnedHeight = (count, perItem) => ({ height: `calc(100svh + ${count * perItem}svh)` })
const stateOf = (index, active) => (index === active ? 'active' : index < active ? 'before' : 'after')
function ScrollWash({ spheres }) {
  return (
    <div aria-hidden="true" className="wash pointer-events-none absolute inset-0 -z-10">
      {spheres.map(([tone, origin]) => (
        <span key={tone} className="wash-sphere wash-scroll absolute inset-0" style={{ '--tone': `var(${tone})`, '--ox': origin }} />
      ))}
    </div>
  )
}


function ReasonBadge({ circle, icon }) {
  return (
    <span aria-hidden="true" className="relative block size-full">
      <img src={circle} alt="" className="absolute inset-0 size-full" />
      {icon.map(({ src, width, height, x, y, flip }) => (
        <img
          key={`${x}-${y}`}
          src={src}
          alt=""
          style={{ left: `${x / 2.5}%`, top: `${y / 2.5}%`, width: `${width / 2.5}%`, height: `${height / 2.5}%` }}
          className={`absolute max-w-none ${flip ? '-scale-x-100' : ''}`}
        />
      ))}
    </span>
  )
}

function Photo({ src, className = '' }) {
  return (
    <span className={`block overflow-hidden rounded-full border-white shadow-soft ${className}`}>
      <img src={src} alt="" loading="lazy" className="size-full object-cover" />
    </span>
  )
}

function Hero({ photos, total }) {
  const { ref } = useScrollProgress('out')
  useGlowFade(ref)

  return (
    <section id="top" ref={ref} className={`${FULL} relative -mt-12 flex min-h-svh items-center overflow-hidden pt-24 pb-12`}>
      <Container className="grid w-full items-center gap-10 lg:grid-cols-[minmax(0,1fr)_minmax(0,1.15fr)] lg:gap-6">
        <div className="hero-text">
          <div className="flex flex-col items-center text-center lg:items-start lg:text-left">
            <h1 className="enter text-6xl leading-none font-bold whitespace-nowrap sm:text-8xl lg:text-[7rem]" style={{ '--i': 0 }}>
              Дай шанс.
            </h1>
            <p className="enter mt-6 max-w-[37.5rem] text-2xl leading-snug sm:text-[1.875rem]" style={{ '--i': 1 }}>
              Всяко животно тук има история. Нека следващата глава бъде с теб.
            </p>
            <div className="enter mt-10 flex flex-col items-center gap-4 sm:flex-row sm:gap-8" style={{ '--i': 2 }}>
              <Link to="/animals" className={`${CTA} w-[18.75rem] py-5 text-2xl`}>
                Запознай се с тях
              </Link>
              <a href="#steps" className="flex min-h-11 items-center font-sans text-xl whitespace-nowrap text-deep underline-offset-8 hover:underline">
                Как става осиновяването?
              </a>
            </div>
            {photos.length > 0 && (
              <div className="enter mt-8 hidden items-center gap-4 sm:flex" style={{ '--i': 3 }}>
                <ul className="flex -space-x-3">
                  {photos.slice(0, 4).map((photo) => (
                    <li key={photo}>
                      <Photo src={photo} className="size-12 border-2" />
                    </li>
                  ))}
                </ul>
                <p className="font-sans text-base sm:text-lg">
                  {total} {total === 1 ? 'животно чака' : 'животни чакат'} своя дом
                </p>
              </div>
            )}
            <dl className="enter mt-10 hidden w-full max-w-[37.5rem] grid-cols-3 border-t border-deep/15 pt-6 sm:grid" style={{ '--i': 4 }}>
              {HERO_FACTS.map(({ value, label }, i) => (
                <div key={value} className={`flex flex-col gap-1 px-3 sm:px-5 ${i === 0 ? 'lg:pl-0' : 'border-l border-deep/15'}`}>
                  <dt className="order-2 font-sans text-sm leading-snug opacity-75 sm:text-base">{label}</dt>
                  <dd className="text-xl font-bold sm:text-2xl">{value}</dd>
                </div>
              ))}
            </dl>
          </div>
        </div>

        <div className="hero-art lg:-mr-2 min-[1280px]:-mr-[calc((100vw-80rem)/2+0.5rem)]">
          <div className="relative isolate mx-auto w-full max-w-[35rem] lg:mx-0 lg:max-w-none">
            <div aria-hidden="true" className={`enter-disc absolute top-1/2 right-[6%] aspect-square w-[78%] -translate-y-[54%] rounded-full ${GLASS}`} />
            <div aria-hidden="true" className="enter-art absolute right-[10%] bottom-[11%] left-[16%] h-8 rounded-full bg-deep/25 blur-2xl" />
            <img
              src={heroPets}
              alt="Куче и котка, сгушени едно до друго"
              width="1778"
              height="1184"
              className="enter-art relative w-full"
            />
          </div>
        </div>
      </Container>
    </section>
  )
}

function StepVisual({ index, state, photo }) {
  const icon = (
    <svg
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="0.3"
      strokeLinecap="round"
      strokeLinejoin="round"
      className="draw size-full text-deep"
    >
      {STEP_ICONS[index]}
    </svg>
  )

  return (
    <div data-state={state} aria-hidden="true" className="stage-visual relative size-[min(30vh,18.75rem)] [grid-area:1/1] md:size-[min(52vh,28.75rem)]">
      <span className="stage-ring absolute -inset-[8%] rounded-full border border-deep/10" />
      <span className="absolute inset-0 rounded-full border border-white/80 bg-white/70 shadow-soft" />
      {photo ? (
        <>
          <Photo src={photo} className="absolute inset-[3%] border-0 shadow-none" />
          <span className="absolute right-0 bottom-[4%] size-[34%] rounded-full border border-white/80 bg-white/85 p-[8%] shadow-soft backdrop-blur-xl">{icon}</span>
        </>
      ) : (
        <span className="absolute inset-[26%]">{icon}</span>
      )}
    </div>
  )
}

function StepTimeline({ active, onSelect }) {
  const count = ADOPTION_STEPS.length

  return (
    <div className="relative mt-4 pb-9" style={{ '--n': count }}>
      <span aria-hidden="true" className="absolute top-5 right-5 left-5 h-px bg-deep/15" />
      <span
        aria-hidden="true"
        className="absolute top-5 right-5 left-5 h-0.5 -translate-y-1/2 origin-left bg-linear-to-r from-leaf to-teal"
        style={{ transform: 'scaleX(clamp(0, calc((var(--p, 0) * var(--n) - 0.5) / (var(--n) - 1)), 1))' }}
      />
      <ol className="relative flex justify-between">
        {ADOPTION_STEPS.map(({ title }, i) => {
          const done = i < active
          const current = i === active
          return (
            <li key={title} className="relative flex w-10 justify-center">
              <button
                type="button"
                onClick={() => onSelect(i)}
                aria-label={`Стъпка ${i + 1}: ${title}`}
                aria-current={current ? 'step' : undefined}
                className="group flex cursor-pointer flex-col items-center focus-visible:outline-none"
              >
                <span
                  className={`flex size-10 items-center justify-center rounded-full border font-sans text-base font-bold transition duration-500 group-focus-visible:outline-2 group-focus-visible:outline-offset-4 group-focus-visible:outline-leaf ${
                    current
                      ? 'scale-110 border-deep bg-deep text-white ring-8 ring-white/60'
                      : done
                        ? 'border-leaf bg-leaf text-white'
                        : 'border-deep/20 bg-white/70 group-hover:border-deep/50'
                  }`}
                >
                  {i + 1}
                </span>
                <span
                  className={`absolute top-12 hidden text-base font-semibold whitespace-nowrap transition duration-500 md:block ${
                    current ? 'opacity-100' : 'opacity-50 group-hover:opacity-80'
                  }`}
                >
                  {title}
                </span>
              </button>
            </li>
          )
        })}
      </ol>
    </div>
  )
}

function Steps({ photos }) {
  const { ref, active, goTo } = useScrollProgress('pin', ADOPTION_STEPS.length)

  return (
    <section id="steps" ref={ref} aria-labelledby="steps-title" style={pinnedHeight(ADOPTION_STEPS.length, STEPS_SCROLL)} className={`${FULL} relative`}>
      <div className="sticky top-0 isolate flex h-svh flex-col overflow-hidden pt-24 pb-4 sm:pb-8">
        <ScrollWash spheres={[['--color-teal', '82%']]} />
        <Container className="flex flex-1 flex-col">
          <header>
            <p className="font-sans text-sm font-bold tracking-widest text-coral uppercase sm:text-base">Стъпка по стъпка</p>
            <h2 id="steps-title" className="mt-2 text-3xl leading-tight font-bold sm:text-[2.5rem]">
              Как става осиновяването?
            </h2>
          </header>

          <ol className="sr-only">
            {ADOPTION_STEPS.map(({ title, text }) => (
              <li key={title}>
                {title}. {text}
              </li>
            ))}
          </ol>

          <div aria-hidden="true" className="grid flex-1 items-center gap-4 md:grid-cols-[minmax(0,6fr)_minmax(0,5fr)] md:gap-16">
            <div className="grid">
              {ADOPTION_STEPS.map(({ title, text }, i) => (
                <div key={title} data-state={stateOf(i, active)} className="stage-panel flex flex-col justify-center gap-3 [grid-area:1/1] md:gap-5">
                  <span className="hidden bg-linear-to-b from-teal/40 to-teal/0 bg-clip-text font-sans text-[clamp(6rem,20vh,13.75rem)] leading-[0.85] font-black text-transparent md:block">
                    {String(i + 1).padStart(2, '0')}
                  </span>
                  <h3 className="text-4xl leading-tight font-bold md:text-[4rem]">{title}</h3>
                  <p className="max-w-[35rem] text-lg leading-relaxed opacity-85 md:text-[1.625rem]">{text}</p>
                </div>
              ))}
            </div>
            <div className="order-first grid place-items-center md:order-last">
              {ADOPTION_STEPS.map(({ title }, i) => (
                <StepVisual key={title} index={i} state={stateOf(i, active)} photo={photos.length ? photos[i % photos.length] : undefined} />
              ))}
            </div>
          </div>

          <StepTimeline active={active} onSelect={goTo} />
        </Container>
      </div>
    </section>
  )
}

function ReasonVisual({ reason, photo, state }) {
  return (
    <div data-state={state} aria-hidden="true" className="stage-visual relative [grid-area:1/1]">
      <div className="relative size-[12.5rem] sm:size-[17.5rem] md:size-[21.25rem] lg:size-[26.25rem]">
        {photo ? (
          <>
            <Photo src={photo} className="size-full border-4" />
            <span className="absolute -right-[3%] -bottom-[3%] block size-[38%] overflow-hidden rounded-full border-4 border-white shadow-soft">
              <ReasonBadge circle={reason.circle} icon={reason.icon} />
            </span>
          </>
        ) : (
          <ReasonBadge circle={reason.circle} icon={reason.icon} />
        )}
      </div>
    </div>
  )
}

function Reasons({ photos }) {
  const { ref, active, goTo } = useScrollProgress('pin', REASONS.length)

  return (
    <section id="why" ref={ref} aria-labelledby="why-title" style={pinnedHeight(REASONS.length, REASONS_SCROLL)} className={`${FULL} relative`}>
      <div className="sticky top-0 isolate flex h-svh flex-col overflow-hidden pt-24 pb-6 sm:pb-10">
        <ScrollWash spheres={[['--color-peach', '20%']]} />
        <Container className="flex flex-1 flex-col">
          <header>
            <p className={EYEBROW}>Защо да осиновите?</p>
            <h2 id="why-title" className="mt-2 max-w-[45rem] text-3xl leading-tight font-bold text-balance sm:text-[2.5rem]">
              Само малко любов променя два живота.
            </h2>
          </header>

          <ol className="sr-only">
            {REASONS.map(({ title, text }) => (
              <li key={title}>
                {title}. {text}
              </li>
            ))}
          </ol>

          <div aria-hidden="true" className="grid flex-1 items-center gap-6 md:grid-cols-[minmax(0,5fr)_minmax(0,6fr)] md:gap-16">
            <div className="grid place-items-center">
              {REASONS.map((reason, i) => (
                <ReasonVisual key={reason.title} reason={reason} photo={photos.length ? photos[(i + 6) % photos.length] : undefined} state={stateOf(i, active)} />
              ))}
            </div>
            <div className="grid">
              {REASONS.map(({ title, text, footer }, i) => (
                <div key={title} data-state={stateOf(i, active)} className="stage-panel flex flex-col justify-center gap-4 [grid-area:1/1] md:gap-6">
                  <h3 className="text-3xl leading-tight font-bold md:text-[3.5rem]">{title}</h3>
                  <p className="max-w-[37.5rem] text-lg leading-relaxed opacity-85 md:text-[1.5rem]">{text}</p>
                  <ul className="flex flex-wrap gap-3">
                    {footer.map(([first, second]) => (
                      <li key={first} className={`rounded-pill px-5 py-3 text-base font-semibold sm:text-lg ${GLASS}`}>
                        {first} {second}
                      </li>
                    ))}
                  </ul>
                </div>
              ))}
            </div>
          </div>

          <ol className="mt-4 grid grid-cols-4 gap-3 md:gap-6" style={{ '--n': REASONS.length }}>
            {REASONS.map(({ title }, i) => (
              <li key={title}>
                <button
                  type="button"
                  onClick={() => goTo(i)}
                  aria-label={`Причина ${i + 1}: ${title}`}
                  aria-current={i === active ? 'step' : undefined}
                  className="group flex w-full cursor-pointer flex-col gap-3 py-2 text-left focus-visible:outline-2 focus-visible:outline-offset-4 focus-visible:outline-leaf"
                >
                  <span className="relative h-1 overflow-hidden rounded-full bg-deep/10">
                    <span
                      className="absolute inset-0 origin-left rounded-full bg-linear-to-r from-leaf to-teal"
                      style={{ '--i': i, transform: 'scaleX(clamp(0, calc(var(--p, 0) * var(--n) - var(--i)), 1))' }}
                    />
                  </span>
                  <span className={`hidden text-base font-semibold transition duration-500 md:block ${i === active ? 'opacity-100' : 'opacity-50 group-hover:opacity-80'}`}>
                    {title}
                  </span>
                </button>
              </li>
            ))}
          </ol>
        </Container>
      </div>
    </section>
  )
}

function WaitingScene({ animals, total }) {
  const { ref } = useScrollProgress('in')

  return (
    <section id="animals" ref={ref} className={`${FULL} relative isolate flex min-h-svh items-center overflow-hidden py-20`}>
      <Container className="flex flex-col gap-8">
        <div ref={reveal} className={`${SOFT} flex flex-col items-center gap-3 text-center`}>
          <p className="text-lg font-semibold sm:text-xl">Чакат те</p>
          <h2 className="text-5xl leading-none font-bold sm:text-7xl">Запознай се с тях.</h2>
          <p className="text-lg opacity-85 sm:text-2xl">
            {total} {total === 1 ? 'животно чака' : 'животни чакат'} своя дом.
          </p>
        </div>
        <ul className="grid grid-cols-2 gap-4 md:grid-cols-4 md:gap-8">
          {animals.map((animal, i) => (
            <li key={animal.id} ref={reveal} style={{ '--i': i }} className={SOFT}>
              <AnimalCard animal={animal} />
            </li>
          ))}
        </ul>
        <div ref={reveal} className={`${SOFT} flex justify-center`}>
          <Link to="/animals" className={`${CTA} px-10 py-3.5 text-xl`}>
            Виж всички
          </Link>
        </div>
      </Container>
    </section>
  )
}

function WaitingAnimals({ catalog }) {
  const animals = catalog?.content?.slice(0, 4)
  if (!animals?.length) return null
  return <WaitingScene animals={animals} total={catalog.totalElements} />
}

function Responsibilities({ photos }) {
  const { ref } = useScrollProgress('in')
  const [active, setActive] = useState(0)
  const { title, text, points } = RESPONSIBILITIES[active]

  const onKeyDown = (event) => {
    const step = { ArrowDown: 1, ArrowRight: 1, ArrowUp: -1, ArrowLeft: -1 }[event.key]
    if (!step) return
    event.preventDefault()
    const next = (active + step + RESPONSIBILITIES.length) % RESPONSIBILITIES.length
    setActive(next)
    document.getElementById(`responsibility-tab-${next}`)?.focus()
  }

  return (
    <section id="responsibility" ref={ref} className={`${FULL} relative isolate flex min-h-svh items-center overflow-hidden py-24`}>
      <Container className="w-full">
        <div ref={reveal} className={`${SOFT} grid gap-10 lg:grid-cols-[minmax(0,4fr)_minmax(0,7fr)] lg:gap-20`}>
          <div className="flex flex-col gap-10">
            <div>
              <p className={EYEBROW}>Преди да решиш</p>
              <h2 className="mt-2 text-4xl leading-tight font-bold text-balance sm:text-5xl">Осиновяването е отговорност.</h2>
            </div>
            <div role="tablist" aria-orientation="vertical" aria-label="Преди да решиш" className="relative flex flex-col gap-2" onKeyDown={onKeyDown}>
              <span
                aria-hidden="true"
                className="tab-pill absolute inset-x-0 top-0 h-16 rounded-[22px] border border-white/80 bg-white/75 shadow-soft"
                style={{ transform: `translateY(${active * 4.5}rem)` }}
              />
              {RESPONSIBILITIES.map((item, i) => {
                const selected = i === active
                return (
                  <button
                    key={item.title}
                    id={`responsibility-tab-${i}`}
                    type="button"
                    role="tab"
                    aria-selected={selected}
                    aria-controls="responsibility-panel"
                    tabIndex={selected ? 0 : -1}
                    onClick={() => setActive(i)}
                    className={`relative flex h-16 cursor-pointer items-center gap-4 rounded-[22px] px-5 text-left text-lg font-bold transition duration-300 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-leaf ${
                      selected ? '' : 'opacity-60 hover:opacity-100'
                    }`}
                  >
                    <span className={`font-sans text-sm font-bold tabular-nums transition duration-300 ${selected ? 'text-teal' : 'opacity-60'}`}>
                      {String(i + 1).padStart(2, '0')}
                    </span>
                    {item.title}
                  </button>
                )
              })}
            </div>
          </div>
          <div
            key={active}
            id="responsibility-panel"
            role="tabpanel"
            aria-labelledby={`responsibility-tab-${active}`}
            className="panel-in flex flex-col gap-7 lg:min-h-[30rem] lg:justify-center lg:border-l lg:border-deep/10 lg:pl-20"
          >
            <div className="flex items-start justify-between gap-6">
              <h3 className="text-[2rem] leading-tight font-bold sm:text-[2.75rem]">{title}</h3>
              {photos.length > 0 && <Photo src={photos[(active + 2) % photos.length]} className="size-16 shrink-0 border-2 sm:size-24 sm:border-4" />}
            </div>
            <p className="text-lg leading-relaxed opacity-85 sm:text-2xl">{text}</p>
            <ul className="flex flex-col divide-y divide-deep/10 border-y border-deep/10">
              {points.map((point) => (
                <li key={point} className="flex gap-4 py-5 text-base leading-relaxed opacity-85 sm:text-xl">
                  <span aria-hidden="true" className="mt-[0.6em] size-2 shrink-0 rounded-full bg-leaf" />
                  {point}
                </li>
              ))}
            </ul>
          </div>
        </div>
      </Container>
    </section>
  )
}

function ClosingBand() {
  const { ref } = useScrollProgress('in')

  return (
    <section id="closing" ref={ref} className={`${FULL} relative isolate flex min-h-svh flex-col items-center justify-between overflow-hidden pt-28 pb-10 text-center`}>
      <ScrollWash spheres={[['--color-peach', '50%']]} />
      <div ref={reveal} className={`${SOFT} flex flex-col items-center gap-5 px-6`}>
        <h2 className="max-w-[56.25rem] text-4xl leading-none font-bold text-balance sm:text-6xl lg:text-[5rem]">Готов ли си за нов приятел?</h2>
        <p className="text-xl opacity-85 sm:text-2xl">Разгледай животните, които чакат своя дом.</p>
        <Link to="/animals" className={`${CTA} mt-2 px-12 py-5 text-2xl`}>
          Запознай се с тях
        </Link>
      </div>
      <div className="closing-art relative isolate mt-10 flex w-full justify-center px-6">
        <div aria-hidden="true" className="absolute bottom-[4%] left-1/2 h-6 w-[min(56svh,70%)] -translate-x-1/2 rounded-full bg-deep/20 blur-2xl" />
        <img src={heroPets} alt="" width="1778" height="1184" className="relative h-[min(36svh,26.25rem)] w-auto max-w-full" />
      </div>
    </section>
  )
}

/** Home page: full-screen scenes: hero, steps, reasons, waiting animals, responsibilities and the closing. */
const SCENES = [
  { id: 'top', label: 'Начало' },
  { id: 'steps', label: 'Как става' },
  { id: 'why', label: 'Защо да осиновиш' },
  { id: 'animals', label: 'Чакат те' },
  { id: 'responsibility', label: 'Отговорността' },
]

function SceneNav() {
  const [active, setActive] = useState(SCENES[0].id)
  const [visible, setVisible] = useState(true)

  useEffect(() => {
    let frame = 0
    const update = () => {
      frame = 0
      const line = window.innerHeight * 0.4
      let current = SCENES[0].id
      for (const { id } of SCENES) {
        const element = document.getElementById(id)
        if (element && element.getBoundingClientRect().top <= line) current = id
      }
      setActive(current)
      const closing = document.getElementById('closing')
      setVisible(!closing || closing.getBoundingClientRect().top > window.innerHeight * 0.5)
    }
    const onScroll = () => {
      if (!frame) frame = requestAnimationFrame(update)
    }
    update()
    window.addEventListener('scroll', onScroll, { passive: true })
    window.addEventListener('resize', onScroll)
    return () => {
      cancelAnimationFrame(frame)
      window.removeEventListener('scroll', onScroll)
      window.removeEventListener('resize', onScroll)
    }
  }, [])

  const goTo = (id) => {
    const calm = window.matchMedia('(prefers-reduced-motion: reduce)').matches
    const behavior = calm ? 'auto' : 'smooth'
    if (id === 'top') window.scrollTo({ top: 0, behavior })
    else document.getElementById(id)?.scrollIntoView({ behavior, block: 'start' })
  }

  return (
    <nav
      aria-label="Разделите на началната страница"
      className={`fixed top-1/2 right-5 z-40 hidden -translate-y-1/2 transition-opacity duration-300 lg:block ${visible ? '' : 'pointer-events-none opacity-0'}`}
    >
      <ul className="flex flex-col rounded-pill border border-white/70 bg-white/50 px-1 py-2 shadow-soft backdrop-blur-xl">
        {SCENES.map(({ id, label }) => (
          <li key={id}>
            <button
              type="button"
              aria-label={label}
              aria-current={active === id ? 'true' : undefined}
              tabIndex={visible ? 0 : -1}
              onClick={() => goTo(id)}
              className="group relative flex size-8 cursor-pointer items-center justify-center rounded-full focus-visible:outline-2 focus-visible:outline-offset-1 focus-visible:outline-teal"
            >
              <span className={`size-2.5 rounded-full transition duration-300 ${active === id ? 'scale-125 bg-teal' : 'bg-deep/25 group-hover:bg-deep/50'}`} />
              <span className="pointer-events-none absolute right-full mr-3 rounded-pill bg-deep px-3 py-1 font-sans text-sm font-semibold whitespace-nowrap text-white opacity-0 transition group-hover:opacity-100 group-focus-visible:opacity-100">
                {label}
              </span>
            </button>
          </li>
        ))}
      </ul>
    </nav>
  )
}

export default function HomePage() {
  const catalog = useWaitingAnimals()
  const photos = catalog?.content?.map((animal) => animal.photoUrl).filter(Boolean) ?? []

  return (
    <div className="flex flex-col">
      <SceneNav />
      <Hero photos={photos} total={catalog?.totalElements} />
      <Steps photos={photos} />
      <Reasons photos={photos} />
      <WaitingAnimals catalog={catalog} />
      <Responsibilities photos={photos} />
      <ClosingBand />
    </div>
  )
}
