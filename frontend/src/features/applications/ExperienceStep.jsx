import ChoiceCard from './ChoiceCard'
import Icon from './Icon'
import SectionCard from './SectionCard'
import { MOTIVATION_MAX } from './validation'

/** Step 3: experience, motivation and consent. */
export default function ExperienceStep({ form, errors, onChange }) {
  const length = form.motivation.length

  return (
    <div className="space-y-3">
      <SectionCard title="Опит">
        <fieldset>
          <legend className="mb-2 font-sans text-sm font-bold text-deep">Имали ли сте домашен любимец преди?</legend>
          <div className="grid grid-cols-2 gap-3">
            <ChoiceCard selected={form.hasExperience === true} onClick={() => onChange('hasExperience', true)}>
              Да
            </ChoiceCard>
            <ChoiceCard selected={form.hasExperience === false} onClick={() => onChange('hasExperience', false)}>
              Не
            </ChoiceCard>
          </div>
          {errors.hasExperience && <p className="mt-2 font-sans text-sm font-bold text-danger">{errors.hasExperience}</p>}
        </fieldset>
      </SectionCard>

      <SectionCard title="Разкажете ни повече">
        <label htmlFor="motivation" className="mb-1.5 block px-1 font-sans text-sm font-bold text-deep">
          Защо искате да осиновите това животно?
        </label>
        <textarea
          id="motivation"
          rows={4}
          value={form.motivation}
          onChange={(event) => onChange('motivation', event.target.value)}
          aria-invalid={errors.motivation ? true : undefined}
          className={`w-full resize-none rounded-2xl border border-deep/15 bg-white px-4 py-3 font-sans text-base text-deep outline-none focus-visible:ring-2 focus-visible:ring-leaf ${
            errors.motivation ? 'ring-2 ring-danger' : ''
          }`}
        />
        <div className="mt-1 flex justify-between gap-4 px-1 font-sans text-sm">
          <span className="font-bold text-danger">{errors.motivation}</span>
          <span className={length > MOTIVATION_MAX ? 'font-bold text-danger' : 'text-deep/60'}>
            {length}/{MOTIVATION_MAX}
          </span>
        </div>
      </SectionCard>

      <div>
        <label className="flex cursor-pointer items-start gap-3 rounded-2xl bg-peach/15 px-4 py-3 font-sans text-sm text-deep">
          <Icon name="shield" className="size-4 shrink-0 text-teal" />
          <span className="flex-1">Съгласявам се данните ми да се обработват за целите на осиновяването.</span>
          <input
            type="checkbox"
            checked={form.consent}
            onChange={(event) => onChange('consent', event.target.checked)}
            className="size-4 accent-teal"
          />
        </label>
        {errors.consent && <p className="mt-1 px-1 font-sans text-sm font-bold text-danger">{errors.consent}</p>}
      </div>
    </div>
  )
}