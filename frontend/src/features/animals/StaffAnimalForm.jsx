import { useId, useState } from 'react'
import { toFormError } from '../../shared/apiClient'
import Input from '../../shared/ui/Input'
import FormError from '../auth/FormError'
import { CTA, GLASS } from '../admin/styles'
import AnimalIcon from './AnimalIcon'
import { createAnimal, updateAnimal } from './api'
import { REQUIREMENTS } from './labels'

const NAME_MAX = 100
const NOTES_MAX = 1000

const SPECIES_CHOICES = [
  ['DOG', 'Куче'],
  ['CAT', 'Котка'],
]
const SIZE_CHOICES = [
  ['SMALL', 'Малък'],
  ['MEDIUM', 'Среден'],
  ['LARGE', 'Голям'],
]
const YES_NO = [
  [true, 'Да'],
  [false, 'Не'],
]

const SECTION = `rounded-3xl p-5 sm:p-7 ${GLASS}`
const SECTION_TITLE = 'mb-5 font-display text-xl font-bold'
const LABEL = 'mb-1 block px-5 text-base font-bold'

/** Form values from an animal of the API, or empty ones for a new animal. */
function toValues(animal) {
  return {
    name: animal?.name ?? '',
    species: animal?.species ?? null,
    size: animal?.size ?? null,
    years: animal ? String(Math.floor(animal.ageMonths / 12)) : '',
    months: animal ? String(animal.ageMonths % 12) : '',
    description: animal?.description ?? '',
    vaccinated: animal?.vaccinated ?? null,
    neutered: animal?.neutered ?? null,
    medicalNotes: animal?.medicalNotes ?? '',
    requirements: animal?.requirements ?? [],
  }
}

/** The same checks as the server, so most mistakes are shown before sending. */
function validate(values) {
  const errors = {}
  if (!values.name.trim()) errors.name = 'Въведете име.'
  else if (values.name.trim().length > NAME_MAX)
    errors.name = `Името е най-много ${NAME_MAX} знака.`
  if (!values.species) errors.species = 'Изберете вид.'
  if (!values.size) errors.size = 'Изберете размер.'
  const years = Number(values.years || 0)
  const months = Number(values.months || 0)
  if (values.years === '' && values.months === '') errors.ageMonths = 'Въведете възраст.'
  else if (!Number.isInteger(years) || years < 0 || years > 30)
    errors.ageMonths = 'Годините са цяло число от 0 до 30.'
  else if (!Number.isInteger(months) || months < 0 || months > 11)
    errors.ageMonths = 'Месеците са цяло число от 0 до 11.'
  if (!values.description.trim()) errors.description = 'Въведете описание.'
  if (values.vaccinated === null) errors.vaccinated = 'Изберете Да или Не.'
  if (values.neutered === null) errors.neutered = 'Изберете Да или Не.'
  if (values.medicalNotes.length > NOTES_MAX)
    errors.medicalNotes = `Бележките са най-много ${NOTES_MAX} знака.`
  return errors
}

/** Request body for POST / PUT /api/admin/animals. */
function toRequest(values) {
  return {
    name: values.name.trim(),
    species: values.species,
    ageMonths: Number(values.years || 0) * 12 + Number(values.months || 0),
    size: values.size,
    description: values.description.trim(),
    vaccinated: values.vaccinated,
    neutered: values.neutered,
    medicalNotes: values.medicalNotes.trim() || null,
    requirements: values.requirements,
  }
}

/** A row of pill buttons where exactly one is chosen (radio buttons underneath). */
function Choice({ label, name, options, value, onChange, error }) {
  const errorId = useId()
  return (
    <fieldset aria-describedby={error ? errorId : undefined}>
      <legend className={LABEL}>{label}</legend>
      <div
        className={`flex rounded-pill border border-deep/25 bg-white p-1 ${
          error ? 'ring-2 ring-danger' : ''
        }`}
      >
        {options.map(([optionValue, optionLabel]) => (
          <label
            key={String(optionValue)}
            className={`flex h-11 flex-1 cursor-pointer items-center justify-center rounded-pill px-3 text-sm font-bold transition has-focus-visible:ring-2 has-focus-visible:ring-ink ${
              value === optionValue ? 'bg-deep text-white shadow-soft' : 'text-deep hover:bg-mint'
            }`}
          >
            <input
              type="radio"
              name={name}
              checked={value === optionValue}
              onChange={() => onChange(optionValue)}
              className="sr-only"
            />
            {optionLabel}
          </label>
        ))}
      </div>
      {error && (
        <p id={errorId} className="mt-1 px-5 text-sm font-bold text-danger">
          {error}
        </p>
      )}
    </fieldset>
  )
}

