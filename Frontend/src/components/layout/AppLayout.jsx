import { NavLink, Outlet } from 'react-router-dom'
import { useAuth } from '../../context/authContext'
import Sidebar from './Sidebar'
import './AppLayout.css'

const NAV_ITEMS = [
  { to: '/', label: 'Početna', end: true },
  { to: '/sobe/nova', label: 'Nova soba' },
  { to: '/ljudi', label: 'Pronađi ljude' },
  { to: '/povijest', label: 'Povijest' },
  { to: '/profil', label: 'Moj profil' },
  { to: '/postavke', label: 'Postavke' },
]

function AppLayout() {
  const { user } = useAuth()
  const navItems = user?.role === 'ADMIN'
    ? [...NAV_ITEMS, { to: '/admin/sobe', label: 'Sve sobe' }]
    : NAV_ITEMS

  return (
    <div className="app-layout">
      <header className="app-topbar">
        <span className="app-topbar__brand">Focus Rooms</span>
        <nav className="app-topbar__nav">
          {navItems.map((item) => (
            <NavLink key={item.to} to={item.to} end={item.end}
              className={({ isActive }) => `app-topbar__link${isActive ? ' is-active' : ''}`}>
              {item.label}
            </NavLink>
          ))}
        </nav>
      </header>

      <main className="app-content">
        <Outlet />
      </main>

      <Sidebar />
    </div>
  )
}

export default AppLayout
