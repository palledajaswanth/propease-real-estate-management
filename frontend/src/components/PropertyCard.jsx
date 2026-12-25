import React from 'react';
import { Link } from 'react-router-dom';
import { formatPrice, getStatusBadgeClass } from '../api/formatters';

export default function PropertyCard({ property }) {
  const firstImage =
    property.images && property.images.length > 0
      ? property.images[0].imageUrl
      : null;

  return (
    <div className="card h-100 shadow-sm border-0">
      {firstImage ? (
        <img
          src={firstImage}
          alt={property.title}
          className="card-img-top"
          style={{ height: '190px', objectFit: 'cover' }}
        />
      ) : (
        <div
          className="bg-secondary text-white d-flex align-items-center justify-content-center"
          style={{ height: '190px' }}
        >
          No Image
        </div>
      )}

      <div className="card-body d-flex flex-column">
        <div className="d-flex justify-content-between align-items-center mb-2">
          <span className="badge bg-primary">
            {property.listingType === 'RENT' ? 'FOR RENT' : 'FOR SALE'}
          </span>
          <span className={`badge ${getStatusBadgeClass(property.status)}`}>
            {property.status}
          </span>
        </div>

        <h6 className="card-title fw-bold mb-1">{property.title}</h6>
        <p className="text-muted small mb-2">
          {property.locality}, {property.city}
        </p>

        <div className="mb-2 fw-bold text-primary fs-5">
          {formatPrice(property.price, property.listingType)}
        </div>

        <div className="text-muted small mb-3">
          <span>{property.propertyType}</span>
          {property.bhk > 0 && <span> &middot; {property.bhk} BHK</span>}
          <span> &middot; {property.areaSqft} sq ft</span>
        </div>

        <Link
          to={`/properties/${property.id}`}
          className="btn btn-outline-primary btn-sm mt-auto"
        >
          View Details
        </Link>
      </div>
    </div>
  );
}
