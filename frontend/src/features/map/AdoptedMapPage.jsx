import { useEffect, useState } from 'react'
import L from 'leaflet'
import 'leaflet/dist/leaflet.css'
import markerIcon from 'leaflet/dist/images/marker-icon.png'
import markerIcon2x from 'leaflet/dist/images/marker-icon-2x.png'
import markerShadow from 'leaflet/dist/images/marker-shadow.png'
import { MapContainer, Marker, Popup, TileLayer } from 'react-leaflet'
import apiClient, { toFormError } from '../../shared/apiClient'
import FormError from '../auth/FormError'
import { GLASS } from '../admin/styles'

// Leaflet looks for its marker images by a path that the bundler changes, so we give them.
const MARKER = L.icon({
    iconUrl: markerIcon,
    iconRetinaUrl: markerIcon2x,
    shadowUrl: markerShadow,
    iconSize: [25, 41],
    iconAnchor: [12, 41],
    popupAnchor: [1, -34],
    shadowSize: [41, 41],
})

const BULGARIA_CENTER = [42.7, 25.2]

// The places are approximate (about 1 km), so the map cannot be zoomed to single streets.
const MAX_ZOOM = 13

/** Where the map looks at the start: all the markers, one marker closely, or the whole country. */
function startView(points) {
    if (points.length === 0) return { center: BULGARIA_CENTER, zoom: 7 }
    if (points.length === 1) return { center: [points[0].lat, points[0].lon], zoom: 11 }
    return {
        bounds: points.map((point) => [point.lat, point.lon]),
        boundsOptions: { padding: [40, 40] },
    }
}

/**
 * Map of the adopted animals (STAFF and ADMIN). The places are approximate (rounded to about
 * 1 km on the server), so the exact address of an adopter is never shown.
 */
export default function AdoptedMapPage() {
    const [points, setPoints] = useState(null)
    const [error, setError] = useState(null)

    useEffect(() => {
        let cancelled = false
        apiClient
            .get('/admin/adopted-map')
            .then((response) => {
                if (!cancelled) {
                    setPoints(Array.isArray(response.data) ? response.data : [])
                    setError(null)
                }
            })
            .catch((err) => {
                if (!cancelled) setError(toFormError(err).message)
            })
        return () => {
            cancelled = true
        }
    }, [])

    return (
        <section className="font-sans">
            <h1 className="font-display text-3xl font-bold sm:text-4xl">Карта</h1>
            <p className="mt-1 text-ink/70">
                Къде са осиновените животни. Местоположението е приблизително (до около 1 km), не
                е точният адрес.
            </p>

            {error && (
                <div className="mt-6">
                    <FormError message={error} />
                </div>
            )}

            {points === null && !error && <p className="mt-10 text-ink/70">Зареждане…</p>}

            {points && points.length === 0 && (
                <div className={`mt-6 rounded-3xl px-5 py-12 text-center ${GLASS}`}>
                    <p className="font-bold">Още няма осиновени животни на картата.</p>
                    <p className="mt-1 text-sm text-ink/60">
                        Животно се появява тук, когато заявлението му е приключено.
                    </p>
                </div>
            )}

            {points && points.length > 0 && (
                <>
                    <p className="mt-4 text-sm text-ink/60">Осиновени животни: {points.length}</p>
                    <div
                        className={`isolate mt-2 h-[60vh] min-h-80 overflow-hidden rounded-3xl ${GLASS}`}
                    >
                        <MapContainer
                            {...startView(points)}
                            maxZoom={MAX_ZOOM}
                            className="h-full w-full"
                        >
                            <TileLayer
                                attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
                                url="https://tile.openstreetmap.org/{z}/{x}/{y}.png"
                                maxZoom={MAX_ZOOM}
                            />
                            {points.map((point) => (
                                <Marker
                                    key={point.animalId}
                                    position={[point.lat, point.lon]}
                                    icon={MARKER}
                                >
                                    <Popup>{point.animalName}</Popup>
                                </Marker>
                            ))}
                        </MapContainer>
                    </div>
                </>
            )}
        </section>
    )
}