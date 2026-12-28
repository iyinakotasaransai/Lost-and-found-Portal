import { useEffect, useState } from 'react';
import {
  AlertCircle,
  ArrowRight,
  Camera,
  Check,
  ChevronRight,
  Compass,
  Download,
  FileText,
  Key,
  Lock,
  Mail,
  Phone,
  Shield,
  ShieldCheck,
  Sparkles,
  User,
  UserCheck,
  UserPlus,
} from 'lucide-react';
import { api } from '../api/client';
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

const INITIAL_REG_DATA = {
  fullName: '',
  rollNumber: '',
  collegeEmail: '',
  countryIso: DEFAULT_COUNTRY_ISO,
  phoneDigits: '',
  password: '',
  confirmPassword: '',
};

export default function AuthGateway({
  toastMsg,
  showToast,
  onAuthenticated,
  canInstall,
  onInstallApp,
}) {
  const [authMode, setAuthMode] = useState('LOGIN');
  const [loginIdentifier, setLoginIdentifier] = useState('');
  const [loginPassword, setLoginPassword] = useState('');
  const [authError, setAuthError] = useState('');
  const [demoLoginEnabled, setDemoLoginEnabled] = useState(false);

  const [regStep, setRegStep] = useState(1);
  const [regData, setRegData] = useState(INITIAL_REG_DATA);
  const [demoOtp, setDemoOtp] = useState('');
  const [enteredOtp, setEnteredOtp] = useState('');
  const [verificationToken, setVerificationToken] = useState('');
  const [otpSentNotification, setOtpSentNotification] = useState('');
  const [isSubmitting, setIsSubmitting] = useState(false);

  useEffect(() => {
    let cancelled = false;
    api
      .get('/auth/config')
      .then((res) => {
        if (!cancelled) {
          setDemoLoginEnabled(Boolean(res.data?.demoLoginEnabled));
        }
      })
      .catch(() => {
        if (!cancelled) {
          setDemoLoginEnabled(false);
        }
      });
    return () => {
      cancelled = true;
    };
  }, []);

  const fillPreset = (role) => {
    setAuthError('');
    if (role === 'ADMIN') {
      setLoginIdentifier('admin@campus.com');
      setLoginPassword('admin123');
    } else {
      setLoginIdentifier('Stu2026');
      setLoginPassword('student123');
    }
  };

  const handleLoginSubmit = async (e) => {
    e.preventDefault();
    setAuthError('');
    setIsSubmitting(true);

    try {
      const res = await api.post('/auth/login', {
        identifier: loginIdentifier.trim(),
        password: loginPassword,
      });
      const user = res.data;
      setLoginPassword('');
      onAuthenticated(user, `Welcome back, ${user.fullName} (${user.role})!`);
    } catch (err) {
      setAuthError(
        err.response?.data?.error ||
          'Unable to sign in. Please verify your credentials and ensure the backend server is running.'
      );
    } finally {
      setIsSubmitting(false);
    }
  };

  const formattedRegPhone = () => {
    const country = getCountryByIso(regData.countryIso);
    return formatPhoneNumber(country.code, regData.phoneDigits);
  };

  const handleSendOtp = async (e) => {
    e.preventDefault();
    setAuthError('');

    if (!isValidFullName(regData.fullName)) {
      setAuthError('Full name must contain only uppercase and lowercase letters (A-Z, a-z).');
      return;
    }
    if (!isValidRollNumber(regData.rollNumber)) {
      setAuthError('Roll number must mix uppercase letters, lowercase letters, and numbers (e.g. Cs2026a).');
      return;
    }
    if (!isValidComEmail(regData.collegeEmail)) {
      setAuthError('Email must be a valid .com address (e.g. jordan@campus.com).');
      return;
    }
    if (!isValidPhoneDigits(regData.phoneDigits)) {
      setAuthError('Mobile number must be exactly 10 digits.');
      return;
    }

    const mobileNumber = formattedRegPhone();
    setIsSubmitting(true);
    try {
      const res = await api.post('/auth/otp/send', {
        collegeEmail: regData.collegeEmail.trim(),
        mobileNumber,
      });
      const serverDemoOtp = res.data?.demoOtp || '';
      setDemoOtp(serverDemoOtp);
      setVerificationToken('');
      setEnteredOtp('');
      setRegStep(2);
      setOtpSentNotification(
        res.data?.message || `Verification OTP sent to ${mobileNumber} and ${regData.collegeEmail}`
      );
      if (serverDemoOtp) {
        showToast(`Demo SMS OTP for ${mobileNumber}: [ ${serverDemoOtp} ]`);
      } else {
        showToast(`Verification code sent to ${mobileNumber}`);
      }
    } catch (err) {
      setAuthError(err.response?.data?.error || 'Failed to send verification code.');
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleVerifyOtp = async (e) => {
    e.preventDefault();
    setAuthError('');
    setIsSubmitting(true);

    try {
      const res = await api.post('/auth/otp/verify', {
        collegeEmail: regData.collegeEmail.trim(),
        mobileNumber: formattedRegPhone(),
        otp: enteredOtp.trim(),
      });
      setVerificationToken(res.data.verificationToken);
      setRegStep(3);
      showToast('Mobile number & Email verified successfully!');
    } catch (err) {
      setAuthError(err.response?.data?.error || 'Incorrect verification code. Please try again.');
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleFinalizeRegistration = async (e) => {
    e.preventDefault();
    setAuthError('');

    if (regData.password.length < 8) {
      setAuthError('Password must be at least 8 characters.');
      return;
    }
    if (regData.password !== regData.confirmPassword) {
      setAuthError('Passwords do not match.');
      return;
    }

    setIsSubmitting(true);
    try {
      const res = await api.post('/users/register', {
        fullName: regData.fullName.trim(),
        rollNumber: regData.rollNumber.trim(),
        collegeEmail: regData.collegeEmail.trim(),
        mobileNumber: formattedRegPhone(),
        password: regData.password,
        verificationToken,
      });
      const user = res.data;
      setRegStep(1);
      setRegData(INITIAL_REG_DATA);
      setDemoOtp('');
      setEnteredOtp('');
      setVerificationToken('');
      onAuthenticated(user, `Account created and verified! Welcome ${user.fullName}.`);
    } catch (err) {
      setAuthError(
        err.response?.data?.error ||
          'Registration failed. Please ensure the backend server is running and try again.'
      );
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <div className="gateway-root">
      {toastMsg && (
        <div className="toast-notification">
          <Sparkles size={16} color="#60a5fa" />
          <span>{toastMsg}</span>
        </div>
      )}

      <header className="navbar gateway-navbar">
        <div className="nav-brand">
          <div className="brand-icon">
            <Compass size={24} color="#fff" />
          </div>
          <span>CampusReclaim</span>
        </div>
        <div style={{ display: 'flex', alignItems: 'center', gap: '0.75rem', flexWrap: 'wrap' }}>
          {canInstall && (
            <button type="button" className="btn-secondary" onClick={onInstallApp}>
              <Download size={16} />
              <span>Install App</span>
            </button>
          )}
          <div className="portal-badge-pill">
            <ShieldCheck size={16} color="#10b981" />
            <span>Official Campus Portal</span>
          </div>
        </div>
      </header>

      <div className="gateway-container">
        <div className="gateway-hero-panel glass-panel">
          <div className="hero-img-box">
            <img
              src="/campus_portal_hero.jpg"
              alt="Campus Lost and Found Portal"
              className="portal-banner-img"
            />
            <div className="hero-img-overlay">
              <span className="live-secure-badge">
                <Shield size={14} /> Encrypted &amp; Verified Campus Network
              </span>
            </div>
          </div>

          <div className="gateway-hero-info">
            <h1 className="gateway-title">Campus Lost &amp; Found Portal</h1>
            <p className="gateway-subtitle">
              A unified, authenticated platform for reporting, tracing, and claiming lost property across campus. Protected with dual-factor student verification and administrative audit controls.
            </p>

            <div className="portal-features-row">
              <div className="feat-pill">
                <Camera size={16} color="#60a5fa" />
                <span>Live Camera Verification</span>
              </div>
              <div className="feat-pill">
                <Phone size={16} color="#10b981" />
                <span>Server-Verified OTP Security</span>
              </div>
              <div className="feat-pill">
                <Shield size={16} color="#8b5cf6" />
                <span>Single Admin Moderation</span>
              </div>
            </div>
          </div>
        </div>

        <div className="gateway-auth-panel glass-panel">
          <div className="auth-card-header">
            <div className="auth-tab-switch">
              <button
                className={`auth-mode-tab ${authMode === 'LOGIN' ? 'active' : ''}`}
                onClick={() => { setAuthMode('LOGIN'); setAuthError(''); setRegStep(1); }}
              >
                <Key size={16} /> Sign In
              </button>
              <button
                className={`auth-mode-tab ${authMode === 'REGISTER' ? 'active' : ''}`}
                onClick={() => { setAuthMode('REGISTER'); setAuthError(''); setRegStep(1); }}
              >
                <UserPlus size={16} /> New Student Registration
              </button>
            </div>
          </div>

          {authMode === 'LOGIN' ? (
            <form onSubmit={handleLoginSubmit} className="gateway-form">
              <div className="form-legend">
                <h3>Log in to access listings</h3>
                <p>Sign in with your Roll Number or registered .com email address.</p>
              </div>

              {demoLoginEnabled && (
                <div className="demo-credentials-box">
                  <div className="demo-credentials-label">⚡ Main &amp; Demo Accounts (Roll Number or Email):</div>
                  <div className="demo-btn-row">
                    <button
                      type="button"
                      className="btn-demo-fill admin"
                      onClick={() => fillPreset('ADMIN')}
                    >
                      <Shield size={14} /> Main Admin (Admin001)
                    </button>
                    <button
                      type="button"
                      className="btn-demo-fill student"
                      onClick={() => fillPreset('STUDENT')}
                    >
                      <UserCheck size={14} /> Student (Stu2026)
                    </button>
                  </div>
                  <div className="demo-credentials-hint">
                    Main Admin: <code>Admin001</code> / <code>admin@campus.com</code> • Student: <code>Stu2026</code> / <code>student@campus.com</code>
                  </div>
                </div>
              )}

              <div className="form-group">
                <label className="form-label">
                  <Mail size={14} /> Roll Number or Email (.com)
                </label>
                <input
                  type="text"
                  required
                  className="form-input"
                  placeholder="e.g. Admin001 or admin@campus.com"
                  value={loginIdentifier}
                  onChange={(e) => setLoginIdentifier(e.target.value)}
                />
              </div>

              <div className="form-group">
                <label className="form-label">
                  <Lock size={14} /> Password
                </label>
                <input
                  type="password"
                  required
                  className="form-input"
                  placeholder="••••••••"
                  value={loginPassword}
                  onChange={(e) => setLoginPassword(e.target.value)}
                />
              </div>

              {authError && (
                <div className="auth-alert error">
                  <AlertCircle size={16} />
                  <span>{authError}</span>
                </div>
              )}

              <button type="submit" disabled={isSubmitting} className="btn-primary btn-block">
                <span>{isSubmitting ? 'Signing In...' : 'Enter Portal'}</span>
                <ArrowRight size={18} />
              </button>
            </form>
          ) : (
            <div className="registration-flow">
              <div className="step-indicator-bar">
                <div className={`step-circle ${regStep >= 1 ? 'active' : ''}`}>1</div>
                <div className={`step-line ${regStep >= 2 ? 'active' : ''}`}></div>
                <div className={`step-circle ${regStep >= 2 ? 'active' : ''}`}>2</div>
                <div className={`step-line ${regStep >= 3 ? 'active' : ''}`}></div>
                <div className={`step-circle ${regStep >= 3 ? 'active' : ''}`}>3</div>
              </div>

              {regStep === 1 && (
                <form onSubmit={handleSendOtp} className="gateway-form">
                  <div className="form-legend">
                    <h3>Step 1: Student Details</h3>
                    <p>Enter your student identity and mobile number for verification.</p>
                  </div>

                  <div className="form-group">
                    <label className="form-label"><User size={14} /> Full Name</label>
                    <input
                      type="text"
                      required
                      className="form-input"
                      placeholder="e.g. Jordan Miller"
                      value={regData.fullName}
                      onChange={(e) => setRegData({ ...regData, fullName: sanitizeFullName(e.target.value) })}
                    />
                    <div className="field-hint">Uppercase and lowercase letters only.</div>
                  </div>

                  <div className="form-group">
                    <label className="form-label"><FileText size={14} /> Campus Roll / ID Number</label>
                    <input
                      type="text"
                      required
                      className="form-input"
                      placeholder="e.g. Cs2026a"
                      value={regData.rollNumber}
                      onChange={(e) => setRegData({ ...regData, rollNumber: sanitizeRollNumber(e.target.value) })}
                    />
                    <div className="field-hint">Must mix uppercase letters, lowercase letters, and numbers (e.g. Cs2026a).</div>
                  </div>

                  <div className="form-group">
                    <label className="form-label"><Mail size={14} /> Email Address (.com)</label>
                    <input
                      type="email"
                      required
                      className="form-input"
                      placeholder="jordan@campus.com"
                      value={regData.collegeEmail}
                      onChange={(e) => setRegData({ ...regData, collegeEmail: e.target.value })}
                    />
                  </div>

                  <div className="form-group">
                    <label className="form-label"><Phone size={14} /> Mobile Phone Number</label>
                    <PhoneInputGroup
                      countryIso={regData.countryIso}
                      phoneDigits={regData.phoneDigits}
                      onCountryChange={(countryIso) => setRegData({ ...regData, countryIso })}
                      onDigitsChange={(phoneDigits) => setRegData({ ...regData, phoneDigits })}
                      ariaLabelPrefix="Registration mobile"
                    />
                    <div className="field-hint">Select country code and enter exactly 10 digits.</div>
                  </div>

                  {authError && (
                    <div className="auth-alert error">
                      <AlertCircle size={16} />
                      <span>{authError}</span>
                    </div>
                  )}

                  <button type="submit" disabled={isSubmitting} className="btn-primary btn-block">
                    <span>{isSubmitting ? 'Sending OTP...' : 'Send Mobile Verification OTP'}</span>
                    <ChevronRight size={18} />
                  </button>
                </form>
              )}

              {regStep === 2 && (
                <form onSubmit={handleVerifyOtp} className="gateway-form">
                  <div className="form-legend">
                    <h3>Step 2: Mobile OTP Verification</h3>
                    <p>{otpSentNotification}</p>
                  </div>

                  {demoOtp && (
                    <div className="otp-simulation-callout">
                      <div className="otp-callout-header">
                        <Sparkles size={14} color="#60a5fa" />
                        <span>Demo SMS Code</span>
                      </div>
                      <div className="otp-simulated-code">
                        Your verification code is: <strong>{demoOtp}</strong>
                      </div>
                    </div>
                  )}

                  <div className="form-group">
                    <label className="form-label"><Key size={14} /> Enter 6-Digit OTP Code</label>
                    <input
                      type="text"
                      inputMode="numeric"
                      required
                      maxLength={6}
                      className="form-input otp-digit-input"
                      placeholder="• • • • • •"
                      value={enteredOtp}
                      onChange={(e) => setEnteredOtp(e.target.value.replace(/\D/g, '').slice(0, 6))}
                    />
                  </div>

                  {authError && (
                    <div className="auth-alert error">
                      <AlertCircle size={16} />
                      <span>{authError}</span>
                    </div>
                  )}

                  <div className="btn-row">
                    <button
                      type="button"
                      className="btn-secondary"
                      onClick={() => { setRegStep(1); setAuthError(''); }}
                    >
                      Back
                    </button>
                    <button
                      type="submit"
                      disabled={isSubmitting}
                      className="btn-primary"
                      style={{ flex: 2, justifyContent: 'center' }}
                    >
                      <span>{isSubmitting ? 'Verifying...' : 'Verify OTP'}</span>
                      <Check size={18} />
                    </button>
                  </div>
                </form>
              )}

              {regStep === 3 && (
                <form onSubmit={handleFinalizeRegistration} className="gateway-form">
                  <div className="form-legend">
                    <h3>Step 3: Create Password</h3>
                    <p>Set a password (minimum 8 characters) for future logins.</p>
                  </div>

                  <div className="form-group">
                    <label className="form-label"><Lock size={14} /> Choose Password</label>
                    <input
                      type="password"
                      required
                      minLength={8}
                      className="form-input"
                      placeholder="Minimum 8 characters"
                      value={regData.password}
                      onChange={(e) => setRegData({ ...regData, password: e.target.value })}
                    />
                  </div>

                  <div className="form-group">
                    <label className="form-label"><Lock size={14} /> Confirm Password</label>
                    <input
                      type="password"
                      required
                      minLength={8}
                      className="form-input"
                      placeholder="••••••••"
                      value={regData.confirmPassword}
                      onChange={(e) => setRegData({ ...regData, confirmPassword: e.target.value })}
                    />
                  </div>

                  {authError && (
                    <div className="auth-alert error">
                      <AlertCircle size={16} />
                      <span>{authError}</span>
                    </div>
                  )}

                  <button type="submit" disabled={isSubmitting} className="btn-primary btn-block">
                    <span>{isSubmitting ? 'Creating Account...' : 'Complete Registration & Enter'}</span>
                    <ShieldCheck size={18} />
                  </button>
                </form>
              )}
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
