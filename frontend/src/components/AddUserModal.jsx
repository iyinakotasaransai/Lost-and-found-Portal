import { useState } from 'react';
import { X } from 'lucide-react';

const INITIAL_USER_FORM = {
  fullName: '',
  rollNumber: '',
  collegeEmail: '',
  mobileNumber: '',
  password: 'student123',
  role: 'STUDENT',
};

export default function AddUserModal({ onClose, onCreateUser }) {
  const [adminNewUser, setAdminNewUser] = useState(INITIAL_USER_FORM);

  const handleSubmit = async (e) => {
    e.preventDefault();
    const ok = await onCreateUser(adminNewUser);
    if (ok) {
      setAdminNewUser(INITIAL_USER_FORM);
    }
  };

  return (
    <div className="modal-overlay">
      <div className="modal-content glass-panel" style={{ maxWidth: '480px' }}>
        <div className="modal-header">
          <h2 className="modal-title">Add Campus User</h2>
          <button className="close-btn" onClick={onClose}><X size={20} /></button>
        </div>

        <form onSubmit={handleSubmit}>
          <div className="form-group">
            <label className="form-label">Full Name</label>
            <input
              type="text"
              required
              className="form-input"
              placeholder="e.g. Sam Rivera"
              value={adminNewUser.fullName}
              onChange={(e) => setAdminNewUser({ ...adminNewUser, fullName: e.target.value })}
            />
          </div>

          <div className="form-group">
            <label className="form-label">Roll / ID Number</label>
            <input
              type="text"
              required
              className="form-input"
              placeholder="e.g. STU202688"
              value={adminNewUser.rollNumber}
              onChange={(e) => setAdminNewUser({ ...adminNewUser, rollNumber: e.target.value })}
            />
          </div>

          <div className="form-group">
            <label className="form-label">College Email</label>
            <input
              type="email"
              required
              className="form-input"
              placeholder="sam@campus.edu"
              value={adminNewUser.collegeEmail}
              onChange={(e) => setAdminNewUser({ ...adminNewUser, collegeEmail: e.target.value })}
            />
          </div>

          <div className="form-group">
            <label className="form-label">Mobile Phone</label>
            <input
              type="tel"
              required
              className="form-input"
              placeholder="+1 (555) 019-4455"
              value={adminNewUser.mobileNumber}
              onChange={(e) => setAdminNewUser({ ...adminNewUser, mobileNumber: e.target.value })}
            />
          </div>

          <div className="form-group">
            <label className="form-label">Account Role</label>
            <select
              className="form-select"
              value={adminNewUser.role}
              onChange={(e) => setAdminNewUser({ ...adminNewUser, role: e.target.value })}
            >
              <option value="STUDENT">Student</option>
              <option value="FACULTY">Faculty</option>
              <option value="STAFF">Staff</option>
              <option value="ADMIN">Admin</option>
            </select>
          </div>

          <div className="form-group">
            <label className="form-label">Initial Password</label>
            <input
              type="text"
              required
              minLength={8}
              className="form-input"
              placeholder="Minimum 8 characters"
              value={adminNewUser.password}
              onChange={(e) => setAdminNewUser({ ...adminNewUser, password: e.target.value })}
            />
          </div>

          <button type="submit" className="btn-primary btn-block" style={{ marginTop: '1.25rem' }}>
            Create Account
          </button>
        </form>
      </div>
    </div>
  );
}
