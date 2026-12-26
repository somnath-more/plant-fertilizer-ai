import { useNavigate } from 'react-router-dom';
import { Bell, ShoppingCart } from "lucide-react";
import { ORGANICFERT, PAGES } from "../../utils";
import { Button } from "../atoms/Button";
import FertilizerLogo from "../../assets/images/PlantFertilizerAI.svg";
import Icon from "../atoms/Icon";
import { useEffect, useState } from "react";
import ProfileCard from "../molecules/ProfileCard/ProfileCard";
import GenericModal from "../molecules/GenericModal";
import Profile from "./Profile/Profile";
import { Popover } from "@mui/material";
import { useUserStore } from '../../store/useUserStore';
import { getProfile } from "../../services/api/authService";
// import { Popover } from "@mui/material";

const Header = ({  onNavigate, cartCount, currentPage }) => {
  const navigate = useNavigate();
  const [anchorEl, setAnchorEl] = useState(null);
  const [profileOpen, setProfileOpen] = useState(false);
  const [notificationsOpen, setNotificationsOpen] = useState(false);
  const { user, login, logout } = useUserStore((state) => state);

  useEffect(() => {
    let active = true;
    if (!localStorage.getItem("token")) return () => { active = false; };

    getProfile()
      .then(({ data: profile }) => {
        if (!active) return;
        const storedUser = JSON.parse(localStorage.getItem("user") || "null") || {};
        const updatedUser = { ...storedUser, ...profile };
        login(updatedUser);
        localStorage.setItem("user", JSON.stringify(updatedUser));
      })
      .catch((profileError) => {
        if (active) console.error("Could not load the profile from the API.", profileError);
      });

    return () => { active = false; };
  }, [login]);

  const handleOpenUserProfileCard = (event) => {
    setAnchorEl(event.currentTarget);
  };

  const handleClose = () => {
    setAnchorEl(null);
  };

  const open = Boolean(anchorEl);
  const handleOpenProfile = () => {
    handleClose();
    setProfileOpen(true);
  };

  const handleProfileSaved = (profile) => {
    const updatedUser = { ...user, ...profile };
    login(updatedUser);
    localStorage.setItem("user", JSON.stringify(updatedUser));
  };

const handleSignOut = () => {
  // remove storage user and token
  localStorage.removeItem("user");
  localStorage.removeItem("token");
  logout();
  navigate("/login");

};

  // console.log("user",user);
  
  return (
    <header className="bg-white/80 backdrop-blur-xl shadow-lg sticky top-0 z-50 border-b border-gray-200">
      <div className="max-w-7xl mx-auto px-6 py-4">
        <div className="flex items-center justify-between">
          <div
            className="flex items-center gap-3 cursor-pointer group"
            onClick={() => onNavigate("home")}
          >
            <div className="w-12 h-12 bg-gradient-to-br from-green-400 to-emerald-500 rounded-xl flex items-center justify-center shadow-lg group-hover:scale-110 transition-transform duration-300">
              {/* <Leaf size={28} className="text-white" /> */}
              <Icon src={FertilizerLogo} alt="Logo" className="w-8 h-8" />
            </div>
            <div>
              <h1 className="text-2xl font-bold bg-gradient-to-r from-green-600 to-emerald-600 bg-clip-text text-transparent font-poppins">
                {ORGANICFERT}
              </h1>
              <p className="text-xs text-gray-500 font-inter">Grow Naturally</p>
            </div>
          </div>

          <nav className="hidden md:flex items-center gap-8">
            {PAGES.map((page) => (
              <button
                key={page}
                onClick={() => onNavigate(page)}
                className={`font-inter font-semibold transition-all duration-300 relative ${
                  currentPage === page
                    ? "text-green-600"
                    : "text-gray-600 hover:text-green-600"
                }`}
              >
                {page === "home"
                  ? "Products"
                  : page === "ai-diagnosis"
                    ? "AI Diagnosis"
                    : page
                        .split("-")
                        .map((w) => w.charAt(0).toUpperCase() + w.slice(1))
                        .join(" ")}
                {currentPage === page && (
                  <span className="absolute -bottom-1 left-0 right-0 h-0.5 bg-gradient-to-r from-green-500 to-emerald-500 rounded-full"></span>
                )}
              </button>
            ))}
          </nav>

          <div className="flex items-center gap-4">
            <button
              type="button"
              onClick={() => setNotificationsOpen(true)}
              aria-label="Open notifications"
              className="relative rounded-xl p-3 transition-all duration-300 hover:bg-gray-100"
            >
              <Bell
                size={24}
                className="text-gray-700 transition-colors hover:text-green-600"
              />
            </button>
            <button
              type="button"
              onClick={() => onNavigate("cart")}
              className="relative p-3 hover:bg-gray-100 rounded-xl transition-all duration-300 group"
            >
              <ShoppingCart
                size={24}
                className="text-gray-700 group-hover:text-green-600 transition-colors"
              />
              {cartCount > 0 && (
                <span className="absolute -top-1 -right-1 bg-gradient-to-r from-red-500 to-rose-500 text-white text-xs font-bold rounded-full w-6 h-6 flex items-center justify-center shadow-lg animate-bounce">
                  {cartCount}
                </span>
              )}
            </button>
            {/* simple */}
            <Button variant="secondary" onClick={handleOpenUserProfileCard}>
              <div title={user?.name} className="flex items-center gap-2">
                <img
                  src={
                    user?.photoUrl ||
                    user?.imageUrl ||
                    "https://randomuser.me/api/portraits/lego/2.jpg"
                  }
                  alt="Avatar"
                  className="h-8 w-8 rounded-full object-cover"
                />
              </div>
            </Button>

            <Popover
              open={open}
              anchorEl={anchorEl}
              onClose={handleClose}
              anchorOrigin={{
                vertical: "bottom",
                horizontal: "left",
              }}
              transformOrigin={{
                vertical: "top",
                horizontal: "left",
              }}
              PaperProps={{
                style: {
                  borderRadius: "13px",
                  overflow: "visible",
                },
              }}
            >
              <ProfileCard
                name={user?.name || "John Doe"}
                address={user?.address}
                phone={user?.phone}
                imageUrl={user?.photoUrl || user?.imageUrl || "https://randomuser.me/api/portraits/lego/2.jpg"}
                onProfileClick={handleOpenProfile}
                onAppearanceClick={() => console.log("update appearance")}
                onSignOutClick={handleSignOut}
              />
            </Popover>
            {profileOpen && (
              <Profile
                onClose={() => setProfileOpen(false)}
                onSaved={handleProfileSaved}
              />
            )}
            <GenericModal
              open={notificationsOpen}
              onClose={() => setNotificationsOpen(false)}
              title="Notifications"
              subtitle="Updates about your account and activity."
            >
              <div className="flex flex-col items-center py-8 text-center">
                <div className="mb-4 flex h-14 w-14 items-center justify-center rounded-full bg-green-50 text-green-700">
                  <Bell size={26} />
                </div>
                <p className="font-semibold text-gray-800">No notifications yet</p>
                <p className="mt-1 text-sm text-gray-500">
                  New updates will appear here.
                </p>
              </div>
            </GenericModal>
          </div>
        </div>
      </div>
    </header>
  );
};
export default Header;
