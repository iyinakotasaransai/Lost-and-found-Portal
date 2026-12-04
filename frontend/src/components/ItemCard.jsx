import { Calendar, CheckCircle2, MapPin, Trash2 } from 'lucide-react';

const FALLBACK_IMAGE =
  'https://images.unsplash.com/photo-1584438784894-089d6a62b8fa?auto=format&fit=crop&w=800&q=80';

export default function ItemCard({ item, isAdmin, onSelect, onStatusUpdate, onDelete }) {
  return (
    <div className="item-card glass-panel" onClick={() => onSelect(item)}>
      <div className="card-image-wrapper">
        <span className={`status-badge ${item.status === 'OPEN' ? item.type : item.status}`}>
          {item.status === 'OPEN' ? item.type : item.status}
        </span>
        <img
          src={item.imageUrl || FALLBACK_IMAGE}
          alt={item.title}
          className="card-image"
        />
      </div>
      <div className="card-content">
        <div className="card-category">{item.category}</div>
        <h3 className="card-title">{item.title}</h3>
        <p className="card-description">{item.description}</p>

        <div className="card-meta">
          <span className="meta-item">
            <MapPin size={14} />
            {item.location}
          </span>
          <span className="meta-item">
            <Calendar size={14} />
            {new Date(item.eventDate || item.createdAt).toLocaleDateString()}
          </span>
        </div>

        {isAdmin && (
          <div className="admin-card-actions" onClick={(e) => e.stopPropagation()}>
            <button
              className="btn-admin-action resolve"
              onClick={() => onStatusUpdate(item.id, item.status === 'RESOLVED' ? 'OPEN' : 'RESOLVED')}
              title="Toggle status"
            >
              <CheckCircle2 size={13} />
              {item.status === 'RESOLVED' ? 'Reopen' : 'Resolve'}
            </button>
            <button
              className="btn-admin-action delete"
              onClick={(e) => onDelete(item.id, e)}
              title="Delete listing"
            >
              <Trash2 size={13} />
              Delete
            </button>
          </div>
        )}
      </div>
    </div>
  );
}
