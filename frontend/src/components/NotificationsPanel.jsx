import React from 'react';
import axiosClient from '../api/axiosClient';
import { getErrorMessage } from '../api/errorHelper';

export default function NotificationsPanel({
  notifications,
  loading,
  onReload,
  onError,
}) {
  const unreadCount = notifications.filter((n) => !n.read).length;

  const handleMarkRead = async (id) => {
    try {
      await axiosClient.put(`/api/notifications/${id}/read`);
      await onReload();
    } catch (err) {
      onError(getErrorMessage(err, 'Failed to mark notification as read.'));
    }
  };

  const handleMarkAllRead = async () => {
    try {
      await axiosClient.put('/api/notifications/read-all');
      await onReload();
    } catch (err) {
      onError(getErrorMessage(err, 'Failed to mark notifications as read.'));
    }
  };

  if (loading) {
    return (
      <div className="text-center py-5">
        <div className="spinner-border text-primary" role="status"></div>
        <p className="mt-2 text-muted">Loading notifications...</p>
      </div>
    );
  }

  return (
    <div>
      <div className="d-flex justify-content-between align-items-center mb-3">
        <span className="text-muted small">
          {unreadCount} unread notification{unreadCount === 1 ? '' : 's'}
        </span>
        {unreadCount > 0 && (
          <button className="btn btn-outline-primary btn-sm" onClick={handleMarkAllRead}>
            Mark All Read
          </button>
        )}
      </div>

      {notifications.length === 0 ? (
        <div className="alert alert-info">You have no notifications yet.</div>
      ) : (
        <div className="list-group shadow-sm">
          {notifications.map((n) => (
            <div
              key={n.id}
              className={`list-group-item list-group-item-action ${
                !n.read ? 'bg-light border-start border-primary border-4' : ''
              }`}
            >
              <div className="d-flex flex-wrap justify-content-between align-items-start gap-2">
                <div>
                  <div className="d-flex align-items-center gap-2 mb-1">
                    <span className="badge bg-secondary">{n.type}</span>
                    <strong>{n.title}</strong>
                    {!n.read && <span className="badge bg-primary">New</span>}
                  </div>
                  <p className="mb-1">{n.message}</p>
                  <small className="text-muted">
                    {new Date(n.createdAt).toLocaleString()}
                  </small>
                </div>

                {!n.read && (
                  <button
                    className="btn btn-outline-primary btn-sm"
                    onClick={() => handleMarkRead(n.id)}
                  >
                    Mark Read
                  </button>
                )}
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
