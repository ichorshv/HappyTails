import GeoSettingsForm from './GeoSettingsForm'
import WalkSettingsForm from './WalkSettingsForm'

/**
 * Settings of the admin panel (admin only): the distance rule and the walks.
 */
export default function SettingsPage() {
    return (
        <section className="font-sans">
            <h1 className="font-display text-3xl font-bold sm:text-4xl">Настройки</h1>
            <p className="mt-1 mb-6 text-ink/70">Правила и настройки на приюта.</p>

            <div className="flex flex-col gap-6">
                <GeoSettingsForm />

                <WalkSettingsForm />
            </div>
        </section>
    )
}