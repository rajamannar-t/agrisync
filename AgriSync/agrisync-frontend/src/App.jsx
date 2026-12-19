import React from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AuthProvider } from './context/AuthContext.jsx';
import ErrorBoundary from './components/ErrorBoundary.jsx';
import ProtectedRoute from './routes/ProtectedRoute.jsx';
import PublicLayout from './layouts/PublicLayout.jsx';
import DashboardLayout from './layouts/DashboardLayout.jsx';

import HomePage from './pages/public/HomePage.jsx';
import BrowseMachineryPage from './pages/public/BrowseMachineryPage.jsx';
import MachineryDetailsPage from './pages/public/MachineryDetailsPage.jsx';
import LoginPage from './pages/public/LoginPage.jsx';
import RegisterPage from './pages/public/RegisterPage.jsx';
import { AboutPage, HowItWorksPage, ContactPage } from './pages/public/InfoPages.jsx';

import FarmerOverview from './pages/farmer/FarmerOverview.jsx';
import FindMachineryPage from './pages/farmer/FindMachineryPage.jsx';
import CheckoutPage from './pages/farmer/CheckoutPage.jsx';
import MyBookingsPage from './pages/farmer/MyBookingsPage.jsx';
import BookingDetailsPage from './pages/farmer/BookingDetailsPage.jsx';
import { NotificationsPage } from './pages/shared/NotificationsPage.jsx';
import { ProfilePage } from './pages/shared/ProfilePage.jsx';

import {
  OwnerOverview, OwnerMachineryList, MachineryFormPage,
  OwnerBookingsPage, OwnerAvailabilityPage, OwnerReviewsPage,
} from './pages/owner/OwnerPages.jsx';

import {
  AdminOverview, AdminUsersPage, AdminMachineryApprovalPage,
  AdminCategoriesPage, AdminLocationsPage, AdminComplaintsPage, AdminBookingsPage,
} from './pages/admin/AdminPages.jsx';

const FARMER_NAV = [
  { to: '/farmer', label: 'Overview', end: true },
  { to: '/farmer/find', label: 'Find Machinery' },
  { to: '/farmer/recommendations', label: 'Recommendations' },
  { to: '/farmer/comparison', label: 'Comparison' },
  { to: '/farmer/map', label: 'Map & Route' },
  { to: '/farmer/checkout', label: 'Checkout' },
  { to: '/farmer/bookings', label: 'My Bookings' },
  { to: '/farmer/notifications', label: 'Notifications' },
  { to: '/farmer/profile', label: 'Profile' },
];

const OWNER_NAV = [
  { to: '/owner', label: 'Overview', end: true },
  { to: '/owner/machinery', label: 'My Machinery' },
  { to: '/owner/machinery/new', label: 'Add Machinery' },
  { to: '/owner/availability', label: 'Availability Calendar' },
  { to: '/owner/requests', label: 'Booking Requests' },
  { to: '/owner/active', label: 'Active Rentals' },
  { to: '/owner/completed', label: 'Completed Rentals' },
  { to: '/owner/earnings', label: 'Earnings' },
  { to: '/owner/reviews', label: 'Reviews' },
  { to: '/owner/profile', label: 'Profile' },
];

const ADMIN_NAV = [
  { to: '/admin', label: 'Overview', end: true },
  { to: '/admin/farmers', label: 'Farmers' },
  { to: '/admin/owners', label: 'Owners' },
  { to: '/admin/owner-verification', label: 'Owner Verification' },
  { to: '/admin/machinery-approval', label: 'Machinery Approval' },
  { to: '/admin/bookings', label: 'Bookings' },
  { to: '/admin/categories', label: 'Categories' },
  { to: '/admin/locations', label: 'Locations' },
  { to: '/admin/complaints', label: 'Complaints' },
  { to: '/admin/analytics', label: 'Analytics' },
];

export default function App() {
  return (
    <ErrorBoundary>
      <AuthProvider>
        <BrowserRouter>
          <Routes>
            <Route element={<PublicLayout />}>
              <Route path="/" element={<HomePage />} />
              <Route path="/about" element={<AboutPage />} />
              <Route path="/browse" element={<BrowseMachineryPage />} />
              <Route path="/machinery/:id" element={<MachineryDetailsPage />} />
              <Route path="/how-it-works" element={<HowItWorksPage />} />
              <Route path="/contact" element={<ContactPage />} />
              <Route path="/login" element={<LoginPage />} />
              <Route path="/register/farmer" element={<RegisterPage role="FARMER" />} />
              <Route path="/register/owner" element={<RegisterPage role="OWNER" />} />
            </Route>

            <Route path="/farmer" element={<ProtectedRoute allowedRoles={['FARMER']}><DashboardLayout title="Farmer Workspace" navItems={FARMER_NAV} /></ProtectedRoute>}>
              <Route index element={<FarmerOverview />} />
              <Route path="find" element={<FindMachineryPage initialTab="recommendations" />} />
              <Route path="recommendations" element={<FindMachineryPage initialTab="recommendations" />} />
              <Route path="comparison" element={<FindMachineryPage initialTab="comparison" />} />
              <Route path="map" element={<FindMachineryPage initialTab="map" />} />
              <Route path="checkout" element={<CheckoutPage />} />
              <Route path="bookings" element={<MyBookingsPage />} />
              <Route path="bookings/:id" element={<BookingDetailsPage />} />
              <Route path="notifications" element={<NotificationsPage />} />
              <Route path="profile" element={<ProfilePage />} />
            </Route>

            <Route path="/owner" element={<ProtectedRoute allowedRoles={['OWNER']}><DashboardLayout title="Owner Workspace" navItems={OWNER_NAV} /></ProtectedRoute>}>
              <Route index element={<OwnerOverview />} />
              <Route path="machinery" element={<OwnerMachineryList />} />
              <Route path="machinery/new" element={<MachineryFormPage />} />
              <Route path="machinery/:id/edit" element={<MachineryFormPage />} />
              <Route path="availability" element={<OwnerAvailabilityPage />} />
              <Route path="requests" element={<OwnerBookingsPage mode="requests" />} />
              <Route path="active" element={<OwnerBookingsPage mode="active" />} />
              <Route path="completed" element={<OwnerBookingsPage mode="completed" />} />
              <Route path="earnings" element={<OwnerOverview />} />
              <Route path="reviews" element={<OwnerReviewsPage />} />
              <Route path="profile" element={<ProfilePage />} />
            </Route>

            <Route path="/admin" element={<ProtectedRoute allowedRoles={['ADMIN']}><DashboardLayout title="Admin Console" navItems={ADMIN_NAV} /></ProtectedRoute>}>
              <Route index element={<AdminOverview />} />
              <Route path="farmers" element={<AdminUsersPage roleFilter="FARMER" title="Farmers" />} />
              <Route path="owners" element={<AdminUsersPage roleFilter="OWNER" title="Machinery Owners" />} />
              <Route path="owner-verification" element={<AdminUsersPage roleFilter="OWNER" title="Owner Verification" />} />
              <Route path="machinery-approval" element={<AdminMachineryApprovalPage />} />
              <Route path="bookings" element={<AdminBookingsPage />} />
              <Route path="categories" element={<AdminCategoriesPage />} />
              <Route path="locations" element={<AdminLocationsPage />} />
              <Route path="complaints" element={<AdminComplaintsPage />} />
              <Route path="analytics" element={<AdminOverview />} />
            </Route>

            <Route path="*" element={<Navigate to="/" replace />} />
          </Routes>
        </BrowserRouter>
      </AuthProvider>
    </ErrorBoundary>
  );
}
