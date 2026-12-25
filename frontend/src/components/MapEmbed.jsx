import React from 'react';

export default function MapEmbed({ latitude, longitude, title }) {
  if (latitude == null || longitude == null) {
    return (
      <div className="alert alert-secondary mb-0">
        Map coordinates not provided for this property.
      </div>
    );
  }

  const lat = Number(latitude);
  const lon = Number(longitude);
  const delta = 0.008;
  const bbox = `${lon - delta},${lat - delta},${lon + delta},${lat + delta}`;
  const embedUrl = `https://www.openstreetmap.org/export/embed.html?bbox=${bbox}&layer=mapnik&marker=${lat},${lon}`;
  const openUrl = `https://www.openstreetmap.org/?mlat=${lat}&mlon=${lon}#map=16/${lat}/${lon}`;

  return (
    <div>
      <div className="ratio ratio-16x9 rounded overflow-hidden border">
        <iframe
          title={title || 'Property Location Map'}
          src={embedUrl}
          style={{ border: 0 }}
          loading="lazy"
        ></iframe>
      </div>
      <div className="mt-2 small text-muted d-flex justify-content-between">
        <span>
          Coordinates: {lat.toFixed(4)}, {lon.toFixed(4)}
        </span>
        <a href={openUrl} target="_blank" rel="noreferrer">
          Open larger map
        </a>
      </div>
    </div>
  );
}
