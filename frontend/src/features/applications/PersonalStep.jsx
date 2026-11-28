import Input from '../../shared/ui/Input'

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
    <div className="space-y-4">
      <div className="grid gap-4 md:grid-cols-2">
        <Input label="Име и фамилия" value={user.fullName ?? ''} disabled readOnly className="opacity-70" />
        <Input label="Имейл" value={user.email ?? ''} disabled readOnly className="opacity-70" />
      </div>

      <Input label="Телефон" type="tel" autoComplete="tel" placeholder="0888 123 456" {...bind('phone')} />

      <div className="grid gap-4 md:grid-cols-2">
        <Input label="Град" autoComplete="address-level2" {...bind('city')} />
        <Input label="Община" {...bind('municipality')} />
      </div>

      <Input label="Улица и номер" autoComplete="street-address" {...bind('street')} />

      <p className="px-5 text-sm text-deep">Адресът се използва само за проверка на разстоянието до приюта.</p>
    </div>
  )
}