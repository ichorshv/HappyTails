import ChoiceCard from './ChoiceCard'
import Icon from './Icon'
import SectionCard from './SectionCard'
import { MOTIVATION_MAX } from './validation'

/** Step 3: experience, motivation and consent. */
export default function ExperienceStep({ form, errors, onChange }) {
  const length = form.motivation.length

  return (
    <div className="space-y-4">
      <SectionCard title="Опит">
        <fieldset>
          <legend className="mb-2 text-sm font-bold text-ink">Имали ли сте домашен любимец преди?</legend>
          <div className="grid grid-cols-2 gap-3">
            <ChoiceCard selected={form.hasExperience === true} onClick={() => onChange('hasExperience', true)}>
              Да
            </ChoiceCard>
            <ChoiceCard selected={form.hasExperience === false} onClick={() => onChange('hasExperience', false)}>
              Не
            </ChoiceCard>
          </div>
          {errors.hasExperience && <p className="mt-2 text-xs font-bold text-danger">{errors.hasExperience}</p>}
        </fieldset>
      </SectionCard>

      <SectionCard title="Разкажете ни повече">
        <label htmlFor="motivation" className="mb-1 block text-xs font-bold text-ink">
          Защо искате да осиновите това животно?
        </label>
        <textarea
          id="motivation"
          rows={5}
          value={form.motivation}
          onChange={(event) => onChange('motivation', event.target.value)}
          aria-invalid={errors.motivation ? true : undefined}
          className={`w-full rounded-xl border border-white bg-white px-3 py-2 text-sm text-ink shadow-soft outline-none focus-visible:ring-2 focus-visible:ring-ink ${
            errors.motivation ? 'ring-2 ring-danger' : ''
          }`}
        />
        <div className="mt-1 flex justify-between gap-4 text-xs">
          <span className="font-bold text-danger">{errors.motivation}</span>
          <span className={length > MOTIVATION_MAX ? 'font-bold text-danger' : 'text-ink/70'}>
            {length}/{MOTIVATION_MAX}
          </span>
        </div>
      </SectionCard>

      <div>
        <label className="flex cursor-pointer items-start gap-3 rounded-xl bg-[#fdf4ed] px-4 py-3 text-xs text-ink">
          <Icon name="shield" className="size-4 shrink-0 text-[#4a5e2a]" />
          <span className="flex-1">Съгласявам се данните ми да се обработват за целите на осиновяването.</span>
          <input
            type="checkbox"
            checked={form.consent}
            onChange={(event) => onChange('consent', event.target.checked)}
            className="size-4 accent-[#4a5e2a]"
          />
        </label>
        {errors.consent && <p className="mt-1 px-1 text-xs font-bold text-danger">{errors.consent}</p>}
      </div>
    </div>
  )
}