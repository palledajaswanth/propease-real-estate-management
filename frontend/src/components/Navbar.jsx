import React from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';

export default function Navbar() {
  const { user, isAuthenticated, logout } = useAuth();
  const navigate = useNavigate();

  const handleLogout = () => {
    logout();
    navigate('/login');
  };

  return (
    <nav className="navbar navbar-expand-lg navbar-dark bg-primary shadow-sm">
      <div className="container">
        <Link className="navbar-brand fw-bold" to="/">
          PropEase
        </Link>
        <button
          className="navbar-toggler"
          type="button"
          data-bs-toggle="collapse"
          data-bs-target="#mainNavbar"
          aria-controls="mainNavbar"
          aria-expanded="false"
          aria-label="Toggle navigation"
        >
          <span className="navbar-toggler-icon"></span>
        </button>

        <div className="collapse navbar-collapse" id="mainNavbar">
          <ul className="navbar-nav me-auto mb-2 mb-lg-0">
            <li className="nav-item">
              <Link className="nav-link" to="/">
                Home
              </Link>
            </li>
            <li className="nav-item">
              <Link className="nav-link" to="/search">
                Search
              </Link>
            </li>
            {isAuthenticated && user.role === 'CUSTOMER' && (
              <>
                <li className="nav-item">
                  <Link className="nav-link" to="/customer/dashboard">
                    My Dashboard
                  </Link>
                </li>
                <li className="nav-item">
                  <Link className="nav-link" to="/customer/dashboard?tab=notifications">
                    Notifications
                  </Link>
                </li>
              </>
            )}
            {isAuthenticated && (user.role === 'AGENT' || user.role === 'OWNER') && (
              <>
                <li className="nav-item">
                  <Link className="nav-link" to="/lister/dashboard">
                    My Dashboard
                  </Link>
                </li>
                <li className="nav-item">
                  <Link className="nav-link" to="/lister/dashboard?tab=notifications">
                    Notifications
                  </Link>
                </li>
              </>
            )}
            {isAuthenticated && user.role === 'ADMIN' && (
              <li className="nav-item">
                <Link className="nav-link" to="/admin/dashboard">
                  Admin Dashboard
                </Link>
              </li>
            )}
          </ul>

          <ul className="navbar-nav ms-auto mb-2 mb-lg-0 align-items-lg-center">
            {!isAuthenticated ? (
              <>
                <li className="nav-item">
                  <Link className="nav-link" to="/login">
                    Login
                  </Link>
                </li>
                <li className="nav-item">
                  <Link className="btn btn-light btn-sm ms-lg-2 mt-2 mt-lg-0" to="/register">
                    Register
                  </Link>
                </li>
              </>
            ) : (
              <>
                <li className="nav-item">
                  <span className="navbar-text text-white me-3 small">
                    {user.fullName} <span className="badge bg-light text-primary">{user.role}</span>
                  </span>
                </li>
                <li className="nav-item">
                  <Link className="nav-link" to="/profile">
                    Profile
                  </Link>
                </li>
                <li className="nav-item">
                  <button
                    className="btn btn-outline-light btn-sm ms-lg-2 mt-2 mt-lg-0"
                    onClick={handleLogout}
                  >
                    Logout
                  </button>
                </li>
              </>
            )}
          </ul>
        </div>
      </div>
    </nav>
  );
}
