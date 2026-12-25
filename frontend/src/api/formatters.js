export function formatPrice(price, listingType) {
  if (price == null) return '';
  const formatted = new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    maximumFractionDigits: 0,
  }).format(price);

  return listingType === 'RENT' ? `${formatted} / month` : formatted;
}

export function getStatusBadgeClass(status) {
  switch (status) {
    case 'AVAILABLE':
      return 'bg-success';
    case 'RESERVED':
      return 'bg-warning text-dark';
    case 'SOLD':
      return 'bg-danger';
    case 'RENTED':
      return 'bg-info text-dark';
    default:
      return 'bg-secondary';
  }
}
