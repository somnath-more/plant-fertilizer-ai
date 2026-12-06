import { Routes, Route } from "react-router-dom";

import ProtectedRoute from "./ProtectedRoute";
import PublicRoute from "./PublicRoute";
import MainLayout from "../src/layouts/MainLayout";
import HomePage from "../src/pages/HomePage";
import ShopPage from "../src/pages/ShopPage";
import CartPage from "../src/pages/CartPage";
import BlogPage from "../src/pages/BlogPage";
import BlogDetailsPage from "../src/pages/BlogDetailsPage";
import ChatbotPage from "../src/pages/ChatbotPage";
import AIDiagnosisPage from "../src/pages/AIDiagnosisPage";
import LoginPage from "../src/pages/LoginPage";
import SignupPage from "../src/pages/SignupPage";
import ForgotPassword from "../src/pages/ForgotPassword";
import VerifyOtp from "../src/pages/VerifyOtp/VerifyOtp";
import NotFound from "../src/pages/NotFound";
import ProductDetailsPage from "../src/pages/ProductDetailsPage";

export default function AppRoutes() {
  return (
    <Routes>
      {/* Protected routes with layout */}
      <Route
        element={
          <ProtectedRoute>
            <MainLayout />
          </ProtectedRoute>
        }
      >
        <Route path="/" element={<HomePage />} />
        <Route path="/home" element={<HomePage />} />
        <Route path="/shop" element={<ShopPage />} />
        <Route path="/products/:productId" element={<ProductDetailsPage />} />
        <Route path="/cart" element={<CartPage />} />
        <Route path="/blog" element={<BlogPage />} />
        <Route path="/blog/:blogId" element={<BlogDetailsPage />} />
        <Route path="/chatbot" element={<ChatbotPage />} />
        <Route path="/ai-diagnosis" element={<AIDiagnosisPage />} />
      </Route>

      {/* Public Routes */}
      <Route
        path="/login"
        element={
          <PublicRoute>
            <LoginPage />
          </PublicRoute>
        }
      />

      <Route
        path="/register"
        element={
          <PublicRoute>
            <SignupPage />
          </PublicRoute>
        }
      />

      <Route
        path="/forgot-password"
        element={
          <PublicRoute>
            <ForgotPassword />
          </PublicRoute>
        }
      />

      <Route
        path="/verify-otp"
        element={
          <PublicRoute>
            <VerifyOtp />
          </PublicRoute>
        }
      />

      <Route path="*" element={<NotFound />} />
    </Routes>
  );
}