/** A multi-line field in the look of <Input>, with a counter when it has a limit. */
function TextArea({ label, value, onChange, error, max, rows = 4, hint }) {
  const id = useId()
  return (
    <div>
      <label htmlFor={id} className={LABEL}>
        {label}
      </label>
      <textarea
        id={id}
        rows={rows}
        value={value}
        onChange={(event) => onChange(event.target.value)}
        aria-invalid={error ? true : undefined}
        aria-describedby={error ? `${id}-error` : undefined}
        className={`w-full rounded-3xl border border-deep/25 bg-white px-5 py-3 text-base text-ink outline-none focus-visible:ring-2 focus-visible:ring-ink ${
          error ? 'ring-2 ring-danger' : ''
        }`}
      />
      <p className="flex justify-between gap-4 px-5 text-sm">
        <span id={`${id}-error`} className="font-bold text-danger">
          {error ?? <span className="font-normal text-ink/60">{hint}</span>}
        </span>
        {max && (
          <span className={value.length > max ? 'font-bold text-danger' : 'text-ink/50'}>
            {value.length}/{max}
          </span>
        )}
      </p>
    </div>
  )
}

/**
 * Data of one animal: basic data, medical status and home requirements. Without `animal`
 * it creates a new draft, with it it edits that animal (the status does not change here).
 * `onSaved(saved)` gets the animal as the server returned it; `onDirtyChange` tells the page
 * whether there are unsaved changes.
 */
