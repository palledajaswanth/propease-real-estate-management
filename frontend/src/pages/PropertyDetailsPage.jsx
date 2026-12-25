import React, { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import axiosClient from '../api/axiosClient';
import { getErrorMessage } from '../api/errorHelper';
import { formatPrice, getStatusBadgeClass } from '../api/formatters';
import { useAuth } from '../context/AuthContext';
import MapEmbed from '../components/MapEmbed';
import PropertyCard from '../components/PropertyCard';

export default function PropertyDetailsPage() {
  const { id } = useParams();
  const { isAuthenticated, user } = useAuth();
  const [property, setProperty] = useState(null);
  const [similar, setSimilar] = useState([]);
  const [activeImage, setActiveImage] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const [enquiryMessage, setEnquiryMessage] = useState('');
  const [sendingEnquiry, setSendingEnquiry] = useState(false);
  const [enquiryError, setEnquiryError] = useState('');
  const [enquirySuccess, setEnquirySuccess] = useState('');

  const [visitDate, setVisitDate] = useState('');
  const [visitTime, setVisitTime] = useState('11:00');
  const [visitNotes, setVisitNotes] = useState('');
  const [schedulingVisit, setSchedulingVisit] = useState(false);
  const [visitError, setVisitError] = useState('');
  const [visitSuccess, setVisitSuccess] = useState('');

  const todayDate = new Date().toISOString().split('T')[0];

  useEffect(() => {
    const fetchDetails = async () => {
      setLoading(true);
      setError('');
      try {
        const [propRes, simRes] = await Promise.all([
          axiosClient.get(`/api/properties/${id}`),
          axiosClient.get(`/api/properties/${id}/similar`),
        ]);
        setProperty(propRes.data);
        setSimilar(simRes.data || []);
        if (propRes.data.images && propRes.data.images.length > 0) {
          setActiveImage(propRes.data.images[0].imageUrl);
        } else {
          setActiveImage('');
        }
      } catch (err) {
        setError(getErrorMessage(err, 'Could not load property details.'));
      } finally {
        setLoading(false);
      }
    };
    fetchDetails();
  }, [id]);

  const handleSendEnquiry = async (e) => {
    e.preventDefault();
    setSendingEnquiry(true);
    setEnquiryError('');
    setEnquirySuccess('');
    try {
      await axiosClient.post('/api/enquiries', {
        propertyId: Number(id),
        message: enquiryMessage,
      });
      setEnquirySuccess('Enquiry sent! You can track replies in My Enquiries.');
      setEnquiryMessage('');
    } catch (err) {
      setEnquiryError(getErrorMessage(err, 'Failed to submit enquiry.'));
    } finally {
      setSendingEnquiry(false);
    }
  };

  const handleScheduleVisit = async (e) => {
    e.preventDefault();
    setSchedulingVisit(true);
    setVisitError('');
    setVisitSuccess('');
    try {
      await axiosClient.post('/api/visits', {
        propertyId: Number(id),
        visitDate,
        visitTime,
        notes: visitNotes,
      });
      setVisitSuccess('Site visit requested! Track approval in My Visits.');
      setVisitNotes('');
    } catch (err) {
      setVisitError(getErrorMessage(err, 'Could not schedule site visit.'));
    } finally {
      setSchedulingVisit(false);
    }
  };

  if (loading) {
    return (
      <div className="container py-5 text-center">
        <div className="spinner-border text-primary" role="status"></div>
        <p className="mt-2 text-muted">Loading property details...</p>
      </div>
    );
  }

  if (error) {
    return (
      <div className="container py-4">
        <div className="alert alert-danger">{error}</div>
      </div>
    );
  }

  if (!property) {
    return (
      <div className="container py-4">
        <div className="alert alert-warning">Property not found.</div>
      </div>
    );
  }

  const amenitiesList = property.amenities
    ? property.amenities.split(',').map((a) => a.trim()).filter(Boolean)
    : [];

  return (
    <div className="container py-4">
      <div className="row g-4">
        {/* Left column: Images, Description, Map */}
        <div className="col-lg-8">
          <div className="card shadow-sm border-0 mb-4">
            <div className="card-body p-3">
              {activeImage ? (
                <img
                  src={activeImage}
                  alt={property.title}
                  className="w-100 rounded mb-3"
                  style={{ maxHeight: '420px', objectFit: 'cover' }}
                />
              ) : (
                <div
                  className="bg-secondary text-white rounded d-flex align-items-center justify-content-center mb-3"
                  style={{ height: '320px' }}
                >
                  No images uploaded for this property
                </div>
              )}

              {property.images && property.images.length > 1 && (
                <div className="d-flex flex-wrap gap-2">
                  {property.images.map((img) => (
                    <img
                      key={img.id}
                      src={img.imageUrl}
                      alt="Thumbnail"
                      onClick={() => setActiveImage(img.imageUrl)}
                      className={`rounded border ${
                        activeImage === img.imageUrl ? 'border-primary border-3' : ''
                      }`}
                      style={{
                        width: '90px',
                        height: '65px',
                        objectFit: 'cover',
                        cursor: 'pointer',
                      }}
                    />
                  ))}
                </div>
              )}
            </div>
          </div>

          <div className="card shadow-sm border-0 mb-4">
            <div className="card-body p-4">
              <div className="d-flex flex-wrap gap-2 mb-2">
                <span className="badge bg-primary">
                  {property.listingType === 'RENT' ? 'FOR RENT' : 'FOR SALE'}
                </span>
                <span className="badge bg-dark">{property.propertyType}</span>
                <span className={`badge ${getStatusBadgeClass(property.status)}`}>
                  {property.status}
                </span>
              </div>

              <h2 className="fw-bold mb-1">{property.title}</h2>
              <p className="text-muted mb-3">
                {property.address}, {property.locality}, {property.city} - {property.pincode}
              </p>

              <h3 className="text-primary fw-bold mb-4">
                {formatPrice(property.price, property.listingType)}
              </h3>

              <div className="row text-center bg-light rounded p-3 mb-4 g-2">
                <div className="col-4">
                  <div className="text-muted small">Bedrooms</div>
                  <div className="fw-bold">
                    {property.bhk > 0 ? `${property.bhk} BHK` : 'N/A'}
                  </div>
                </div>
                <div className="col-4">
                  <div className="text-muted small">Area</div>
                  <div className="fw-bold">{property.areaSqft} sq ft</div>
                </div>
                <div className="col-4">
                  <div className="text-muted small">Locality</div>
                  <div className="fw-bold">{property.locality}</div>
                </div>
              </div>

              <h5 className="fw-bold">Description</h5>
              <p className="text-secondary mb-4">{property.description}</p>

              {amenitiesList.length > 0 && (
                <div>
                  <h5 className="fw-bold mb-2">Amenities</h5>
                  <div className="d-flex flex-wrap gap-2">
                    {amenitiesList.map((item, idx) => (
                      <span key={idx} className="badge bg-light text-dark border px-3 py-2">
                        {item}
                      </span>
                    ))}
                  </div>
                </div>
              )}
            </div>
          </div>

          <div className="card shadow-sm border-0 mb-4">
            <div className="card-body p-4">
              <h5 className="fw-bold mb-3">Location Map</h5>
              <MapEmbed
                latitude={property.latitude}
                longitude={property.longitude}
                title={property.title}
              />
            </div>
          </div>
        </div>

        {/* Right column: Lister Contact Card + Enquiry */}
        <div className="col-lg-4">
          <div className="card shadow-sm border-0 mb-4">
            <div className="card-body p-4">
              <h5 className="fw-bold text-primary mb-3">Listed By</h5>
              <p className="mb-1 fw-semibold fs-5">{property.ownerName || 'Property Lister'}</p>
              <p className="text-muted small mb-2">
                Role: <span className="badge bg-secondary">{property.ownerRole}</span>
              </p>
              {property.agencyName && (
                <p className="mb-2">
                  <strong>Agency:</strong> {property.agencyName}
                </p>
              )}
              {property.ownerPhone && (
                <p className="mb-0">
                  <strong>Phone:</strong> {property.ownerPhone}
                </p>
              )}
            </div>
          </div>

          <div className="card shadow-sm border-0 mb-4">
            <div className="card-body p-4">
              <h5 className="fw-bold text-primary mb-3">Enquire About This Property</h5>
              {!isAuthenticated ? (
                <div>
                  <p className="text-muted small mb-3">
                    Please sign in as a Customer to send an enquiry to the owner or agent.
                  </p>
                  <Link to="/login" className="btn btn-primary w-100">
                    Login to Enquire
                  </Link>
                </div>
              ) : user.role !== 'CUSTOMER' ? (
                <div className="alert alert-light border small mb-0">
                  Signed in as <strong>{user.role}</strong>. Only Customer accounts can submit property enquiries.
                </div>
              ) : (
                <form onSubmit={handleSendEnquiry}>
                  {enquiryError && <div className="alert alert-danger py-2 small">{enquiryError}</div>}
                  {enquirySuccess && (
                    <div className="alert alert-success py-2 small">
                      {enquirySuccess}{' '}
                      <Link to="/customer/dashboard" className="fw-semibold">
                        View My Enquiries
                      </Link>
                    </div>
                  )}
                  <div className="mb-3">
                    <label className="form-label small fw-semibold">Message</label>
                    <textarea
                      className="form-control"
                      rows="3"
                      value={enquiryMessage}
                      onChange={(e) => setEnquiryMessage(e.target.value)}
                      placeholder="Ask about price, availability, or amenities..."
                      required
                    ></textarea>
                  </div>
                  <button
                    type="submit"
                    className="btn btn-primary w-100"
                    disabled={sendingEnquiry}
                  >
                    {sendingEnquiry ? 'Sending...' : 'Send Enquiry'}
                  </button>
                </form>
              )}
            </div>
          </div>

          <div className="card shadow-sm border-0 mb-4">
            <div className="card-body p-4">
              <h5 className="fw-bold text-primary mb-3">Schedule Site Visit</h5>
              {property.status !== 'AVAILABLE' ? (
                <div className="alert alert-warning small mb-0">
                  Visits are disabled because this property is currently {property.status}.
                </div>
              ) : !isAuthenticated ? (
                <div>
                  <p className="text-muted small mb-3">
                    Sign in as a Customer to book an in-person site visit.
                  </p>
                  <Link to="/login" className="btn btn-outline-primary w-100">
                    Login to Schedule Visit
                  </Link>
                </div>
              ) : user.role !== 'CUSTOMER' ? (
                <div className="alert alert-light border small mb-0">
                  Signed in as <strong>{user.role}</strong>. Only Customer accounts can schedule visits.
                </div>
              ) : (
                <form onSubmit={handleScheduleVisit}>
                  {visitError && <div className="alert alert-danger py-2 small">{visitError}</div>}
                  {visitSuccess && (
                    <div className="alert alert-success py-2 small">
                      {visitSuccess}{' '}
                      <Link to="/customer/dashboard?tab=visits" className="fw-semibold">
                        View My Visits
                      </Link>
                    </div>
                  )}
                  <div className="mb-2">
                    <label className="form-label small fw-semibold">Visit Date</label>
                    <input
                      type="date"
                      className="form-control"
                      min={todayDate}
                      value={visitDate}
                      onChange={(e) => setVisitDate(e.target.value)}
                      required
                    />
                  </div>
                  <div className="mb-2">
                    <label className="form-label small fw-semibold">Visit Time</label>
                    <input
                      type="time"
                      className="form-control"
                      value={visitTime}
                      onChange={(e) => setVisitTime(e.target.value)}
                      required
                    />
                  </div>
                  <div className="mb-3">
                    <label className="form-label small fw-semibold">Notes (optional)</label>
                    <input
                      type="text"
                      className="form-control"
                      value={visitNotes}
                      onChange={(e) => setVisitNotes(e.target.value)}
                      placeholder="e.g. Visiting with family"
                    />
                  </div>
                  <button
                    type="submit"
                    className="btn btn-success w-100"
                    disabled={schedulingVisit}
                  >
                    {schedulingVisit ? 'Submitting...' : 'Schedule Visit'}
                  </button>
                </form>
              )}
            </div>
          </div>
        </div>
      </div>

      {/* Similar properties in this locality */}
      <div className="mt-4">
        <h4 className="fw-bold mb-3">Similar Properties in {property.locality}</h4>
        {similar.length === 0 ? (
          <div className="alert alert-light border">
            No other available properties found in {property.locality} right now.
          </div>
        ) : (
          <div className="row g-3">
            {similar.map((item) => (
              <div className="col-sm-6 col-lg-3" key={item.id}>
                <PropertyCard property={item} />
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}
