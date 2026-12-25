import React, { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import axiosClient from '../api/axiosClient';
import { useAuth } from '../context/AuthContext';
import { getErrorMessage } from '../api/errorHelper';
import PropertyCard from '../components/PropertyCard';

export default function HomePage() {
  const { isAuthenticated, user } = useAuth();
  const navigate = useNavigate();

  const [properties, setProperties] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const [searchForm, setSearchForm] = useState({
    city: 'Vijayawada',
    locality: '',
    listingType: '',
    propertyType: '',
    bhk: '',
  });

  useEffect(() => {
    const loadFeatured = async () => {
      setLoading(true);
      setError('');
      try {
        const res = await axiosClient.get('/api/properties/featured');
        setProperties(res.data || []);
      } catch (err) {
        setError(getErrorMessage(err, 'Could not load properties.'));
      } finally {
        setLoading(false);
      }
    };
    loadFeatured();
  }, []);

  const handleSearchChange = (e) => {
    setSearchForm({ ...searchForm, [e.target.name]: e.target.value });
  };

  const handleSearchSubmit = (e) => {
    e.preventDefault();
    const params = new URLSearchParams();
    Object.entries(searchForm).forEach(([key, val]) => {
      if (val !== '' && val != null) {
        params.append(key, val);
      }
    });
    navigate(`/search?${params.toString()}`);
  };

  return (
    <div className="container py-4">
      <div className="hero-banner p-4 p-md-5 mb-4 shadow-sm">
        <div className="row">
          <div className="col-lg-10">
            <h1 className="display-6 fw-bold mb-2">
              Find Your Next Home to Buy or Rent
            </h1>
            <p className="lead mb-4">
              Search verified apartments, houses, villas, and plots across Vijayawada and beyond.
            </p>
          </div>
        </div>

        {/* Home Page Quick Search Bar */}
        <form onSubmit={handleSearchSubmit} className="bg-white text-dark p-3 rounded shadow-sm">
          <div className="row g-2 align-items-end">
            <div className="col-md-3">
              <label className="form-label small fw-semibold mb-1">City</label>
              <input
                type="text"
                className="form-control"
                name="city"
                value={searchForm.city}
                onChange={handleSearchChange}
                placeholder="City (e.g. Vijayawada)"
              />
            </div>
            <div className="col-md-3">
              <label className="form-label small fw-semibold mb-1">Locality</label>
              <input
                type="text"
                className="form-control"
                name="locality"
                value={searchForm.locality}
                onChange={handleSearchChange}
                placeholder="Benz Circle, Patamata..."
              />
            </div>
            <div className="col-6 col-md-2">
              <label className="form-label small fw-semibold mb-1">Buy / Rent</label>
              <select
                className="form-select"
                name="listingType"
                value={searchForm.listingType}
                onChange={handleSearchChange}
              >
                <option value="">Buy or Rent</option>
                <option value="BUY">Buy</option>
                <option value="RENT">Rent</option>
              </select>
            </div>
            <div className="col-6 col-md-2">
              <label className="form-label small fw-semibold mb-1">Type</label>
              <select
                className="form-select"
                name="propertyType"
                value={searchForm.propertyType}
                onChange={handleSearchChange}
              >
                <option value="">All Types</option>
                <option value="APARTMENT">Apartment</option>
                <option value="HOUSE">House</option>
                <option value="VILLA">Villa</option>
                <option value="PLOT">Plot</option>
              </select>
            </div>
            <div className="col-6 col-md-1">
              <label className="form-label small fw-semibold mb-1">BHK</label>
              <select
                className="form-select"
                name="bhk"
                value={searchForm.bhk}
                onChange={handleSearchChange}
              >
                <option value="">Any</option>
                <option value="1">1</option>
                <option value="2">2</option>
                <option value="3">3</option>
                <option value="4">4</option>
              </select>
            </div>
            <div className="col-6 col-md-1 d-grid">
              <button type="submit" className="btn btn-primary fw-semibold">
                Search
              </button>
            </div>
          </div>
        </form>

        <div className="mt-3 d-flex flex-wrap gap-2 align-items-center">
          {!isAuthenticated ? (
            <>
              <Link to="/register" className="btn btn-light btn-sm text-primary fw-semibold">
                Create Account
              </Link>
              <Link to="/login" className="btn btn-outline-light btn-sm">
                Sign In
              </Link>
            </>
          ) : (
            <>
              <span className="small me-2">
                Signed in as <strong>{user.fullName}</strong> ({user.role})
              </span>
              {user.role === 'CUSTOMER' && (
                <Link to="/customer/dashboard" className="btn btn-light btn-sm text-primary fw-semibold">
                  Go to My Dashboard
                </Link>
              )}
              {(user.role === 'AGENT' || user.role === 'OWNER') && (
                <Link to="/lister/dashboard" className="btn btn-light btn-sm text-primary fw-semibold">
                  Manage My Listings
                </Link>
              )}
              {user.role === 'ADMIN' && (
                <Link to="/admin/dashboard" className="btn btn-light btn-sm text-primary fw-semibold">
                  Open Admin Dashboard
                </Link>
              )}
            </>
          )}
        </div>
      </div>

      <div className="d-flex justify-content-between align-items-center mb-3">
        <h4 className="fw-bold mb-0">Available Properties</h4>
        <Link to="/search" className="btn btn-outline-primary btn-sm">
          Advanced Search
        </Link>
      </div>

      {loading ? (
        <div className="text-center py-5">
          <div className="spinner-border text-primary" role="status"></div>
          <p className="mt-2 text-muted">Loading properties...</p>
        </div>
      ) : error ? (
        <div className="alert alert-danger">{error}</div>
      ) : properties.length === 0 ? (
        <div className="alert alert-info">No available properties found right now.</div>
      ) : (
        <div className="row g-4">
          {properties.map((prop) => (
            <div className="col-sm-6 col-lg-4" key={prop.id}>
              <PropertyCard property={prop} />
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
