import ChoiceCard from './ChoiceCard'
import { MOTIVATION_MAX } from './validation'

/** Step 3: experience, motivation and consent. */
export default function ExperienceStep({ form, errors, onChange }) {
  const length = form.motivation.length

  return (
    <div className="space-y-6">
      <fieldset>
        <legend className="mb-2 px-5 text-sm font-bold text-ink">Имали ли сте домашен любимец преди?</legend>
        <div className="grid grid-cols-2 gap-3">
          <ChoiceCard selected={form.hasExperience === true} onClick={() => onChange('hasExperience', true)}>
            Да
          </ChoiceCard>
          <ChoiceCard selected={form.hasExperience === false} onClick={() => onChange('hasExperience', false)}>
            Не
          </ChoiceCard>
        </div>
        {errors.hasExperience && <p className="mt-2 px-5 text-sm font-bold text-danger">{errors.hasExperience}</p>}
      </fieldset>

      <div>
        <label htmlFor="motivation" className="mb-1 block px-5 text-sm font-bold text-ink">
          Защо искате да осиновите това животно?
        </label>
        <textarea
          id="motivation"
          rows={5}
          value={form.motivation}
          onChange={(event) => onChange('motivation', event.target.value)}
          aria-invalid={errors.motivation ? true : undefined}
          className={`w-full rounded-[24px] bg-white/50 px-5 py-3 text-base text-ink shadow-soft outline-none focus-visible:ring-2 focus-visible:ring-ink ${
            errors.motivation ? 'ring-2 ring-danger' : ''
          }`}
        />
        <div className="mt-1 flex justify-between gap-4 px-5 text-sm">
          <span className="font-bold text-danger">{errors.motivation}</span>
          <span className={length > MOTIVATION_MAX ? 'font-bold text-danger' : 'text-deep'}>
            {length}/{MOTIVATION_MAX}
          </span>
        </div>
      </div>

      <div>
        <label className="flex cursor-pointer items-start gap-3 px-5 text-sm text-ink">
          <input
            type="checkbox"
            checked={form.consent}
            onChange={(event) => onChange('consent', event.target.checked)}
            className="mt-1 size-4 accent-deep"
          />
          Съгласявам се данните ми да се обработват за целите на осиновяването.
        </label>
        {errors.consent && <p className="mt-1 px-5 text-sm font-bold text-danger">{errors.consent}</p>}
      </div>
    </div>
  )
}