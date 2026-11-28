/**
 * Items of the admin panel menu. Each feature adds its own screens here;
 * `roles` says who sees the item (the route itself is protected in routes.jsx).
 */
const adminMenu = [{ label: 'Служители', to: '/admin/users', roles: ['ADMIN'] }]

export default adminMenu
