import { Outlet, useLocation, useNavigate } from "react-router-dom";
import Header from "../components/organisms/Header";
import { useCartStore } from "../store/useCartStore";
import { useUserStore } from "../store/useUserStore";

export default function MainLayout() {
  const navigate = useNavigate();
  const { pathname } = useLocation();
  const currentPage = pathname.split("/").filter(Boolean)[0] || "home";
  const cartCount = useCartStore((state) => state.cart.length);

  const handleNavigate = (page) => {
    navigate(page === "home" ? "/" : `/${page}`);
  };

  return (
    <div className="min-h-screen flex flex-col">
      <Header
        currentPage={currentPage}
        cartCount={cartCount}
        onNavigate={handleNavigate}
      />

      {/* Render child pages here */}
      <main className="flex-grow">
        <Outlet />
      </main>
    </div>
  );
}
