/**
 * Items of the admin panel menu. Each feature adds its own screen here;
 * `roles` says who sees the item (the route itself is protected in routes.jsx).
 * Items without `to` are screens other members still build: they show as "скоро".
 */
const STAFF_AND_ADMIN = ['STAFF', 'ADMIN']
const ADMIN_ONLY = ['ADMIN']

const adminMenu = [
  {
    label: 'Животни',
    to: '/admin/animals',
    roles: STAFF_AND_ADMIN,
    hint: 'Животни: данни, медицински статус, снимки и публикуване',
  },
  {
    label: 'Заявления',
    to: '/admin/applications',
    roles: STAFF_AND_ADMIN,
    hint: 'Опашка по животно: одобряване, отказ и приключване',
  },
  {
    label: 'Разходки',
    to: '/admin/walks',
    roles: STAFF_AND_ADMIN,
    hint: 'График на разходките за деня (#128)',
  },
  {
    label: 'Карта',
    to: '/admin/map',
    roles: STAFF_AND_ADMIN,
    hint: 'Къде са осиновените животни (приблизително местоположение)',
  },
  {
    label: 'Служители',
    to: '/admin/users',
    roles: ADMIN_ONLY,
    hint: 'Служителски акаунти: добавяне, активиране и деактивиране',
  },
  {
    label: 'Настройки',
    to: '/admin/settings',
    roles: ADMIN_ONLY,
    hint: 'Разстояние до приюта; работно време и разходки (#129)',
  },
]

export default adminMenu