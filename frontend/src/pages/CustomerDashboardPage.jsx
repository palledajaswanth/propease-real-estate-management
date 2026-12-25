import React, { useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import axiosClient from '../api/axiosClient';
import { getErrorMessage } from '../api/errorHelper';
import NotificationsPanel from '../components/NotificationsPanel';

function getEnquiryBadgeClass(status) {
  switch (status) {
    case 'NEW':
      return 'bg-primary';
    case 'RESPONDED':
      return 'bg-success';
    case 'CLOSED':
      return 'bg-secondary';
    default:
      return 'bg-secondary';
  }
}

function getVisitBadgeClass(status) {
  switch (status) {
    case 'REQUESTED':
      return 'bg-warning text-dark';
    case 'APPROVED':
      return 'bg-success';
    case 'REJECTED':
      return 'bg-danger';
    case 'CANCELLED':
      return 'bg-secondary';
    case 'COMPLETED':
      return 'bg-info text-dark';
    default:
      return 'bg-secondary';
  }
}

export default function CustomerDashboardPage() {
  const [searchParams, setSearchParams] = useSearchParams();
  const activeTab = searchParams.get('tab') || 'enquiries';

  const [enquiries, setEnquiries] = useState([]);
  const [visits, setVisits] = useState([]);
  const [notifications, setNotifications] = useState([]);

  const [loadingEnquiries, setLoadingEnquiries] = useState(true);
  const [loadingVisits, setLoadingVisits] = useState(true);
  const [loadingNotifs, setLoadingNotifs] = useState(true);

  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const loadEnquiries = async () => {
    setLoadingEnquiries(true);
    try {
      const res = await axiosClient.get('/api/enquiries/my');
      setEnquiries(res.data || []);
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to load your enquiries.'));
    } finally {
      setLoadingEnquiries(false);
    }
  };

  const loadVisits = async () => {
    setLoadingVisits(true);
    try {
      const res = await axiosClient.get('/api/visits/my');
      setVisits(res.data || []);
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to load your site visits.'));
    } finally {
      setLoadingVisits(false);
    }
  };

  const loadNotifications = async () => {
    setLoadingNotifs(true);
    try {
      const res = await axiosClient.get('/api/notifications/my');
      setNotifications(res.data || []);
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to load notifications.'));
    } finally {
      setLoadingNotifs(false);
    }
  };

  useEffect(() => {
    loadEnquiries();
    loadVisits();
    loadNotifications();
  }, []);

  const handleCancelVisit = async (visitId) => {
    if (!window.confirm('Cancel this scheduled site visit?')) return;
    setError('');
    setSuccess('');
    try {
      await axiosClient.put(`/api/visits/${visitId}/cancel`);
      setSuccess('Site visit cancelled.');
      await Promise.all([loadVisits(), loadNotifications()]);
    } catch (err) {
      setError(getErrorMessage(err, 'Could not cancel visit.'));
    }
  };

  const unreadCount = notifications.filter((n) => !n.read).length;

  return (
    <div className="container py-4">
      <div className="d-flex flex-wrap justify-content-between align-items-center mb-3 gap-2">
        <div>
          <h2 className="text-primary fw-bold mb-0">Customer Dashboard</h2>
          <p className="text-muted small mb-0">
            Track your enquiries, scheduled site visits, and notifications.
          </p>
        </div>
        <Link to="/search" className="btn btn-outline-primary btn-sm">
          Browse Properties
        </Link>
      </div>

      <ul className="nav nav-tabs mb-4">
        <li className="nav-item">
          <button
            className={`nav-link ${activeTab === 'enquiries' ? 'active fw-semibold' : ''}`}
            onClick={() => setSearchParams({ tab: 'enquiries' })}
          >
            My Enquiries ({enquiries.length})
          </button>
        </li>
        <li className="nav-item">
          <button
            className={`nav-link ${activeTab === 'visits' ? 'active fw-semibold' : ''}`}
            onClick={() => setSearchParams({ tab: 'visits' })}
          >
            My Visits ({visits.length})
          </button>
        </li>
        <li className="nav-item">
          <button
            className={`nav-link ${activeTab === 'notifications' ? 'active fw-semibold' : ''}`}
            onClick={() => setSearchParams({ tab: 'notifications' })}
          >
            Notifications{' '}
            {unreadCount > 0 && <span className="badge bg-danger ms-1">{unreadCount}</span>}
          </button>
        </li>
      </ul>

      {error && <div className="alert alert-danger">{error}</div>}
      {success && <div className="alert alert-success">{success}</div>}

      {activeTab === 'enquiries' && (
        loadingEnquiries ? (
          <div className="text-center py-5">
            <div className="spinner-border text-primary" role="status"></div>
            <p className="mt-2 text-muted">Loading your enquiries...</p>
          </div>
        ) : enquiries.length === 0 ? (
          <div className="alert alert-info">
            You have not submitted any enquiries yet. Open any property and click{' '}
            <strong>Send Enquiry</strong>.
          </div>
        ) : (
          <div className="row g-3">
            {enquiries.map((enq) => (
              <div className="col-12" key={enq.id}>
                <div className="card shadow-sm border-0">
                  <div className="card-body">
                    <div className="d-flex flex-wrap justify-content-between align-items-center mb-2 gap-2">
                      <h6 className="fw-bold mb-0">
                        <Link to={`/properties/${enq.propertyId}`} className="text-decoration-none">
                          {enq.propertyTitle || `Property #${enq.propertyId}`}
                        </Link>
                      </h6>
                      <span className={`badge ${getEnquiryBadgeClass(enq.status)}`}>
                        {enq.status}
                      </span>
                    </div>

                    <p className="mb-2">
                      <strong>Your Message:</strong> {enq.message}
                    </p>

                    {enq.reply ? (
                      <div className="alert alert-success py-2 mb-2">
                        <strong>Lister Reply:</strong> {enq.reply}
                      </div>
                    ) : (
                      <p className="text-muted small mb-2">
                        Waiting for reply from owner/agent.
                      </p>
                    )}

                    <div className="text-muted small">
                      Sent on {new Date(enq.createdAt).toLocaleString()}
                      {enq.repliedAt && ` · Replied on ${new Date(enq.repliedAt).toLocaleString()}`}
                    </div>
                  </div>
                </div>
              </div>
            ))}
          </div>
        )
      )}

      {activeTab === 'visits' && (
        loadingVisits ? (
          <div className="text-center py-5">
            <div className="spinner-border text-primary" role="status"></div>
            <p className="mt-2 text-muted">Loading your visits...</p>
          </div>
        ) : visits.length === 0 ? (
          <div className="alert alert-info">
            You have no scheduled site visits yet. Open any available property to schedule one.
          </div>
        ) : (
          <div className="row g-3">
            {visits.map((v) => (
              <div className="col-12" key={v.id}>
                <div className="card shadow-sm border-0">
                  <div className="card-body">
                    <div className="d-flex flex-wrap justify-content-between align-items-center mb-2 gap-2">
                      <h6 className="fw-bold mb-0">
                        <Link to={`/properties/${v.propertyId}`} className="text-decoration-none">
                          {v.propertyTitle || `Property #${v.propertyId}`}
                        </Link>
                      </h6>
                      <span className={`badge ${getVisitBadgeClass(v.status)}`}>{v.status}</span>
                    </div>

                    <p className="mb-1">
                      <strong>Date & Time:</strong> {v.visitDate} at {v.visitTime}
                    </p>
                    {v.notes && (
                      <p className="mb-1 text-muted small">
                        <strong>Your Notes:</strong> {v.notes}
                      </p>
                    )}
                    {v.listerNotes && (
                      <div className="alert alert-light border py-2 my-2 small">
                        <strong>Lister Note:</strong> {v.listerNotes}
                      </div>
                    )}

                    {(v.status === 'REQUESTED' || v.status === 'APPROVED') && (
                      <button
                        className="btn btn-outline-danger btn-sm mt-2"
                        onClick={() => handleCancelVisit(v.id)}
                      >
                        Cancel Visit
                      </button>
                    )}
                  </div>
                </div>
              </div>
            ))}
          </div>
        )
      )}

      {activeTab === 'notifications' && (
        <NotificationsPanel
          notifications={notifications}
          loading={loadingNotifs}
          onReload={loadNotifications}
          onError={setError}
        />
      )}
    </div>
  );
}
