import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import axiosClient from '../api/axiosClient';
import { getErrorMessage } from '../api/errorHelper';
import { formatPrice, getStatusBadgeClass } from '../api/formatters';
import { useAuth } from '../context/AuthContext';

export default function AdminDashboardPage() {
  const { user: currentUser } = useAuth();
  const [activeTab, setActiveTab] = useState('overview');

  const [userStats, setUserStats] = useState({});
  const [propertyStats, setPropertyStats] = useState({});
  const [enquiryStats, setEnquiryStats] = useState({});
  const [visitStats, setVisitStats] = useState({});

  const [users, setUsers] = useState([]);
  const [properties, setProperties] = useState([]);

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const loadDashboardData = async () => {
    setLoading(true);
    setError('');
    try {
      const [uStatsRes, pStatsRes, eStatsRes, vStatsRes, usersRes, propsRes] =
        await Promise.all([
          axiosClient.get('/api/users/admin/stats'),
          axiosClient.get('/api/properties/admin/stats'),
          axiosClient.get('/api/enquiries/admin/stats'),
          axiosClient.get('/api/visits/admin/stats'),
          axiosClient.get('/api/users/admin/all'),
          axiosClient.get('/api/properties/admin/all'),
        ]);

      setUserStats(uStatsRes.data || {});
      setPropertyStats(pStatsRes.data || {});
      setEnquiryStats(eStatsRes.data || {});
      setVisitStats(vStatsRes.data || {});
      setUsers(usersRes.data || []);
      setProperties(propsRes.data || []);
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to load admin dashboard data.'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadDashboardData();
  }, []);

  const handleToggleUserStatus = async (targetUser) => {
    const nextEnabled = !targetUser.enabled;
    const actionLabel = nextEnabled ? 'enable' : 'disable';
    if (!window.confirm(`Are you sure you want to ${actionLabel} ${targetUser.email}?`)) {
      return;
    }

    setError('');
    setSuccess('');
    try {
      await axiosClient.put(`/api/users/admin/${targetUser.id}/status`, {
        enabled: nextEnabled,
      });
      setSuccess(`User ${targetUser.email} is now ${nextEnabled ? 'enabled' : 'disabled'}.`);
      await loadDashboardData();
    } catch (err) {
      setError(getErrorMessage(err, 'Could not update user status.'));
    }
  };

  const handleRemoveListing = async (prop) => {
    if (!window.confirm(`Remove listing "${prop.title}"? This cannot be undone.`)) {
      return;
    }

    setError('');
    setSuccess('');
    try {
      await axiosClient.delete(`/api/properties/${prop.id}`);
      setSuccess(`Listing "${prop.title}" removed.`);
      await loadDashboardData();
    } catch (err) {
      setError(getErrorMessage(err, 'Could not remove property listing.'));
    }
  };

  return (
    <div className="container py-4">
      <div className="d-flex flex-wrap justify-content-between align-items-center mb-3 gap-2">
        <div>
          <h2 className="text-primary fw-bold mb-0">Admin Dashboard</h2>
          <p className="text-muted small mb-0">
            Platform statistics, user access control, and property moderation.
          </p>
        </div>
        <button className="btn btn-outline-primary btn-sm" onClick={loadDashboardData}>
          Refresh Data
        </button>
      </div>

      <ul className="nav nav-tabs mb-4">
        <li className="nav-item">
          <button
            className={`nav-link ${activeTab === 'overview' ? 'active fw-semibold' : ''}`}
            onClick={() => setActiveTab('overview')}
          >
            Overview & Stats
          </button>
        </li>
        <li className="nav-item">
          <button
            className={`nav-link ${activeTab === 'users' ? 'active fw-semibold' : ''}`}
            onClick={() => setActiveTab('users')}
          >
            Manage Users ({users.length})
          </button>
        </li>
        <li className="nav-item">
          <button
            className={`nav-link ${activeTab === 'listings' ? 'active fw-semibold' : ''}`}
            onClick={() => setActiveTab('listings')}
          >
            Manage Listings ({properties.length})
          </button>
        </li>
      </ul>

      {error && <div className="alert alert-danger">{error}</div>}
      {success && <div className="alert alert-success">{success}</div>}

      {loading ? (
        <div className="text-center py-5">
          <div className="spinner-border text-primary" role="status"></div>
          <p className="mt-2 text-muted">Loading admin statistics...</p>
        </div>
      ) : (
        <>
          {activeTab === 'overview' && (
            <div className="row g-4">
              {/* Users by Role */}
              <div className="col-md-6">
                <div className="card shadow-sm border-0 h-100">
                  <div className="card-body">
                    <div className="d-flex justify-content-between align-items-center mb-3">
                      <h5 className="fw-bold text-primary mb-0">Users by Role</h5>
                      <span className="badge bg-primary fs-6">
                        Total: {userStats.total ?? 0}
                      </span>
                    </div>
                    <div className="row g-2 text-center">
                      <div className="col-6 col-sm-3">
                        <div className="p-3 bg-light rounded">
                          <div className="text-muted small">Customers</div>
                          <div className="fs-4 fw-bold">{userStats.CUSTOMER ?? 0}</div>
                        </div>
                      </div>
                      <div className="col-6 col-sm-3">
                        <div className="p-3 bg-light rounded">
                          <div className="text-muted small">Agents</div>
                          <div className="fs-4 fw-bold">{userStats.AGENT ?? 0}</div>
                        </div>
                      </div>
                      <div className="col-6 col-sm-3">
                        <div className="p-3 bg-light rounded">
                          <div className="text-muted small">Owners</div>
                          <div className="fs-4 fw-bold">{userStats.OWNER ?? 0}</div>
                        </div>
                      </div>
                      <div className="col-6 col-sm-3">
                        <div className="p-3 bg-light rounded">
                          <div className="text-muted small">Admins</div>
                          <div className="fs-4 fw-bold">{userStats.ADMIN ?? 0}</div>
                        </div>
                      </div>
                    </div>
                  </div>
                </div>
              </div>

              {/* Properties by Status */}
              <div className="col-md-6">
                <div className="card shadow-sm border-0 h-100">
                  <div className="card-body">
                    <div className="d-flex justify-content-between align-items-center mb-3">
                      <h5 className="fw-bold text-primary mb-0">Properties by Status</h5>
                      <span className="badge bg-primary fs-6">
                        Total: {propertyStats.total ?? 0}
                      </span>
                    </div>
                    <div className="row g-2 text-center">
                      <div className="col-6 col-sm-3">
                        <div className="p-3 bg-light rounded">
                          <div className="text-muted small">Available</div>
                          <div className="fs-4 fw-bold text-success">
                            {propertyStats.AVAILABLE ?? 0}
                          </div>
                        </div>
                      </div>
                      <div className="col-6 col-sm-3">
                        <div className="p-3 bg-light rounded">
                          <div className="text-muted small">Reserved</div>
                          <div className="fs-4 fw-bold text-warning">
                            {propertyStats.RESERVED ?? 0}
                          </div>
                        </div>
                      </div>
                      <div className="col-6 col-sm-3">
                        <div className="p-3 bg-light rounded">
                          <div className="text-muted small">Sold</div>
                          <div className="fs-4 fw-bold text-danger">
                            {propertyStats.SOLD ?? 0}
                          </div>
                        </div>
                      </div>
                      <div className="col-6 col-sm-3">
                        <div className="p-3 bg-light rounded">
                          <div className="text-muted small">Rented</div>
                          <div className="fs-4 fw-bold text-info">
                            {propertyStats.RENTED ?? 0}
                          </div>
                        </div>
                      </div>
                    </div>
                  </div>
                </div>
              </div>

              {/* Enquiries */}
              <div className="col-md-6">
                <div className="card shadow-sm border-0 h-100">
                  <div className="card-body">
                    <div className="d-flex justify-content-between align-items-center mb-3">
                      <h5 className="fw-bold text-primary mb-0">Enquiries</h5>
                      <span className="badge bg-primary fs-6">
                        Total: {enquiryStats.total ?? 0}
                      </span>
                    </div>
                    <div className="row g-2 text-center">
                      <div className="col-4">
                        <div className="p-3 bg-light rounded">
                          <div className="text-muted small">New</div>
                          <div className="fs-4 fw-bold">{enquiryStats.NEW ?? 0}</div>
                        </div>
                      </div>
                      <div className="col-4">
                        <div className="p-3 bg-light rounded">
                          <div className="text-muted small">Responded</div>
                          <div className="fs-4 fw-bold text-success">
                            {enquiryStats.RESPONDED ?? 0}
                          </div>
                        </div>
                      </div>
                      <div className="col-4">
                        <div className="p-3 bg-light rounded">
                          <div className="text-muted small">Closed</div>
                          <div className="fs-4 fw-bold text-secondary">
                            {enquiryStats.CLOSED ?? 0}
                          </div>
                        </div>
                      </div>
                    </div>
                  </div>
                </div>
              </div>

              {/* Visits */}
              <div className="col-md-6">
                <div className="card shadow-sm border-0 h-100">
                  <div className="card-body">
                    <div className="d-flex justify-content-between align-items-center mb-3">
                      <h5 className="fw-bold text-primary mb-0">Site Visits</h5>
                      <span className="badge bg-primary fs-6">
                        Total: {visitStats.total ?? 0}
                      </span>
                    </div>
                    <div className="row g-2 text-center">
                      <div className="col-4 col-sm">
                        <div className="p-2 bg-light rounded">
                          <div className="text-muted small">Requested</div>
                          <div className="fs-5 fw-bold">{visitStats.REQUESTED ?? 0}</div>
                        </div>
                      </div>
                      <div className="col-4 col-sm">
                        <div className="p-2 bg-light rounded">
                          <div className="text-muted small">Approved</div>
                          <div className="fs-5 fw-bold text-success">
                            {visitStats.APPROVED ?? 0}
                          </div>
                        </div>
                      </div>
                      <div className="col-4 col-sm">
                        <div className="p-2 bg-light rounded">
                          <div className="text-muted small">Rejected</div>
                          <div className="fs-5 fw-bold text-danger">
                            {visitStats.REJECTED ?? 0}
                          </div>
                        </div>
                      </div>
                      <div className="col-6 col-sm">
                        <div className="p-2 bg-light rounded">
                          <div className="text-muted small">Cancelled</div>
                          <div className="fs-5 fw-bold text-secondary">
                            {visitStats.CANCELLED ?? 0}
                          </div>
                        </div>
                      </div>
                      <div className="col-6 col-sm">
                        <div className="p-2 bg-light rounded">
                          <div className="text-muted small">Completed</div>
                          <div className="fs-5 fw-bold text-info">
                            {visitStats.COMPLETED ?? 0}
                          </div>
                        </div>
                      </div>
                    </div>
                  </div>
                </div>
              </div>
            </div>
          )}

          {activeTab === 'users' && (
            <div className="card shadow-sm border-0">
              <div className="table-responsive">
                <table className="table table-hover align-middle mb-0">
                  <thead className="table-light">
                    <tr>
                      <th>ID</th>
                      <th>Name</th>
                      <th>Email</th>
                      <th>Role</th>
                      <th>City / Agency</th>
                      <th>Status</th>
                      <th className="text-end">Action</th>
                    </tr>
                  </thead>
                  <tbody>
                    {users.length === 0 ? (
                      <tr>
                        <td colSpan="7" className="text-center py-4 text-muted">
                          No users found.
                        </td>
                      </tr>
                    ) : (
                      users.map((u) => (
                        <tr key={u.id}>
                          <td>{u.id}</td>
                          <td className="fw-semibold">{u.fullName}</td>
                          <td>{u.email}</td>
                          <td>
                            <span className="badge bg-secondary">{u.role}</span>
                          </td>
                          <td className="small text-muted">
                            {u.city || '-'}
                            {u.agencyName && ` · ${u.agencyName}`}
                          </td>
                          <td>
                            <span className={`badge ${u.enabled ? 'bg-success' : 'bg-danger'}`}>
                              {u.enabled ? 'Active' : 'Disabled'}
                            </span>
                          </td>
                          <td className="text-end">
                            {currentUser && u.id === currentUser.userId ? (
                              <span className="text-muted small">Current Admin</span>
                            ) : (
                              <button
                                className={`btn btn-sm ${
                                  u.enabled ? 'btn-outline-danger' : 'btn-outline-success'
                                }`}
                                onClick={() => handleToggleUserStatus(u)}
                              >
                                {u.enabled ? 'Disable' : 'Enable'}
                              </button>
                            )}
                          </td>
                        </tr>
                      ))
                    )}
                  </tbody>
                </table>
              </div>
            </div>
          )}

          {activeTab === 'listings' && (
            <div className="card shadow-sm border-0">
              <div className="table-responsive">
                <table className="table table-hover align-middle mb-0">
                  <thead className="table-light">
                    <tr>
                      <th>ID</th>
                      <th>Title</th>
                      <th>Location</th>
                      <th>Type</th>
                      <th>Price</th>
                      <th>Owner</th>
                      <th>Status</th>
                      <th className="text-end">Action</th>
                    </tr>
                  </thead>
                  <tbody>
                    {properties.length === 0 ? (
                      <tr>
                        <td colSpan="8" className="text-center py-4 text-muted">
                          No property listings found.
                        </td>
                      </tr>
                    ) : (
                      properties.map((p) => (
                        <tr key={p.id}>
                          <td>{p.id}</td>
                          <td>
                            <Link to={`/properties/${p.id}`} className="fw-semibold text-decoration-none">
                              {p.title}
                            </Link>
                          </td>
                          <td className="small">
                            {p.locality}, {p.city}
                          </td>
                          <td className="small">
                            {p.propertyType} ({p.listingType})
                          </td>
                          <td>{formatPrice(p.price, p.listingType)}</td>
                          <td className="small">
                            {p.ownerName} <span className="text-muted">({p.ownerRole})</span>
                          </td>
                          <td>
                            <span className={`badge ${getStatusBadgeClass(p.status)}`}>
                              {p.status}
                            </span>
                          </td>
                          <td className="text-end">
                            <button
                              className="btn btn-outline-danger btn-sm"
                              onClick={() => handleRemoveListing(p)}
                            >
                              Remove
                            </button>
                          </td>
                        </tr>
                      ))
                    )}
                  </tbody>
                </table>
              </div>
            </div>
          )}
        </>
      )}
    </div>
  );
}
