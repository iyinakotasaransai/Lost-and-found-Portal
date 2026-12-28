import { CheckCircle2, Shield, Trash2, X } from 'lucide-react';

const FALLBACK_IMAGE =
  'https://images.unsplash.com/photo-1584438784894-089d6a62b8fa?auto=format&fit=crop&w=800&q=80';

export default function ItemDetailModal({ item, isAdmin, onClose, onStatusUpdate, onDelete }) {
  if (!item) return null;

  return (
    <div className="modal-overlay">
      <div className="modal-content glass-panel" style={{ maxWidth: '620px' }}>
        <div className="modal-header">
          <span className={`status-badge modal-status-badge ${item.status === 'OPEN' ? item.type : item.status}`}>
            {item.type} - {item.status}
          </span>
          <button type="button" className="close-btn" aria-label="Close item details" onClick={onClose}><X size={20} /></button>
        </div>

        <h2 className="modal-title" style={{ marginBottom: '0.5rem' }}>{item.title}</h2>
        <div style={{ fontSize: '0.85rem', color: '#60a5fa', marginBottom: '1rem', fontWeight: 600 }}>
          Category: {item.category}
        </div>

        <img
          src={item.imageUrl || FALLBACK_IMAGE}
          alt={item.title}
          style={{ width: '100%', height: '240px', objectFit: 'cover', borderRadius: '12px', marginBottom: '1.25rem' }}
        />

        <p style={{ color: 'var(--text-muted)', marginBottom: '1.25rem' }}>{item.description}</p>

        <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '1rem', marginBottom: '1.5rem', background: '#1a2234', padding: '1rem', borderRadius: '8px' }}>
          <div>
            <div style={{ fontSize: '0.75rem', color: 'var(--text-dim)' }}>LOCATION</div>
            <div style={{ fontWeight: 600 }}>{item.location}</div>
          </div>
          <div>
            <div style={{ fontSize: '0.75rem', color: 'var(--text-dim)' }}>CONTACT</div>
            <div style={{ fontWeight: 600 }}>{item.contactInfo || 'Campus Security'}</div>
          </div>
        </div>

        {isAdmin ? (
          <div className="admin-detail-controls">
            <div className="admin-controls-title">
              <Shield size={16} /> Administrator Moderation Controls
            </div>
            <div className="admin-action-buttons">
              <select
                className="form-select"
                value={item.status}
                onChange={(e) => onStatusUpdate(item.id, e.target.value)}
                style={{ flex: 1 }}
              >
                <option value="OPEN">Status: OPEN</option>
                <option value="UNDER_CLAIM">Status: UNDER CLAIM</option>
                <option value="CLAIMED">Status: CLAIMED</option>
                <option value="RESOLVED">Status: RESOLVED</option>
                <option value="CLOSED">Status: CLOSED</option>
              </select>
              <button
                className="btn-admin-delete"
                onClick={(e) => onDelete(item.id, e)}
              >
                <Trash2 size={16} /> Delete Listing
              </button>
            </div>
          </div>
        ) : item.status === 'OPEN' ? (
          <button
            className="btn-primary"
            style={{ width: '100%', justifyContent: 'center' }}
            onClick={() => onStatusUpdate(item.id, 'RESOLVED')}
          >
            <CheckCircle2 size={18} />
            Mark as Claimed / Reunited
          </button>
        ) : (
          <div style={{ textAlign: 'center', color: '#10b981', fontWeight: 600, padding: '0.5rem' }}>
            ✓ Item Status: {item.status}
          </div>
        )}
      </div>
    </div>
  );
}
