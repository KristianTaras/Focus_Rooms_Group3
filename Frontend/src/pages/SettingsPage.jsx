import { useAuth } from '../context/authContext'
import AvatarUpload from '../components/settings/AvatarUpload'
import VisibilityToggle from '../components/settings/VisibilityToggle'
import PasswordForm from '../components/settings/PasswordForm'
import AccountSection from '../components/account/AccountSection'
import '../components/account/Account.css'
import '../components/settings/Settings.css'

function SettingsPage() {
  const { user } = useAuth()

  return (
    <>
      <h1 className="page-title">Postavke</h1>
      <div className="card settings-card">
        <AvatarUpload userId={user.id} username={user.username} />
        <VisibilityToggle userId={user.id} />
        <PasswordForm userId={user.id} />
        <AccountSection userId={user.id} />
      </div>
    </>
  )
}

export default SettingsPage
