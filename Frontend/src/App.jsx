import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import AuthProvider from './context/AuthProvider'
import RequireAuth from './components/routing/RequireAuth'
import AppLayout from './components/layout/AppLayout'
import LoginPage from './pages/LoginPage'
import HomePage from './pages/HomePage'
import NewRoomPage from './pages/NewRoomPage'
import ProfilePage from './pages/ProfilePage'
import OnboardingPage from './pages/OnboardingPage'
import RoomPage from './pages/RoomPage'
import SettingsPage from './pages/SettingsPage'
import FindPeoplePage from './pages/FindPeoplePage'
import HistoryPage from './pages/HistoryPage'
import RoomRecordPage from './pages/RoomRecordPage'
import AdminRoomsPage from './pages/AdminRoomsPage'

function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <Routes>
          <Route path="/login" element={<LoginPage />} />

          <Route element={<RequireAuth />}>
            <Route path="dovrsi-profil" element={<OnboardingPage />} />

            <Route element={<AppLayout />}>
              <Route index element={<HomePage />} />
              <Route path="profil" element={<ProfilePage />} />
              <Route path="postavke" element={<SettingsPage />} />
              <Route path="ljudi" element={<FindPeoplePage />} />
              <Route path="povijest" element={<HistoryPage />} />
              <Route path="povijest/:roomId" element={<RoomRecordPage />} />
              <Route path="sobe/nova" element={<NewRoomPage />} />
              <Route path="sobe/:roomId" element={<RoomPage />} />
              <Route path="admin/sobe" element={<AdminRoomsPage />} />
            </Route>
          </Route>

          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </AuthProvider>
    </BrowserRouter>
  )
}

export default App
