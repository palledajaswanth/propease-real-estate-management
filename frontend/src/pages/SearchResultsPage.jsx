import React, { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import axiosClient from '../api/axiosClient';
import { getErrorMessage } from '../api/errorHelper';
import PropertyCard from '../components/PropertyCard';

export default function SearchResultsPage() {
  const [searchParams, setSearchParams] = useSearchParams();

  const [filters, setFilters] = useState({
    city: searchParams.get('city') || '',
    locality: searchParams.get('locality') || '',
    listingType: searchParams.get('listingType') || '',
    propertyType: searchParams.get('propertyType') || '',
    bhk: searchParams.get('bhk') || '',
    minPrice: searchParams.get('minPrice') || '',
    maxPrice: searchParams.get('maxPrice') || '',
    sortBy: searchParams.get('sortBy') || 'newest',
  });

  const [results, setResults] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const runSearch = async (activeFilters) => {
    setLoading(true);
    setError('');
    try {
      const params = {};
      Object.entries(activeFilters).forEach(([key, val]) => {
        if (val !== '' && val != null) {
          params[key] = val;
        }
      });
      const res = await axiosClient.get('/api/search', { params });
      setResults(res.data || []);
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to search properties. Make sure SearchService (8084) is running.'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    const initial = {
      city: searchParams.get('city') || '',
      locality: searchParams.get('locality') || '',
      listingType: searchParams.get('listingType') || '',
      propertyType: searchParams.get('propertyType') || '',
      bhk: searchParams.get('bhk') || '',
      minPrice: searchParams.get('minPrice') || '',
      maxPrice: searchParams.get('maxPrice') || '',
      sortBy: searchParams.get('sortBy') || 'newest',
    };
    setFilters(initial);
    runSearch(initial);
  }, [searchParams]);

  const handleChange = (e) => {
    setFilters({ ...filters, [e.target.name]: e.target.value });
  };

  const handleApply = (e) => {
    e.preventDefault();
    const nextParams = {};
    Object.entries(filters).forEach(([key, val]) => {
      if (val !== '' && val != null) {
        nextParams[key] = val;
      }
    });
    setSearchParams(nextParams);
  };

  const handleReset = () => {
    const cleared = {
      city: '',
      locality: '',
      listingType: '',
      propertyType: '',
      bhk: '',
      minPrice: '',
      maxPrice: '',
      sortBy: 'newest',
    };
    setFilters(cleared);
    setSearchParams({});
  };

  return (
    <div className="container py-4">
      <h2 className="text-primary fw-bold mb-3">Search Properties</h2>

      <div className="row g-4">
        {/* Filter Sidebar */}
        <div className="col-lg-3">
          <div className="card shadow-sm border-0">
            <div className="card-body">
              <h5 className="fw-bold mb-3">Filters</h5>
              <form onSubmit={handleApply}>
                <div className="mb-2">
                  <label className="form-label small fw-semibold">City</label>
                  <input
                    type="text"
                    className="form-control form-control-sm"
                    name="city"
                    value={filters.city}
                    onChange={handleChange}
                    placeholder="e.g. Vijayawada"
                  />
                </div>

                <div className="mb-2">
                  <label className="form-label small fw-semibold">Locality</label>
                  <input
                    type="text"
                    className="form-control form-control-sm"
                    name="locality"
                    value={filters.locality}
                    onChange={handleChange}
                    placeholder="e.g. Benz Circle"
                  />
                </div>

                <div className="mb-2">
                  <label className="form-label small fw-semibold">Buy / Rent</label>
                  <select
                    className="form-select form-select-sm"
                    name="listingType"
                    value={filters.listingType}
                    onChange={handleChange}
                  >
                    <option value="">All</option>
                    <option value="BUY">Buy (Sale)</option>
                    <option value="RENT">Rent</option>
                  </select>
                </div>

                <div className="mb-2">
                  <label className="form-label small fw-semibold">Property Type</label>
                  <select
                    className="form-select form-select-sm"
                    name="propertyType"
                    value={filters.propertyType}
                    onChange={handleChange}
                  >
                    <option value="">All Types</option>
                    <option value="APARTMENT">Apartment</option>
                    <option value="HOUSE">House</option>
                    <option value="VILLA">Villa</option>
                    <option value="PLOT">Plot</option>
                  </select>
                </div>

                <div className="mb-2">
                  <label className="form-label small fw-semibold">BHK</label>
                  <select
                    className="form-select form-select-sm"
                    name="bhk"
                    value={filters.bhk}
                    onChange={handleChange}
                  >
                    <option value="">Any</option>
                    <option value="1">1 BHK</option>
                    <option value="2">2 BHK</option>
                    <option value="3">3 BHK</option>
                    <option value="4">4 BHK</option>
                  </select>
                </div>

                <div className="row g-2 mb-2">
                  <div className="col-6">
                    <label className="form-label small fw-semibold">Min Price</label>
                    <input
                      type="number"
                      className="form-control form-control-sm"
                      name="minPrice"
                      value={filters.minPrice}
                      onChange={handleChange}
                      min="0"
                      placeholder="0"
                    />
                  </div>
                  <div className="col-6">
                    <label className="form-label small fw-semibold">Max Price</label>
                    <input
                      type="number"
                      className="form-control form-control-sm"
                      name="maxPrice"
                      value={filters.maxPrice}
                      onChange={handleChange}
                      min="0"
                      placeholder="Any"
                    />
                  </div>
                </div>

                <div className="mb-3">
                  <label className="form-label small fw-semibold">Sort By</label>
                  <select
                    className="form-select form-select-sm"
                    name="sortBy"
                    value={filters.sortBy}
                    onChange={handleChange}
                  >
                    <option value="newest">Newest First</option>
                    <option value="price_asc">Price: Low to High</option>
                    <option value="price_desc">Price: High to Low</option>
                  </select>
                </div>

                <div className="d-grid gap-2">
                  <button type="submit" className="btn btn-primary btn-sm">
                    Apply Filters
                  </button>
                  <button
                    type="button"
                    className="btn btn-outline-secondary btn-sm"
                    onClick={handleReset}
                  >
                    Reset Filters
                  </button>
                </div>
              </form>
            </div>
          </div>
        </div>

        {/* Results Grid */}
        <div className="col-lg-9">
          {loading ? (
            <div className="text-center py-5">
              <div className="spinner-border text-primary" role="status"></div>
              <p className="mt-2 text-muted">Searching properties...</p>
            </div>
          ) : error ? (
            <div className="alert alert-danger">{error}</div>
          ) : results.length === 0 ? (
            <div className="alert alert-info">
              No available properties match your search filters. Try clearing or widening your filters.
            </div>
          ) : (
            <>
              <p className="text-muted mb-3">
                Showing <strong>{results.length}</strong> available propert
                {results.length === 1 ? 'y' : 'ies'}
              </p>
              <div className="row g-3">
                {results.map((prop) => (
                  <div className="col-sm-6 col-xl-4" key={prop.id}>
                    <PropertyCard property={prop} />
                  </div>
                ))}
              </div>
            </>
          )}
        </div>
      </div>
    </div>
  );
}
