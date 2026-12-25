import { Navigate, Route, Routes } from 'react-router-dom'
import { useAuth } from './auth/AuthProvider'
import Layout from './components/Layout'
import { Loader } from './components/ui'
import HomePage from './pages/HomePage'
import InterviewsPage from './pages/InterviewsPage'
import LoginPage from './pages/LoginPage'
import MyApplicationsPage from './pages/MyApplicationsPage'
import OfferDetailsPage from './pages/OfferDetailsPage'
import ProfilePage from './pages/ProfilePage'
import RecommendationsPage from './pages/RecommendationsPage'
import RecruiterPage from './pages/RecruiterPage'
import SavedPage from './pages/SavedPage'

export default function App() {
  const { user, ready, isStudent, isRecruiter } = useAuth()
  if (!ready) return <Loader />
  if (!user) return <LoginPage />

  const home = isStudent ? <HomePage /> : <Navigate to={isRecruiter ? '/recruiter' : '/profile'} replace />
  return (
    <Routes>
      <Route element={<Layout />}>
        <Route index element={home} />
        <Route path="offers/:id" element={<OfferDetailsPage />} />
        {isStudent && <Route path="applications" element={<MyApplicationsPage />} />}
        {isStudent && <Route path="saved" element={<SavedPage />} />}
        {isStudent && <Route path="recommendations" element={<RecommendationsPage />} />}
        {isRecruiter && <Route path="recruiter" element={<RecruiterPage />} />}
        {(isStudent || isRecruiter) && <Route path="interviews" element={<InterviewsPage />} />}
        <Route path="profile" element={<ProfilePage />} />
        <Route path="*" element={<Navigate to="/" replace />} />
      </Route>
    </Routes>
  )
}
