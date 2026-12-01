import FormField from './FormField'
import Icon from './Icon'
import SectionCard from './SectionCard'

/**
 * Step 1: personal data.
 * Name and email come from the account and are locked; the rest can be edited.
 */
export default function PersonalStep({ user, form, errors, onChange }) {
  const bind = (field) => ({
    value: form[field],
    error: errors[field],
    onChange: (event) => onChange(field, event.target.value),
  })

  return (
    <div className="space-y-3">
      <SectionCard title="За вас">
        <div className="grid gap-3 md:grid-cols-2">
          <FormField label="Име и фамилия" icon="user" value={user.fullName ?? ''} locked className="md:col-span-2" />
          <FormField label="Телефон" icon="phone" type="tel" autoComplete="tel" placeholder="+359 88 123 4567" {...bind('phone')} />
          <FormField label="Имейл" icon="mail" value={user.email ?? ''} locked />
        </div>
      </SectionCard>

      <SectionCard title="Местожителство">
        <div className="grid gap-3 md:grid-cols-2">
          <FormField label="Град" icon="pin" autoComplete="address-level2" placeholder="напр. София" {...bind('city')} />
          <FormField label="Община" icon="building" placeholder="напр. Столична" {...bind('municipality')} />
          <FormField
            label="Улица и номер"
            icon="home"
            autoComplete="street-address"
            placeholder="напр. ул. Витоша 10"
            className="md:col-span-2"
            {...bind('street')}
          />
        </div>
      </SectionCard>

      <p className="flex items-center gap-3 rounded-2xl bg-peach/15 px-4 py-3 font-sans text-sm text-deep">
        <Icon name="shield" className="size-4 shrink-0 text-teal" />
        Адресът се използва само за проверка на разстоянието до приюта.
      </p>
    </div>
  )
}