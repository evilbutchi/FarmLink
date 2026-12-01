import { Navigate, Route, Routes } from 'react-router-dom'
import { ROLE_HOME, useAuth } from './AuthContext'
import Layout from './components/Layout'
import ProtectedRoute from './components/ProtectedRoute'
import Login from './pages/Login'
import Register from './pages/Register'
import ProfileDashboard from './pages/ProfileDashboard'
import Profile from './pages/Profile'
import ForgotPassword from './pages/ForgotPassword'
import ResetPassword from './pages/ResetPassword'
import MyListings from './pages/MyListings'
import FarmerOrders from './pages/FarmerOrders'
import Sales from './pages/Sales'
import Browse from './pages/Browse'
import Cart from './pages/Cart'
import MyOrders from './pages/MyOrders'

function Home() {
  const { user, loading } = useAuth()
  if (loading) return <div className="center-screen">Loading…</div>
  return <Navigate to={user ? ROLE_HOME[user.role] : '/login'} replace />
}

export default function App() {
  return (
    <Routes>
      <Route path="/" element={<Home />} />
      <Route path="/login" element={<Login />} />
      <Route path="/register" element={<Register />} />
      <Route path="/forgot-password" element={<ForgotPassword />} />
      <Route path="/reset-password" element={<ResetPassword />} />

      {/* Authenticated area: every child route is role-restricted. */}
      <Route
        element={
          <ProtectedRoute>
            <Layout />
          </ProtectedRoute>
        }
      >
        <Route
          path="/farmer"
          element={
            <ProtectedRoute roles={['FARMER']}>
              <ProfileDashboard role="FARMER" />
            </ProtectedRoute>
          }
        />
        <Route
          path="/buyer"
          element={
            <ProtectedRoute roles={['BUYER']}>
              <ProfileDashboard role="BUYER" />
            </ProtectedRoute>
          }
        />
        <Route
          path="/farmer/listings"
          element={
            <ProtectedRoute roles={['FARMER']}>
              <MyListings />
            </ProtectedRoute>
          }
        />
        <Route
          path="/farmer/orders"
          element={
            <ProtectedRoute roles={['FARMER']}>
              <FarmerOrders />
            </ProtectedRoute>
          }
        />
        <Route
          path="/farmer/sales"
          element={
            <ProtectedRoute roles={['FARMER']}>
              <Sales />
            </ProtectedRoute>
          }
        />
        <Route
          path="/buyer/browse"
          element={
            <ProtectedRoute roles={['BUYER']}>
              <Browse />
            </ProtectedRoute>
          }
        />
        <Route
          path="/buyer/cart"
          element={
            <ProtectedRoute roles={['BUYER']}>
              <Cart />
            </ProtectedRoute>
          }
        />
        <Route
          path="/buyer/orders"
          element={
            <ProtectedRoute roles={['BUYER']}>
              <MyOrders />
            </ProtectedRoute>
          }
        />
        <Route
          path="/profile"
          element={
            <ProtectedRoute roles={['FARMER', 'BUYER']}>
              <Profile />
            </ProtectedRoute>
          }
        />
      </Route>

      <Route path="*" element={<Home />} />
    </Routes>
  )
}
