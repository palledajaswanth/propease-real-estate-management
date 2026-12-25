import React, { useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import axiosClient from '../api/axiosClient';
import { getErrorMessage } from '../api/errorHelper';
import { formatPrice, getStatusBadgeClass } from '../api/formatters';
import NotificationsPanel from '../components/NotificationsPanel';

const EMPTY_FORM = {
  title: '',
  description: '',
  propertyType: 'APARTMENT',
  listingType: 'SALE',
  bhk: 2,
  areaSqft: '',
  price: '',
  amenities: '',
  status: 'AVAILABLE',
  city: 'Vijayawada',
  locality: '',
  address: '',
  pincode: '',
  latitude: '16.5062',
  longitude: '80.6480',
};

export default function ListerDashboardPage() {
  const [searchParams, setSearchParams] = useSearchParams();
  const activeTab = searchParams.get('tab') || 'listings';
  const [properties, setProperties] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  const [enquiries, setEnquiries] = useState([]);
  const [loadingEnquiries, setLoadingEnquiries] = useState(true);
  const [replyDrafts, setReplyDrafts] = useState({});

  const [visits, setVisits] = useState([]);
  const [loadingVisits, setLoadingVisits] = useState(true);
  const [rescheduleTargetId, setRescheduleTargetId] = useState(null);
  const [rescheduleForm, setRescheduleForm] = useState({
    visitDate: '',
    visitTime: '11:00',
    listerNotes: '',
  });

  const [notifications, setNotifications] = useState([]);
  const [loadingNotifs, setLoadingNotifs] = useState(true);

  const todayDate = new Date().toISOString().split('T')[0];

  const [deals, setDeals] = useState([]);
  const [loadingDeals, setLoadingDeals] = useState(true);
  const [savingDeal, setSavingDeal] = useState(false);
  const [dealForm, setDealForm] = useState({
    propertyId: '',
    customerEmail: '',
    customerName: '',
    amount: '',
    dealDate: todayDate,
    leaseStartDate: '',
    leaseEndDate: '',
    notes: '',
  });

  const [showForm, setShowForm] = useState(false);
  const [editingId, setEditingId] = useState(null);
  const [form, setForm] = useState(EMPTY_FORM);
  const [saving, setSaving] = useState(false);

  const [imageTargetId, setImageTargetId] = useState(null);
  const [selectedFiles, setSelectedFiles] = useState([]);
  const [uploading, setUploading] = useState(false);

  const loadMyProperties = async () => {
    setLoading(true);
    setError('');
    try {
      const res = await axiosClient.get('/api/properties/my');
      setProperties(res.data || []);
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to load your listings.'));
    } finally {
      setLoading(false);
    }
  };

  const loadEnquiries = async () => {
    setLoadingEnquiries(true);
    try {
      const res = await axiosClient.get('/api/enquiries/received');
      setEnquiries(res.data || []);
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to load enquiries.'));
    } finally {
      setLoadingEnquiries(false);
    }
  };

  const loadVisits = async () => {
    setLoadingVisits(true);
    try {
      const res = await axiosClient.get('/api/visits/received');
      setVisits(res.data || []);
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to load visit requests.'));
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

  const loadDeals = async () => {
    setLoadingDeals(true);
    try {
      const res = await axiosClient.get('/api/deals/my');
      setDeals(res.data || []);
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to load deals.'));
    } finally {
      setLoadingDeals(false);
    }
  };

  useEffect(() => {
    loadMyProperties();
    loadEnquiries();
    loadVisits();
    loadNotifications();
    loadDeals();
  }, []);

  const openRecordDealForProperty = (prop) => {
    setDealForm({
      propertyId: String(prop.id),
      customerEmail: '',
      customerName: '',
      amount: String(prop.price || ''),
      dealDate: todayDate,
      leaseStartDate: '',
      leaseEndDate: '',
      notes: '',
    });
    setSearchParams({ tab: 'deals' });
    setError('');
    setSuccess('');
  };

  const handleDealPropertySelect = (propertyId) => {
    const selected = properties.find((p) => String(p.id) === String(propertyId));
    setDealForm({
      ...dealForm,
      propertyId,
      amount: selected ? String(selected.price || '') : '',
    });
  };

  const handleRecordDeal = async (e) => {
    e.preventDefault();
    setSavingDeal(true);
    setError('');
    setSuccess('');
    try {
      const selected = properties.find((p) => String(p.id) === String(dealForm.propertyId));
      const payload = {
        propertyId: Number(dealForm.propertyId),
        customerEmail: dealForm.customerEmail,
        customerName: dealForm.customerName,
        amount: Number(dealForm.amount),
        dealDate: dealForm.dealDate,
        notes: dealForm.notes,
      };
      if (selected && selected.listingType === 'RENT') {
        payload.leaseStartDate = dealForm.leaseStartDate;
        payload.leaseEndDate = dealForm.leaseEndDate;
      }
      const res = await axiosClient.post('/api/deals', payload);
      setSuccess(
        `Deal recorded! Property is now ${res.data.dealType === 'RENT' ? 'RENTED' : 'SOLD'} and removed from public search.`
      );
      setDealForm({
        propertyId: '',
        customerEmail: '',
        customerName: '',
        amount: '',
        dealDate: todayDate,
        leaseStartDate: '',
        leaseEndDate: '',
        notes: '',
      });
      await Promise.all([loadMyProperties(), loadDeals()]);
    } catch (err) {
      setError(getErrorMessage(err, 'Could not record deal.'));
    } finally {
      setSavingDeal(false);
    }
  };

  const handleVisitStatus = async (visitId, status) => {
    setError('');
    setSuccess('');
    try {
      await axiosClient.put(`/api/visits/${visitId}/status`, { status });
      setSuccess(`Visit marked as ${status}.`);
      await Promise.all([loadVisits(), loadNotifications()]);
    } catch (err) {
      setError(getErrorMessage(err, 'Could not update visit status.'));
    }
  };

  const openReschedule = (visit) => {
    setRescheduleTargetId(visit.id);
    setRescheduleForm({
      visitDate: visit.visitDate || todayDate,
      visitTime: visit.visitTime ? visit.visitTime.slice(0, 5) : '11:00',
      listerNotes: visit.listerNotes || '',
    });
  };

  const handleRescheduleSubmit = async (e, visitId) => {
    e.preventDefault();
    setError('');
    setSuccess('');
    try {
      await axiosClient.put(`/api/visits/${visitId}/reschedule`, {
        visitDate: rescheduleForm.visitDate,
        visitTime: rescheduleForm.visitTime,
        listerNotes: rescheduleForm.listerNotes,
        approve: true,
      });
      setSuccess('Visit rescheduled and approved.');
      setRescheduleTargetId(null);
      await Promise.all([loadVisits(), loadNotifications()]);
    } catch (err) {
      setError(getErrorMessage(err, 'Could not reschedule visit.'));
    }
  };

  const handleReplyEnquiry = async (enquiryId) => {
    const replyText = (replyDrafts[enquiryId] || '').trim();
    if (!replyText) {
      setError('Please enter a reply message.');
      return;
    }
    setError('');
    setSuccess('');
    try {
      await axiosClient.put(`/api/enquiries/${enquiryId}/reply`, { reply: replyText });
      setSuccess('Reply sent to customer.');
      setReplyDrafts({ ...replyDrafts, [enquiryId]: '' });
      await loadEnquiries();
    } catch (err) {
      setError(getErrorMessage(err, 'Could not send reply.'));
    }
  };

  const handleCloseEnquiry = async (enquiryId) => {
    setError('');
    setSuccess('');
    try {
      await axiosClient.put(`/api/enquiries/${enquiryId}/close`);
      setSuccess('Enquiry closed.');
      await loadEnquiries();
    } catch (err) {
      setError(getErrorMessage(err, 'Could not close enquiry.'));
    }
  };

  const handleChange = (e) => {
    setForm({ ...form, [e.target.name]: e.target.value });
  };

  const openAddForm = () => {
    setEditingId(null);
    setForm(EMPTY_FORM);
    setShowForm(true);
    setError('');
    setSuccess('');
  };

  const openEditForm = (prop) => {
    setEditingId(prop.id);
    setForm({
      title: prop.title || '',
      description: prop.description || '',
      propertyType: prop.propertyType || 'APARTMENT',
      listingType: prop.listingType || 'SALE',
      bhk: prop.bhk ?? 2,
      areaSqft: prop.areaSqft ?? '',
      price: prop.price ?? '',
      amenities: prop.amenities || '',
      status: prop.status || 'AVAILABLE',
      city: prop.city || '',
      locality: prop.locality || '',
      address: prop.address || '',
      pincode: prop.pincode || '',
      latitude: prop.latitude ?? '',
      longitude: prop.longitude ?? '',
    });
    setShowForm(true);
    setError('');
    setSuccess('');
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  const handleSaveProperty = async (e) => {
    e.preventDefault();
    setSaving(true);
    setError('');
    setSuccess('');

    const payload = {
      ...form,
      bhk: form.propertyType === 'PLOT' ? 0 : Number(form.bhk || 0),
      areaSqft: Number(form.areaSqft),
      price: Number(form.price),
      latitude: form.latitude ? Number(form.latitude) : null,
      longitude: form.longitude ? Number(form.longitude) : null,
    };

    try {
      if (editingId) {
        await axiosClient.put(`/api/properties/${editingId}`, payload);
        setSuccess('Property updated successfully.');
      } else {
        await axiosClient.post('/api/properties', payload);
        setSuccess('Property created successfully.');
      }
      setShowForm(false);
      setEditingId(null);
      await loadMyProperties();
    } catch (err) {
      setError(getErrorMessage(err, 'Could not save property.'));
    } finally {
      setSaving(false);
    }
  };

  const handleDeleteProperty = async (id) => {
    if (!window.confirm('Are you sure you want to delete this property listing?')) {
      return;
    }
    setError('');
    setSuccess('');
    try {
      await axiosClient.delete(`/api/properties/${id}`);
      setSuccess('Property deleted.');
      await loadMyProperties();
    } catch (err) {
      setError(getErrorMessage(err, 'Could not delete property.'));
    }
  };

  const handleStatusChange = async (id, newStatus) => {
    setError('');
    setSuccess('');
    try {
      await axiosClient.patch(`/api/properties/${id}/status`, { status: newStatus });
      setSuccess(`Listing status updated to ${newStatus}.`);
      await loadMyProperties();
    } catch (err) {
      setError(getErrorMessage(err, 'Could not update listing status.'));
    }
  };

  const handleFileSelect = (e) => {
    const files = Array.from(e.target.files || []);
    for (const file of files) {
      const lower = file.name.toLowerCase();
      if (!lower.endsWith('.jpg') && !lower.endsWith('.jpeg') && !lower.endsWith('.png')) {
        setError(`"${file.name}" is not a JPG or PNG file.`);
        e.target.value = '';
        return;
      }
      if (file.size > 2 * 1024 * 1024) {
        setError(`"${file.name}" is larger than 2 MB.`);
        e.target.value = '';
        return;
      }
    }
    setError('');
    setSelectedFiles(files);
  };

  const handleUploadImages = async (property) => {
    if (selectedFiles.length === 0) {
      setError('Please choose at least one JPG or PNG image.');
      return;
    }
    const existingCount = property.images ? property.images.length : 0;
    if (existingCount + selectedFiles.length > 5) {
      setError(`Maximum 5 images allowed per property (currently ${existingCount}).`);
      return;
    }

    const formData = new FormData();
    selectedFiles.forEach((f) => formData.append('files', f));

    setUploading(true);
    setError('');
    setSuccess('');
    try {
      await axiosClient.post(`/api/properties/${property.id}/images`, formData, {
        headers: { 'Content-Type': 'multipart/form-data' },
      });
      setSuccess('Images uploaded successfully.');
      setSelectedFiles([]);
      await loadMyProperties();
    } catch (err) {
      setError(getErrorMessage(err, 'Image upload failed.'));
    } finally {
      setUploading(false);
    }
  };

  const handleDeleteImage = async (propertyId, imageId) => {
    setError('');
    setSuccess('');
    try {
      await axiosClient.delete(`/api/properties/${propertyId}/images/${imageId}`);
      setSuccess('Image removed.');
      await loadMyProperties();
    } catch (err) {
      setError(getErrorMessage(err, 'Could not remove image.'));
    }
  };

  return (
    <div className="container py-4">
      <div className="d-flex flex-wrap justify-content-between align-items-center mb-3 gap-2">
        <div>
          <h2 className="text-primary fw-bold mb-0">Agent / Owner Dashboard</h2>
          <p className="text-muted small mb-0">
            Manage your property listings, enquiries, site visits, and notifications.
          </p>
        </div>
        {activeTab === 'listings' && (
          <button className="btn btn-primary" onClick={openAddForm}>
            + Add Property
          </button>
        )}
      </div>

      <ul className="nav nav-tabs mb-4">
        <li className="nav-item">
          <button
            className={`nav-link ${activeTab === 'listings' ? 'active fw-semibold' : ''}`}
            onClick={() => setSearchParams({ tab: 'listings' })}
          >
            My Listings ({properties.length})
          </button>
        </li>
        <li className="nav-item">
          <button
            className={`nav-link ${activeTab === 'enquiries' ? 'active fw-semibold' : ''}`}
            onClick={() => setSearchParams({ tab: 'enquiries' })}
          >
            Enquiries ({enquiries.length})
          </button>
        </li>
        <li className="nav-item">
          <button
            className={`nav-link ${activeTab === 'visits' ? 'active fw-semibold' : ''}`}
            onClick={() => setSearchParams({ tab: 'visits' })}
          >
            Visit Requests ({visits.length})
          </button>
        </li>
        <li className="nav-item">
          <button
            className={`nav-link ${activeTab === 'deals' ? 'active fw-semibold' : ''}`}
            onClick={() => setSearchParams({ tab: 'deals' })}
          >
            Deals ({deals.length})
          </button>
        </li>
        <li className="nav-item">
          <button
            className={`nav-link ${activeTab === 'notifications' ? 'active fw-semibold' : ''}`}
            onClick={() => setSearchParams({ tab: 'notifications' })}
          >
            Notifications{' '}
            {notifications.filter((n) => !n.read).length > 0 && (
              <span className="badge bg-danger ms-1">
                {notifications.filter((n) => !n.read).length}
              </span>
            )}
          </button>
        </li>
      </ul>

      {error && <div className="alert alert-danger">{error}</div>}
      {success && <div className="alert alert-success">{success}</div>}

      {activeTab === 'listings' && (
        <>

      {showForm && (
        <div className="card shadow-sm border-0 mb-4">
          <div className="card-body p-4">
            <div className="d-flex justify-content-between align-items-center mb-3">
              <h5 className="fw-bold mb-0">
                {editingId ? 'Edit Property Listing' : 'Add New Property Listing'}
              </h5>
              <button
                type="button"
                className="btn-close"
                onClick={() => setShowForm(false)}
              ></button>
            </div>

            <form onSubmit={handleSaveProperty}>
              <div className="row g-3">
                <div className="col-md-8">
                  <label className="form-label">Title</label>
                  <input
                    type="text"
                    className="form-control"
                    name="title"
                    value={form.title}
                    onChange={handleChange}
                    placeholder="e.g. 2BHK Apartment in Benz Circle"
                    required
                  />
                </div>
                <div className="col-md-4">
                  <label className="form-label">Listing Type</label>
                  <select
                    className="form-select"
                    name="listingType"
                    value={form.listingType}
                    onChange={handleChange}
                  >
                    <option value="SALE">SALE</option>
                    <option value="RENT">RENT</option>
                  </select>
                </div>

                <div className="col-md-3">
                  <label className="form-label">Property Type</label>
                  <select
                    className="form-select"
                    name="propertyType"
                    value={form.propertyType}
                    onChange={handleChange}
                  >
                    <option value="APARTMENT">APARTMENT</option>
                    <option value="HOUSE">HOUSE</option>
                    <option value="VILLA">VILLA</option>
                    <option value="PLOT">PLOT</option>
                  </select>
                </div>

                <div className="col-md-3">
                  <label className="form-label">BHK</label>
                  <input
                    type="number"
                    className="form-control"
                    name="bhk"
                    min="0"
                    max="10"
                    value={form.propertyType === 'PLOT' ? 0 : form.bhk}
                    onChange={handleChange}
                    disabled={form.propertyType === 'PLOT'}
                  />
                </div>

                <div className="col-md-3">
                  <label className="form-label">Area (sq ft)</label>
                  <input
                    type="number"
                    className="form-control"
                    name="areaSqft"
                    min="1"
                    value={form.areaSqft}
                    onChange={handleChange}
                    required
                  />
                </div>

                <div className="col-md-3">
                  <label className="form-label">Price (INR)</label>
                  <input
                    type="number"
                    className="form-control"
                    name="price"
                    min="1"
                    value={form.price}
                    onChange={handleChange}
                    required
                  />
                </div>

                <div className="col-md-4">
                  <label className="form-label">City</label>
                  <input
                    type="text"
                    className="form-control"
                    name="city"
                    value={form.city}
                    onChange={handleChange}
                    required
                  />
                </div>
                <div className="col-md-4">
                  <label className="form-label">Locality</label>
                  <input
                    type="text"
                    className="form-control"
                    name="locality"
                    value={form.locality}
                    onChange={handleChange}
                    placeholder="e.g. Benz Circle"
                    required
                  />
                </div>
                <div className="col-md-4">
                  <label className="form-label">Pincode</label>
                  <input
                    type="text"
                    className="form-control"
                    name="pincode"
                    value={form.pincode}
                    onChange={handleChange}
                    required
                  />
                </div>

                <div className="col-md-6">
                  <label className="form-label">Address</label>
                  <input
                    type="text"
                    className="form-control"
                    name="address"
                    value={form.address}
                    onChange={handleChange}
                    required
                  />
                </div>
                <div className="col-md-3">
                  <label className="form-label">Latitude</label>
                  <input
                    type="number"
                    step="any"
                    className="form-control"
                    name="latitude"
                    value={form.latitude}
                    onChange={handleChange}
                  />
                </div>
                <div className="col-md-3">
                  <label className="form-label">Longitude</label>
                  <input
                    type="number"
                    step="any"
                    className="form-control"
                    name="longitude"
                    value={form.longitude}
                    onChange={handleChange}
                  />
                </div>

                <div className="col-md-8">
                  <label className="form-label">Amenities (comma-separated)</label>
                  <input
                    type="text"
                    className="form-control"
                    name="amenities"
                    value={form.amenities}
                    onChange={handleChange}
                    placeholder="Lift, Covered Parking, Power Backup"
                  />
                </div>
                <div className="col-md-4">
                  <label className="form-label">Status</label>
                  <select
                    className="form-select"
                    name="status"
                    value={form.status}
                    onChange={handleChange}
                  >
                    <option value="AVAILABLE">AVAILABLE</option>
                    <option value="RESERVED">RESERVED</option>
                    <option value="SOLD">SOLD</option>
                    <option value="RENTED">RENTED</option>
                  </select>
                </div>

                <div className="col-12">
                  <label className="form-label">Description</label>
                  <textarea
                    className="form-control"
                    rows="3"
                    name="description"
                    value={form.description}
                    onChange={handleChange}
                  ></textarea>
                </div>
              </div>

              <div className="mt-3 d-flex gap-2">
                <button type="submit" className="btn btn-primary" disabled={saving}>
                  {saving ? 'Saving...' : editingId ? 'Update Listing' : 'Create Listing'}
                </button>
                <button
                  type="button"
                  className="btn btn-outline-secondary"
                  onClick={() => setShowForm(false)}
                >
                  Cancel
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {loading ? (
        <div className="text-center py-5">
          <div className="spinner-border text-primary" role="status"></div>
          <p className="mt-2 text-muted">Loading your listings...</p>
        </div>
      ) : properties.length === 0 ? (
        <div className="alert alert-info">
          You have not added any properties yet. Click <strong>+ Add Property</strong> to create one.
        </div>
      ) : (
        <div className="row g-3">
          {properties.map((prop) => (
            <div className="col-12" key={prop.id}>
              <div className="card shadow-sm border-0">
                <div className="card-body">
                  <div className="row align-items-center g-3">
                    <div className="col-md-3 col-lg-2">
                      {prop.images && prop.images.length > 0 ? (
                        <img
                          src={prop.images[0].imageUrl}
                          alt={prop.title}
                          className="img-fluid rounded"
                          style={{ height: '110px', width: '100%', objectFit: 'cover' }}
                        />
                      ) : (
                        <div
                          className="bg-secondary text-white rounded d-flex align-items-center justify-content-center"
                          style={{ height: '110px' }}
                        >
                          No Image
                        </div>
                      )}
                    </div>

                    <div className="col-md-5 col-lg-6">
                      <div className="d-flex flex-wrap gap-2 mb-1">
                        <span className="badge bg-primary">{prop.listingType}</span>
                        <span className="badge bg-dark">{prop.propertyType}</span>
                        <span className={`badge ${getStatusBadgeClass(prop.status)}`}>
                          {prop.status}
                        </span>
                      </div>
                      <h5 className="fw-bold mb-1">
                        <Link to={`/properties/${prop.id}`} className="text-decoration-none">
                          {prop.title}
                        </Link>
                      </h5>
                      <p className="text-muted small mb-1">
                        {prop.locality}, {prop.city} &middot;{' '}
                        {prop.bhk > 0 ? `${prop.bhk} BHK · ` : ''}
                        {prop.areaSqft} sq ft
                      </p>
                      <div className="fw-bold text-primary">
                        {formatPrice(prop.price, prop.listingType)}
                      </div>
                    </div>

                    <div className="col-md-4">
                      <div className="d-flex flex-wrap gap-2 justify-content-md-end mb-2">
                        <select
                          className="form-select form-select-sm w-auto"
                          value={prop.status}
                          onChange={(e) => handleStatusChange(prop.id, e.target.value)}
                        >
                          <option value="AVAILABLE">AVAILABLE</option>
                          <option value="RESERVED">RESERVED</option>
                          <option value="SOLD">SOLD</option>
                          <option value="RENTED">RENTED</option>
                        </select>
                        <button
                          className="btn btn-outline-primary btn-sm"
                          onClick={() => openEditForm(prop)}
                        >
                          Edit
                        </button>
                        <button
                          className="btn btn-outline-info btn-sm"
                          onClick={() =>
                            setImageTargetId(imageTargetId === prop.id ? null : prop.id)
                          }
                        >
                          Images ({prop.images ? prop.images.length : 0}/5)
                        </button>
                        <button
                          className="btn btn-outline-danger btn-sm"
                          onClick={() => handleDeleteProperty(prop.id)}
                        >
                          Delete
                        </button>
                        {(prop.status === 'AVAILABLE' || prop.status === 'RESERVED') && (
                          <button
                            className="btn btn-success btn-sm"
                            onClick={() => openRecordDealForProperty(prop)}
                          >
                            Record Deal
                          </button>
                        )}
                      </div>
                    </div>
                  </div>

                  {imageTargetId === prop.id && (
                    <div className="border-top mt-3 pt-3">
                      <h6 className="fw-bold mb-2">
                        Manage Images (Up to 5 JPG/PNG, max 2 MB each)
                      </h6>

                      <div className="d-flex flex-wrap gap-3 mb-3">
                        {prop.images && prop.images.length > 0 ? (
                          prop.images.map((img) => (
                            <div key={img.id} className="position-relative border rounded p-1">
                              <img
                                src={img.imageUrl}
                                alt="Property"
                                style={{ width: '110px', height: '80px', objectFit: 'cover' }}
                                className="rounded"
                              />
                              <button
                                type="button"
                                className="btn btn-danger btn-sm w-100 mt-1 py-0"
                                onClick={() => handleDeleteImage(prop.id, img.id)}
                              >
                                Remove
                              </button>
                            </div>
                          ))
                        ) : (
                          <p className="text-muted small mb-0">No images uploaded yet.</p>
                        )}
                      </div>

                      {(!prop.images || prop.images.length < 5) && (
                        <div className="d-flex flex-wrap align-items-center gap-2">
                          <input
                            type="file"
                            className="form-control form-control-sm w-auto"
                            accept=".jpg,.jpeg,.png"
                            multiple
                            onChange={handleFileSelect}
                          />
                          <button
                            type="button"
                            className="btn btn-sm btn-success"
                            disabled={uploading}
                            onClick={() => handleUploadImages(prop)}
                          >
                            {uploading ? 'Uploading...' : 'Upload Selected'}
                          </button>
                        </div>
                      )}
                    </div>
                  )}
                </div>
              </div>
            </div>
          ))}
        </div>
      )}
        </>
      )}

      {activeTab === 'enquiries' && (
        <div>
          {loadingEnquiries ? (
            <div className="text-center py-5">
              <div className="spinner-border text-primary" role="status"></div>
              <p className="mt-2 text-muted">Loading received enquiries...</p>
            </div>
          ) : enquiries.length === 0 ? (
            <div className="alert alert-info">No customer enquiries received yet.</div>
          ) : (
            <div className="row g-3">
              {enquiries.map((enq) => (
                <div className="col-12" key={enq.id}>
                  <div className="card shadow-sm border-0">
                    <div className="card-body">
                      <div className="d-flex flex-wrap justify-content-between align-items-center mb-2 gap-2">
                        <div>
                          <h6 className="fw-bold mb-0">
                            <Link to={`/properties/${enq.propertyId}`} className="text-decoration-none">
                              {enq.propertyTitle || `Property #${enq.propertyId}`}
                            </Link>
                          </h6>
                          <div className="text-muted small">
                            From: <strong>{enq.customerName}</strong>
                            {enq.customerEmail && ` (${enq.customerEmail})`} ·{' '}
                            {new Date(enq.createdAt).toLocaleString()}
                          </div>
                        </div>
                        <span
                          className={`badge ${
                            enq.status === 'NEW'
                              ? 'bg-primary'
                              : enq.status === 'RESPONDED'
                              ? 'bg-success'
                              : 'bg-secondary'
                          }`}
                        >
                          {enq.status}
                        </span>
                      </div>

                      <p className="mb-2">
                        <strong>Message:</strong> {enq.message}
                      </p>

                      {enq.reply && (
                        <div className="alert alert-light border py-2 mb-2">
                          <strong>Your Reply:</strong> {enq.reply}
                        </div>
                      )}

                      {enq.status !== 'CLOSED' && (
                        <div className="d-flex flex-wrap gap-2 align-items-center mt-2">
                          <input
                            type="text"
                            className="form-control form-control-sm flex-grow-1"
                            style={{ minWidth: '220px' }}
                            placeholder="Write your reply to the customer..."
                            value={replyDrafts[enq.id] || ''}
                            onChange={(e) =>
                              setReplyDrafts({ ...replyDrafts, [enq.id]: e.target.value })
                            }
                          />
                          <button
                            className="btn btn-primary btn-sm"
                            onClick={() => handleReplyEnquiry(enq.id)}
                          >
                            Send Reply
                          </button>
                          <button
                            className="btn btn-outline-secondary btn-sm"
                            onClick={() => handleCloseEnquiry(enq.id)}
                          >
                            Close
                          </button>
                        </div>
                      )}
                    </div>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      )}

      {activeTab === 'visits' && (
        <div>
          {loadingVisits ? (
            <div className="text-center py-5">
              <div className="spinner-border text-primary" role="status"></div>
              <p className="mt-2 text-muted">Loading visit requests...</p>
            </div>
          ) : visits.length === 0 ? (
            <div className="alert alert-info">No site visit requests received yet.</div>
          ) : (
            <div className="row g-3">
              {visits.map((v) => (
                <div className="col-12" key={v.id}>
                  <div className="card shadow-sm border-0">
                    <div className="card-body">
                      <div className="d-flex flex-wrap justify-content-between align-items-center mb-2 gap-2">
                        <div>
                          <h6 className="fw-bold mb-0">
                            <Link to={`/properties/${v.propertyId}`} className="text-decoration-none">
                              {v.propertyTitle || `Property #${v.propertyId}`}
                            </Link>
                          </h6>
                          <div className="text-muted small">
                            Customer: <strong>{v.customerName}</strong>
                            {v.customerPhone && ` (${v.customerPhone})`}
                          </div>
                        </div>
                        <span
                          className={`badge ${
                            v.status === 'REQUESTED'
                              ? 'bg-warning text-dark'
                              : v.status === 'APPROVED'
                              ? 'bg-success'
                              : v.status === 'REJECTED'
                              ? 'bg-danger'
                              : v.status === 'COMPLETED'
                              ? 'bg-info text-dark'
                              : 'bg-secondary'
                          }`}
                        >
                          {v.status}
                        </span>
                      </div>

                      <p className="mb-1">
                        <strong>Scheduled Slot:</strong> {v.visitDate} at {v.visitTime}
                      </p>
                      {v.notes && (
                        <p className="mb-1 text-muted small">
                          <strong>Customer Notes:</strong> {v.notes}
                        </p>
                      )}
                      {v.listerNotes && (
                        <p className="mb-2 text-muted small">
                          <strong>Your Note:</strong> {v.listerNotes}
                        </p>
                      )}

                      <div className="d-flex flex-wrap gap-2 mt-2">
                        {v.status === 'REQUESTED' && (
                          <>
                            <button
                              className="btn btn-success btn-sm"
                              onClick={() => handleVisitStatus(v.id, 'APPROVED')}
                            >
                              Approve
                            </button>
                            <button
                              className="btn btn-danger btn-sm"
                              onClick={() => handleVisitStatus(v.id, 'REJECTED')}
                            >
                              Reject
                            </button>
                            <button
                              className="btn btn-outline-primary btn-sm"
                              onClick={() => openReschedule(v)}
                            >
                              Reschedule
                            </button>
                          </>
                        )}

                        {v.status === 'APPROVED' && (
                          <>
                            <button
                              className="btn btn-info btn-sm text-white"
                              onClick={() => handleVisitStatus(v.id, 'COMPLETED')}
                            >
                              Mark Completed
                            </button>
                            <button
                              className="btn btn-outline-primary btn-sm"
                              onClick={() => openReschedule(v)}
                            >
                              Reschedule
                            </button>
                            <button
                              className="btn btn-outline-danger btn-sm"
                              onClick={() => handleVisitStatus(v.id, 'REJECTED')}
                            >
                              Reject
                            </button>
                          </>
                        )}
                      </div>

                      {rescheduleTargetId === v.id && (
                        <form
                          onSubmit={(e) => handleRescheduleSubmit(e, v.id)}
                          className="border-top mt-3 pt-3"
                        >
                          <div className="row g-2 align-items-end">
                            <div className="col-sm-3">
                              <label className="form-label small fw-semibold">New Date</label>
                              <input
                                type="date"
                                className="form-control form-control-sm"
                                min={todayDate}
                                value={rescheduleForm.visitDate}
                                onChange={(e) =>
                                  setRescheduleForm({ ...rescheduleForm, visitDate: e.target.value })
                                }
                                required
                              />
                            </div>
                            <div className="col-sm-2">
                              <label className="form-label small fw-semibold">New Time</label>
                              <input
                                type="time"
                                className="form-control form-control-sm"
                                value={rescheduleForm.visitTime}
                                onChange={(e) =>
                                  setRescheduleForm({ ...rescheduleForm, visitTime: e.target.value })
                                }
                                required
                              />
                            </div>
                            <div className="col-sm-4">
                              <label className="form-label small fw-semibold">Note (optional)</label>
                              <input
                                type="text"
                                className="form-control form-control-sm"
                                value={rescheduleForm.listerNotes}
                                onChange={(e) =>
                                  setRescheduleForm({
                                    ...rescheduleForm,
                                    listerNotes: e.target.value,
                                  })
                                }
                                placeholder="Reason for reschedule"
                              />
                            </div>
                            <div className="col-sm-3 d-flex gap-2">
                              <button type="submit" className="btn btn-primary btn-sm">
                                Save & Approve
                              </button>
                              <button
                                type="button"
                                className="btn btn-outline-secondary btn-sm"
                                onClick={() => setRescheduleTargetId(null)}
                              >
                                Cancel
                              </button>
                            </div>
                          </div>
                        </form>
                      )}
                    </div>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      )}

      {activeTab === 'deals' && (
        <div>
          <div className="card shadow-sm border-0 mb-4">
            <div className="card-body p-4">
              <h5 className="fw-bold text-primary mb-3">Record Sale or Rental Deal</h5>
              {properties.filter((p) => p.status === 'AVAILABLE' || p.status === 'RESERVED').length === 0 ? (
                <div className="alert alert-light border mb-0">
                  All of your listed properties are already SOLD or RENTED.
                </div>
              ) : (
                <form onSubmit={handleRecordDeal}>
                  <div className="row g-3">
                    <div className="col-md-6">
                      <label className="form-label small fw-semibold">Property</label>
                      <select
                        className="form-select"
                        value={dealForm.propertyId}
                        onChange={(e) => handleDealPropertySelect(e.target.value)}
                        required
                      >
                        <option value="">-- Select a property --</option>
                        {properties
                          .filter((p) => p.status === 'AVAILABLE' || p.status === 'RESERVED')
                          .map((p) => (
                            <option key={p.id} value={p.id}>
                              {p.title} ({p.listingType} - {p.status})
                            </option>
                          ))}
                      </select>
                    </div>

                    <div className="col-md-3">
                      <label className="form-label small fw-semibold">Customer Email</label>
                      <input
                        type="email"
                        className="form-control"
                        value={dealForm.customerEmail}
                        onChange={(e) => setDealForm({ ...dealForm, customerEmail: e.target.value })}
                        placeholder="customer1@realestate.com"
                        required
                      />
                    </div>

                    <div className="col-md-3">
                      <label className="form-label small fw-semibold">Customer Name (optional)</label>
                      <input
                        type="text"
                        className="form-control"
                        value={dealForm.customerName}
                        onChange={(e) => setDealForm({ ...dealForm, customerName: e.target.value })}
                        placeholder="Auto-filled if registered"
                      />
                    </div>

                    <div className="col-md-4">
                      <label className="form-label small fw-semibold">Final Deal Amount (INR)</label>
                      <input
                        type="number"
                        className="form-control"
                        min="1"
                        value={dealForm.amount}
                        onChange={(e) => setDealForm({ ...dealForm, amount: e.target.value })}
                        required
                      />
                    </div>

                    <div className="col-md-4">
                      <label className="form-label small fw-semibold">Deal Date</label>
                      <input
                        type="date"
                        className="form-control"
                        value={dealForm.dealDate}
                        onChange={(e) => setDealForm({ ...dealForm, dealDate: e.target.value })}
                        required
                      />
                    </div>

                    <div className="col-md-4">
                      <label className="form-label small fw-semibold">Notes (optional)</label>
                      <input
                        type="text"
                        className="form-control"
                        value={dealForm.notes}
                        onChange={(e) => setDealForm({ ...dealForm, notes: e.target.value })}
                        placeholder="Payment / agreement reference"
                      />
                    </div>

                    {(() => {
                      const selected = properties.find(
                        (p) => String(p.id) === String(dealForm.propertyId)
                      );
                      if (selected && selected.listingType === 'RENT') {
                        return (
                          <>
                            <div className="col-md-6">
                              <label className="form-label small fw-semibold">
                                Lease Start Date
                              </label>
                              <input
                                type="date"
                                className="form-control"
                                value={dealForm.leaseStartDate}
                                onChange={(e) =>
                                  setDealForm({ ...dealForm, leaseStartDate: e.target.value })
                                }
                                required
                              />
                            </div>
                            <div className="col-md-6">
                              <label className="form-label small fw-semibold">
                                Lease End Date
                              </label>
                              <input
                                type="date"
                                className="form-control"
                                value={dealForm.leaseEndDate}
                                onChange={(e) =>
                                  setDealForm({ ...dealForm, leaseEndDate: e.target.value })
                                }
                                required
                              />
                            </div>
                          </>
                        );
                      }
                      return null;
                    })()}
                  </div>

                  <button type="submit" className="btn btn-success mt-3" disabled={savingDeal}>
                    {savingDeal ? 'Recording Deal...' : 'Record Deal'}
                  </button>
                </form>
              )}
            </div>
          </div>

          <h5 className="fw-bold mb-3">Recorded Deals ({deals.length})</h5>
          {loadingDeals ? (
            <div className="text-center py-4">
              <div className="spinner-border text-primary" role="status"></div>
            </div>
          ) : deals.length === 0 ? (
            <div className="alert alert-info">No deals recorded yet.</div>
          ) : (
            <div className="row g-3">
              {deals.map((d) => (
                <div className="col-12" key={d.id}>
                  <div className="card shadow-sm border-0">
                    <div className="card-body">
                      <div className="d-flex flex-wrap justify-content-between align-items-center mb-2 gap-2">
                        <h6 className="fw-bold mb-0">
                          <Link to={`/properties/${d.propertyId}`} className="text-decoration-none">
                            {d.propertyTitle || `Property #${d.propertyId}`}
                          </Link>
                        </h6>
                        <span
                          className={`badge ${
                            d.dealType === 'RENT' ? 'bg-info text-dark' : 'bg-danger'
                          }`}
                        >
                          {d.dealType === 'RENT' ? 'RENTED' : 'SOLD'}
                        </span>
                      </div>
                      <p className="mb-1">
                        <strong>Customer:</strong> {d.customerName} ({d.customerEmail})
                      </p>
                      <p className="mb-1">
                        <strong>Amount:</strong> {formatPrice(d.amount, d.dealType)} &middot;{' '}
                        <strong>Deal Date:</strong> {d.dealDate}
                      </p>
                      {d.dealType === 'RENT' && (
                        <p className="mb-1 text-muted small">
                          <strong>Lease Period:</strong> {d.leaseStartDate} to {d.leaseEndDate}
                        </p>
                      )}
                      {d.notes && (
                        <p className="mb-0 text-muted small">
                          <strong>Notes:</strong> {d.notes}
                        </p>
                      )}
                    </div>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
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
