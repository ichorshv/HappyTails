/**
 * Items of the admin panel menu, in groups. Each feature adds its own screen here;
 * `roles` says who sees the item (the route itself is protected in routes.jsx),
 * `badge` names the counter from useAdminSummary shown next to it.
 * Items without `to` are screens other members still build: they show dimmed.
 */
const STAFF_AND_ADMIN = ['STAFF', 'ADMIN']
const ADMIN_ONLY = ['ADMIN']

const WORK = 'Работа'
const SHELTER = 'Приют'

const adminMenu = [
  {
    label: 'Начало',
    to: '/admin',
    end: true,
    group: WORK,
    roles: STAFF_AND_ADMIN,
    hint: 'Какво чака действие днес',
  },
  {
    label: 'Животни',
    to: '/admin/animals',
    group: WORK,
    roles: STAFF_AND_ADMIN,
    badge: 'drafts',
    badgeLabel: 'чернови',
    badgeText: (count) => (count === 1 ? '1 чернова' : `${count} чернови`),
    hint: 'Животни: данни, медицински статус, снимки и публикуване',
  },
  {
    label: 'Заявления',
    to: '/admin/applications',
    group: WORK,
    roles: STAFF_AND_ADMIN,
    badge: 'needsAction',
    badgeLabel: 'чакат решение',
    hint: 'Опашка по животно: одобряване, отказ и предаване',
  },
  {
    label: 'Разходки',
    to: '/admin/walks',
    group: WORK,
    roles: STAFF_AND_ADMIN,
    badge: 'walksToday',
    badgeLabel: 'разходки днес',
    badgeText: (count) => `${count} днес`,
    hint: 'График на разходките за деня (#128)',
  },
  {
    label: 'Карта',
    to: '/admin/map',
    group: SHELTER,
    roles: STAFF_AND_ADMIN,
    hint: 'Къде са осиновените животни (приблизително местоположение)',
  },
  {
    label: 'Служители',
    to: '/admin/users',
    group: SHELTER,
    roles: ADMIN_ONLY,
    hint: 'Служителски акаунти: добавяне, активиране и деактивиране',
  },
  {
    label: 'Настройки',
    to: '/admin/settings',
    group: SHELTER,
    roles: ADMIN_ONLY,
    hint: 'Разстояние до приюта; работно време и разходки (#129)',
  },
]

export default adminMenu