export default function StaffAnimalForm({ animal, onSaved, onDirtyChange }) {
  const [values, setValues] = useState(() => toValues(animal))
  const [errors, setErrors] = useState({})
  const [formError, setFormError] = useState(null)
  const [submitting, setSubmitting] = useState(false)
  const [dirty, setDirty] = useState(false)

  function markDirty() {
    setDirty(true)
    onDirtyChange?.(true)
  }

  function set(field, value) {
    setValues((previous) => ({ ...previous, [field]: value }))
    setErrors((previous) => ({ ...previous, [field]: undefined }))
    markDirty()
  }

  function setAge(field, value) {
    setValues((previous) => ({ ...previous, [field]: value }))
    setErrors((previous) => ({ ...previous, ageMonths: undefined }))
    markDirty()
  }

  function toggleRequirement(type) {
    set(
      'requirements',
      values.requirements.includes(type)
        ? values.requirements.filter((item) => item !== type)
        : [...values.requirements, type],
    )
  }

  async function handleSubmit(event) {
    event.preventDefault()
    const found = validate(values)
    setErrors(found)
    setFormError(null)
    if (Object.keys(found).length > 0) {
      setFormError('Проверете отбелязаните полета.')
      return
    }

    setSubmitting(true)
    try {
      const request = toRequest(values)
      const saved = animal ? await updateAnimal(animal.id, request) : await createAnimal(request)
      setDirty(false)
      onDirtyChange?.(false)
      onSaved(saved)
    } catch (error) {
      const { message, fields } = toFormError(error)
      setFormError(message)
      setErrors(fields)
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <form noValidate onSubmit={handleSubmit} className="flex flex-col gap-6">
      <section className={SECTION}>
        <h2 className={SECTION_TITLE}>Основни данни</h2>
        <div className="grid gap-5 sm:grid-cols-2">
          <Input
            tone="solid"
            label="Име"
            autoComplete="off"
            maxLength={NAME_MAX}
            value={values.name}
            onChange={(event) => set('name', event.target.value)}
            error={errors.name}
            className="sm:col-span-2"
          />
          <Choice
            label="Вид"
            name="species"
            options={SPECIES_CHOICES}
            value={values.species}
            onChange={(value) => set('species', value)}
            error={errors.species}
          />
          <Choice
            label="Размер"
            name="size"
            options={SIZE_CHOICES}
            value={values.size}
            onChange={(value) => set('size', value)}
            error={errors.size}
          />
          <fieldset className="sm:col-span-2">
            <legend className={LABEL}>Възраст</legend>
            <div className="grid grid-cols-2 gap-3 sm:max-w-sm">
              <Input
                tone="solid"
                label="Години"
                type="number"
                inputMode="numeric"
                min="0"
                max="30"
                value={values.years}
                onChange={(event) => setAge('years', event.target.value)}
                error={errors.ageMonths ? ' ' : undefined}
              />
              <Input
                tone="solid"
                label="Месеци"
                type="number"
                inputMode="numeric"
                min="0"
                max="11"
                value={values.months}
                onChange={(event) => setAge('months', event.target.value)}
                error={errors.ageMonths ? ' ' : undefined}
              />
            </div>
            {errors.ageMonths && (
              <p className="mt-1 px-5 text-sm font-bold text-danger">{errors.ageMonths}</p>
            )}
          </fieldset>
          <div className="sm:col-span-2">
            <TextArea
              label="Описание"
              rows={5}
              value={values.description}
              onChange={(value) => set('description', value)}
              error={errors.description}
              hint="Характер, навици, с какво се разбира. Показва се в каталога."
            />
          </div>
        </div>
      </section>

      <section className={SECTION}>
        <h2 className={SECTION_TITLE}>Медицински статус</h2>
        <div className="grid gap-5 sm:grid-cols-2">
          <Choice
            label="Ваксиниран"
            name="vaccinated"
            options={YES_NO}
            value={values.vaccinated}
            onChange={(value) => set('vaccinated', value)}
            error={errors.vaccinated}
          />
          <Choice
            label="Кастриран"
            name="neutered"
            options={YES_NO}
            value={values.neutered}
            onChange={(value) => set('neutered', value)}
            error={errors.neutered}
          />
          <div className="sm:col-span-2">
            <TextArea
              label="Здравословни бележки"
              rows={3}
              max={NOTES_MAX}
              value={values.medicalNotes}
              onChange={(value) => set('medicalNotes', value)}
              error={errors.medicalNotes}
              hint="По желание: лечение, диета, специални грижи."
            />
          </div>
        </div>
      </section>

      <section className={SECTION}>
        <h2 className="font-display text-xl font-bold">Изисквания към дома</h2>
        <p className="mt-1 mb-5 text-sm text-ink/70">
          Кандидат, който не отговаря на изискванията, не може да кандидатства за това животно.
        </p>
        <div className="flex flex-wrap gap-2">
          {Object.entries(REQUIREMENTS).map(([type, { label, icon }]) => {
            const checked = values.requirements.includes(type)
            return (
              <label
                key={type}
                className={`flex h-11 cursor-pointer items-center gap-2 rounded-pill border px-4 text-sm font-bold transition has-focus-visible:ring-2 has-focus-visible:ring-ink ${
                  checked
                    ? 'border-teal bg-teal text-white shadow-soft'
                    : 'border-teal/30 bg-white/60 text-deep hover:bg-white'
                }`}
              >
                <input
                  type="checkbox"
                  checked={checked}
                  onChange={() => toggleRequirement(type)}
                  className="sr-only"
                />
                <AnimalIcon name={checked ? 'check' : icon} className="size-4" />
                {label}
              </label>
            )
          })}
        </div>
      </section>

      <div className={`sticky bottom-3 z-10 flex flex-col gap-3 rounded-3xl p-3 ${GLASS}`}>
        <FormError message={formError} />
        <div className="flex flex-wrap items-center justify-between gap-3">
          <p className="min-w-0 flex-1 px-3 text-sm font-bold text-ink/70" role="status">
            {!animal
              ? 'Попълнете данните и създайте черновата.'
              : dirty
                ? 'Има незапазени промени.'
                : 'Всичко е запазено.'}
          </p>
          <button
            type="submit"
            disabled={submitting || (animal && !dirty)}
            className={`${CTA} h-12 w-full sm:w-auto`}
          >
            {submitting ? 'Запазване…' : animal ? 'Запази промените' : 'Създай чернова'}
          </button>
        </div>
      </div>
    </form>
  )
}
