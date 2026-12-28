import { useState } from 'react';
import { AlertCircle, X } from 'lucide-react';
import { DEFAULT_COUNTRY_ISO, getCountryByIso } from '../data/countryCodes';
import {
  formatPhoneNumber,
  isValidComEmail,
  isValidFullName,
  isValidPhoneDigits,
  isValidRollNumber,
  sanitizeFullName,
  sanitizeRollNumber,
} from '../utils/validation';
import PhoneInputGroup from './PhoneInputGroup';

const INITIAL_USER_FORM = {
  fullName: '',
  rollNumber: '',
  collegeEmail: '',
  countryIso: DEFAULT_COUNTRY_ISO,
  phoneDigits: '',
  password: 'student123',
  role: 'STUDENT',
};

export default function AddUserModal({ onClose, onCreateUser }) {
  const [adminNewUser, setAdminNewUser] = useState(INITIAL_USER_FORM);
  const [formError, setFormError] = useState('');

  const handleSubmit = async (e) => {
    e.preventDefault();
    setFormError('');

    if (!isValidFullName(adminNewUser.fullName)) {
      setFormError('Full name must contain only uppercase and lowercase letters (A-Z, a-z).');
      return;
    }
    if (!isValidRollNumber(adminNewUser.rollNumber)) {
      setFormError('Roll number must mix uppercase letters, lowercase letters, and numbers (e.g. Stu2026a).');
      return;
    }
    if (!isValidComEmail(adminNewUser.collegeEmail)) {
      setFormError('Email must be a valid .com address (e.g. sam@campus.com).');
      return;
    }
    if (!isValidPhoneDigits(adminNewUser.phoneDigits)) {
      setFormError('Mobile number must be exactly 10 digits.');
      return;
    }

    const country = getCountryByIso(adminNewUser.countryIso);
    const ok = await onCreateUser({
      fullName: adminNewUser.fullName.trim(),
      rollNumber: adminNewUser.rollNumber.trim(),
      collegeEmail: adminNewUser.collegeEmail.trim(),
      mobileNumber: formatPhoneNumber(country.code, adminNewUser.phoneDigits),
      password: adminNewUser.password,
      role: adminNewUser.role,
    });
    if (ok) {
      setAdminNewUser(INITIAL_USER_FORM);
    }
  };

  return (
    <div className="modal-overlay">
      <div className="modal-content glass-panel" style={{ maxWidth: '480px' }}>
        <div className="modal-header">
          <h2 className="modal-title">Add Campus User</h2>
          <button type="button" className="close-btn" onClick={onClose}><X size={20} /></button>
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
              onChange={(e) => setAdminNewUser({ ...adminNewUser, fullName: sanitizeFullName(e.target.value) })}
            />
            <div className="field-hint">Uppercase and lowercase letters only.</div>
          </div>

          <div className="form-group">
            <label className="form-label">Roll / ID Number</label>
            <input
              type="text"
              required
              className="form-input"
              placeholder="e.g. Stu2026a"
              value={adminNewUser.rollNumber}
              onChange={(e) => setAdminNewUser({ ...adminNewUser, rollNumber: sanitizeRollNumber(e.target.value) })}
            />
            <div className="field-hint">Must mix uppercase letters, lowercase letters, and numbers.</div>
          </div>

          <div className="form-group">
            <label className="form-label">Email Address (.com)</label>
            <input
              type="email"
              required
              className="form-input"
              placeholder="sam@campus.com"
              value={adminNewUser.collegeEmail}
              onChange={(e) => setAdminNewUser({ ...adminNewUser, collegeEmail: e.target.value })}
            />
          </div>

          <div className="form-group">
            <label className="form-label">Mobile Phone</label>
            <PhoneInputGroup
              countryIso={adminNewUser.countryIso}
              phoneDigits={adminNewUser.phoneDigits}
              onCountryChange={(countryIso) => setAdminNewUser({ ...adminNewUser, countryIso })}
              onDigitsChange={(phoneDigits) => setAdminNewUser({ ...adminNewUser, phoneDigits })}
              ariaLabelPrefix="User mobile"
            />
            <div className="field-hint">Select country code and enter exactly 10 digits.</div>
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

          {formError && (
            <div className="auth-alert error" style={{ marginBottom: '0.75rem' }}>
              <AlertCircle size={16} />
              <span>{formError}</span>
            </div>
          )}

          <button type="submit" className="btn-primary btn-block" style={{ marginTop: '1.25rem' }}>
            Create Account
          </button>
        </form>
      </div>
    </div>
  );
}
