import { useState, useEffect, useRef } from 'react';
import axios from 'axios';
import { 
  Search, PlusCircle, MapPin, Calendar, 
  CheckCircle2, X, Filter, UserCheck, Compass,
  Camera, CameraOff, RefreshCw, Upload,
  Shield, LogOut, Trash2, Sparkles, Key, AlertCircle,
  Phone, Mail, User, Lock, ArrowRight, ShieldCheck,
  Check, Users, Layers, UserPlus, FileText, ChevronRight
} from 'lucide-react';
import './App.css';

const api = axios.create({
  baseURL: '/api',
  withCredentials: true
});

function App() {
  // Session User
  const [currentUser, setCurrentUser] = useState(() => {
    try {
      const saved = localStorage.getItem('campus_user');
      return saved ? JSON.parse(saved) : null;
    } catch {
      return null;
    }
  });

  // Items & Users Data
  const [items, setItems] = useState([]);
  const [userList, setUserList] = useState([]);

  // Student & Admin Navigation Views
  // For Student: 'BROWSE', 'MY_ITEMS'
  // For Admin: 'ALL_ITEMS', 'USER_MANAGEMENT'
  const [activeTab, setActiveTab] = useState('BROWSE');

  // Filters & Search
  const [activeType, setActiveType] = useState('ALL'); // ALL, LOST, FOUND
  const [activeCategory, setActiveCategory] = useState('ALL');
  const [searchQuery, setSearchQuery] = useState('');

  // Modals & Popups
  const [showReportModal, setShowReportModal] = useState(false);
  const [selectedItem, setSelectedItem] = useState(null);
  const [showAddUserModal, setShowAddUserModal] = useState(false);

  // Toast Notification
  const [toastMsg, setToastMsg] = useState('');
  const showToast = (msg) => {
    setToastMsg(msg);
    setTimeout(() => setToastMsg(''), 4000);
  };

  // Auth Gate Form State
  const [authMode, setAuthMode] = useState('LOGIN'); // 'LOGIN' or 'REGISTER'
  const [loginIdentifier, setLoginIdentifier] = useState('');
  const [loginPassword, setLoginPassword] = useState('');
  const [authError, setAuthError] = useState('');

  // Registration Multi-Step with Mobile OTP
  // Step 1: Input details -> Step 2: Verify Mobile OTP -> Step 3: Set Password
  const [regStep, setRegStep] = useState(1);
  const [regData, setRegData] = useState({
    fullName: '',
    rollNumber: '',
    collegeEmail: '',
    mobileNumber: '',
    password: '',
    confirmPassword: ''
  });
  const [generatedOtp, setGeneratedOtp] = useState('');
  const [enteredOtp, setEnteredOtp] = useState('');
  const [otpSentNotification, setOtpSentNotification] = useState('');

  // Admin New User Creation Form
  const [adminNewUser, setAdminNewUser] = useState({
    fullName: '',
    rollNumber: '',
    collegeEmail: '',
    mobileNumber: '',
    password: 'student123',
    role: 'STUDENT'
  });

  // Report Item Form State
  const [newItem, setNewItem] = useState({
    title: '',
    description: '',
    type: 'LOST',
    category: 'ELECTRONICS',
    location: '',
    contactInfo: '',
    imageUrl: ''
  });

  // Live Camera State
  const [isCameraActive, setIsCameraActive] = useState(false);
  const [cameraError, setCameraError] = useState('');
  const videoRef = useRef(null);
  const streamRef = useRef(null);

  // Verify active backend session on mount
  useEffect(() => {
    let cancelled = false;
    const syncSession = async () => {
      try {
        const res = await api.get('/auth/me');
        if (!cancelled) {
          setCurrentUser(res.data);
          localStorage.setItem('campus_user', JSON.stringify(res.data));
        }
      } catch (err) {
        if (!cancelled && err.response?.status === 401) {
          setCurrentUser(null);
          localStorage.removeItem('campus_user');
        }
      }
    };
    syncSession();
    return () => {
      cancelled = true;
    };
  }, []);

  // Update default active tab and load authorized data on user change
  useEffect(() => {
    if (currentUser?.role === 'ADMIN') {
      setActiveTab('ALL_ITEMS');
      fetchBackendItems();
      fetchBackendUsers();
    } else if (currentUser) {
      setActiveTab('BROWSE');
      setUserList([]);
      fetchBackendItems();
    } else {
      setItems([]);
      setUserList([]);
    }
  }, [currentUser]);

  // Clean camera on unmount or modal close
  useEffect(() => {
    if (!showReportModal) {
      stopCamera();
    }
  }, [showReportModal]);

  const handleSessionExpired = (err) => {
    if (err?.response?.status === 401) {
      setCurrentUser(null);
      localStorage.removeItem('campus_user');
      setSelectedItem(null);
      showToast('Session expired. Please sign in again.');
      return true;
    }
    return false;
  };

  const fetchBackendItems = async () => {
    try {
      const res = await api.get('/items');
      setItems(Array.isArray(res.data) ? res.data : []);
    } catch (err) {
      handleSessionExpired(err);
    }
  };

  const fetchBackendUsers = async () => {
    try {
      const res = await api.get('/users');
      setUserList(Array.isArray(res.data) ? res.data : []);
    } catch (err) {
      handleSessionExpired(err);
    }
  };

  // Camera Handlers
  const startCamera = async () => {
    setCameraError('');
    try {
      const stream = await navigator.mediaDevices.getUserMedia({
        video: { width: { ideal: 1280 }, height: { ideal: 720 }, facingMode: 'environment' }
      });
      streamRef.current = stream;
      if (videoRef.current) {
        videoRef.current.srcObject = stream;
      }
      setIsCameraActive(true);
    } catch (err) {
      console.error("Camera access error:", err);
      setCameraError("Camera access denied or unavailable. Please enable permissions or upload a photo.");
    }
  };

  const stopCamera = () => {
    if (streamRef.current) {
      streamRef.current.getTracks().forEach(track => track.stop());
      streamRef.current = null;
    }
    setIsCameraActive(false);
  };

  const captureLivePhoto = () => {
    if (videoRef.current) {
      const video = videoRef.current;
      const canvas = document.createElement('canvas');
      canvas.width = video.videoWidth || 640;
      canvas.height = video.videoHeight || 480;
      const ctx = canvas.getContext('2d');
      ctx.drawImage(video, 0, 0, canvas.width, canvas.height);
      const dataUrl = canvas.toDataURL('image/jpeg', 0.85);
      setNewItem(prev => ({ ...prev, imageUrl: dataUrl }));
      stopCamera();
    }
  };

  const removeImage = () => {
    setNewItem(prev => ({ ...prev, imageUrl: '' }));
    stopCamera();
  };

  const handleImageFileChange = (e) => {
    const file = e.target.files[0];
    if (file) {
      if (file.size > 5 * 1024 * 1024) {
        alert("Image size should be less than 5MB");
        return;
      }
      const reader = new FileReader();
      reader.onloadend = () => {
        setNewItem(prev => ({ ...prev, imageUrl: reader.result }));
      };
      reader.readAsDataURL(file);
    }
  };

  // Auth: Log In
  const handleLoginSubmit = async (e) => {
    e.preventDefault();
    setAuthError('');

    try {
      const res = await api.post('/auth/login', {
        identifier: loginIdentifier.trim(),
        password: loginPassword
      });
      const user = res.data;
      setCurrentUser(user);
      localStorage.setItem('campus_user', JSON.stringify(user));
      setLoginPassword('');
      showToast(`Welcome back, ${user.fullName} (${user.role})!`);
    } catch (err) {
      setAuthError(
        err.response?.data?.error ||
        'Unable to sign in. Please verify your credentials and ensure the backend server is running.'
      );
    }
  };

  // Auth: Registration Step 1 -> Request Mobile OTP
  const handleSendOtp = (e) => {
    e.preventDefault();
    setAuthError('');

    if (!regData.fullName || !regData.rollNumber || !regData.collegeEmail || !regData.mobileNumber) {
      setAuthError("Please fill in all details including mobile number and college email.");
      return;
    }

    // Generate random 6-digit OTP
    const code = Math.floor(100000 + Math.random() * 900000).toString();
    setGeneratedOtp(code);
    setRegStep(2);
    setOtpSentNotification(`Verification OTP sent to ${regData.mobileNumber} and ${regData.collegeEmail}`);
    showToast(`📱 SMS OTP Sent to ${regData.mobileNumber}: [ ${code} ]`);
  };

  // Auth: Registration Step 2 -> Verify OTP
  const handleVerifyOtp = (e) => {
    e.preventDefault();
    setAuthError('');

    if (!generatedOtp || enteredOtp.trim() !== generatedOtp.trim()) {
      setAuthError("Incorrect verification code. Please check the SMS code and try again.");
      return;
    }

    setRegStep(3);
    setAuthError('');
    showToast("Mobile number & Email verified successfully!");
  };

  // Auth: Registration Step 3 -> Set Password & Finalize Account
  const handleFinalizeRegistration = async (e) => {
    e.preventDefault();
    setAuthError('');

    if (regData.password.length < 4) {
      setAuthError("Password must be at least 4 characters.");
      return;
    }
    if (regData.password !== regData.confirmPassword) {
      setAuthError("Passwords do not match.");
      return;
    }

    const payload = {
      fullName: regData.fullName,
      rollNumber: regData.rollNumber,
      collegeEmail: regData.collegeEmail,
      mobileNumber: regData.mobileNumber,
      password: regData.password
    };

    try {
      const res = await api.post('/users/register', payload);
      const user = res.data;
      setCurrentUser(user);
      localStorage.setItem('campus_user', JSON.stringify(user));
      showToast(`Account created and verified! Welcome ${user.fullName}.`);
      setRegStep(1);
      setRegData({
        fullName: '',
        rollNumber: '',
        collegeEmail: '',
        mobileNumber: '',
        password: '',
        confirmPassword: ''
      });
      setGeneratedOtp('');
      setEnteredOtp('');
    } catch (err) {
      setAuthError(
        err.response?.data?.error ||
        'Registration failed. Please ensure the backend server is running and try again.'
      );
    }
  };

  // Fill Preset Credentials for quick demo
  const fillPreset = (role) => {
    setAuthError('');
    if (role === 'ADMIN') {
      setLoginIdentifier('admin@campus.edu');
      setLoginPassword('admin123');
    } else {
      setLoginIdentifier('student@campus.edu');
      setLoginPassword('student123');
    }
  };

  const handleLogout = async () => {
    try {
      await api.post('/auth/logout');
    } catch {
      // Ignore network errors when clearing local session
    }
    setCurrentUser(null);
    setItems([]);
    setUserList([]);
    setSelectedItem(null);
    localStorage.removeItem('campus_user');
    showToast("Signed out. All data is securely locked.");
  };

  const openReportModal = () => {
    setNewItem({
      title: '',
      description: '',
      type: 'LOST',
      category: 'ELECTRONICS',
      location: '',
      contactInfo: currentUser ? `${currentUser.mobileNumber || ''} / ${currentUser.collegeEmail}` : '',
      imageUrl: ''
    });
    setShowReportModal(true);
  };

  // Report Item Submit (Live Camera Image / Details)
  const handleReportSubmit = async (e) => {
    e.preventDefault();

    const reportPayload = {
      ...newItem,
      userEmail: currentUser ? currentUser.collegeEmail : 'anonymous@campus.edu',
      contactInfo: newItem.contactInfo || (currentUser ? `${currentUser.mobileNumber || ''} / ${currentUser.collegeEmail}` : ''),
      eventDate: new Date().toISOString().slice(0, 19)
    };

    try {
      const res = await api.post('/items', reportPayload);
      setItems(prev => [res.data, ...prev]);
      showToast("Listing published successfully!");
      setShowReportModal(false);
      stopCamera();
      setNewItem({
        title: '',
        description: '',
        type: 'LOST',
        category: 'ELECTRONICS',
        location: '',
        contactInfo: '',
        imageUrl: ''
      });
    } catch (err) {
      if (!handleSessionExpired(err)) {
        alert("Failed to submit item: " + (err.response?.data?.error || "Server error"));
      }
    }
  };

  // Item Status Update (Admin or Item Owner)
  const handleStatusUpdate = async (itemId, newStatus) => {
    try {
      const res = await api.patch(`/items/${itemId}/status`, { status: newStatus });
      const updated = res.data;
      setItems(prev => prev.map(i => i.id === itemId ? updated : i));
      if (selectedItem?.id === itemId) setSelectedItem(updated);
      showToast(`Listing status updated to: ${updated.status}`);
    } catch (err) {
      if (!handleSessionExpired(err)) {
        alert("Failed to update status: " + (err.response?.data?.error || "Server error"));
      }
    }
  };

  // Admin Delete Item
  const handleDeleteItem = async (itemId, e) => {
    if (e) e.stopPropagation();
    if (!window.confirm("Admin Action: Delete this listing permanently?")) return;

    try {
      await api.delete(`/items/${itemId}`);
      setItems(prev => prev.filter(i => i.id !== itemId));
      if (selectedItem && selectedItem.id === itemId) setSelectedItem(null);
      showToast("Listing permanently removed by Admin.");
    } catch (err) {
      if (!handleSessionExpired(err)) {
        alert("Failed to delete item: " + (err.response?.data?.error || "Server error"));
      }
    }
  };

  // Admin Delete User Account
  const handleDeleteUser = async (userId) => {
    if (!window.confirm("Admin Action: Delete this student account permanently?")) return;

    try {
      await api.delete(`/users/${userId}`);
      setUserList(prev => prev.filter(u => u.id !== userId));
      showToast("Student account removed by Admin.");
    } catch (err) {
      if (!handleSessionExpired(err)) {
        alert("Failed to delete user: " + (err.response?.data?.error || "Server error"));
      }
    }
  };

  // Admin Toggle User Status
  const handleToggleUserStatus = async (user) => {
    const nextStatus = user.status === 'ACTIVE' ? 'PENDING_APPROVAL' : 'ACTIVE';
    try {
      const res = await api.patch(`/users/${user.id}/status`, {
        status: nextStatus,
        verifiedBadge: nextStatus === 'ACTIVE'
      });
      setUserList(prev => prev.map(u => u.id === user.id ? res.data : u));
      showToast(`User ${user.fullName} is now ${nextStatus}`);
    } catch (err) {
      if (!handleSessionExpired(err)) {
        alert("Failed to update user status: " + (err.response?.data?.error || "Server error"));
      }
    }
  };

  // Admin Create New User
  const handleAdminCreateUser = async (e) => {
    e.preventDefault();
    try {
      const res = await api.post('/users', adminNewUser);
      setUserList(prev => [...prev, res.data]);
      showToast(`Created account for ${res.data.fullName}`);
      setShowAddUserModal(false);
      setAdminNewUser({
        fullName: '',
        rollNumber: '',
        collegeEmail: '',
        mobileNumber: '',
        password: 'student123',
        role: 'STUDENT'
      });
    } catch (err) {
      if (!handleSessionExpired(err)) {
        alert("Cannot create account: " + (err.response?.data?.error || "Server error"));
      }
    }
  };

  // Items Filter Logic
  const displayItems = items.filter(item => {
    // If Student in "MY_ITEMS" tab: show only their items
    if (currentUser?.role === 'STUDENT' && activeTab === 'MY_ITEMS') {
      const matchOwner = (item.userEmail && item.userEmail.toLowerCase() === currentUser.collegeEmail.toLowerCase()) ||
                         (item.contactInfo && item.contactInfo.includes(currentUser.collegeEmail));
      if (!matchOwner) return false;
    }

    const matchesType = activeType === 'ALL' || item.type === activeType;
    const matchesCategory = activeCategory === 'ALL' || item.category === activeCategory;
    const matchesSearch = searchQuery === '' || 
      item.title.toLowerCase().includes(searchQuery.toLowerCase()) ||
      item.location.toLowerCase().includes(searchQuery.toLowerCase()) ||
      item.description.toLowerCase().includes(searchQuery.toLowerCase());
    return matchesType && matchesCategory && matchesSearch;
  });

  const myPostedCount = currentUser?.role === 'STUDENT' 
    ? items.filter(item => (item.userEmail && item.userEmail.toLowerCase() === currentUser.collegeEmail.toLowerCase()) || (item.contactInfo && item.contactInfo.includes(currentUser.collegeEmail))).length 
    : 0;

  const totalLost = items.filter(i => i.type === 'LOST').length;
  const totalFound = items.filter(i => i.type === 'FOUND').length;
  const totalResolved = items.filter(i => i.status === 'RESOLVED' || i.status === 'CLAIMED').length;

  // ==========================================
  // VIEW 1: GATEWAY LANDING PAGE (NOT LOGGED IN)
  // ==========================================
  if (!currentUser) {
    return (
      <div className="gateway-root">
        {/* Toast Notification */}
        {toastMsg && (
          <div className="toast-notification">
            <Sparkles size={16} color="#60a5fa" />
            <span>{toastMsg}</span>
          </div>
        )}

        {/* Top Navbar */}
        <header className="navbar gateway-navbar">
          <div className="nav-brand">
            <div className="brand-icon">
              <Compass size={24} color="#fff" />
            </div>
            <span>CampusReclaim</span>
          </div>
          <div className="portal-badge-pill">
            <ShieldCheck size={16} color="#10b981" />
            <span>Official Campus Portal</span>
          </div>
        </header>

        {/* Hero Landing Container */}
        <div className="gateway-container">
          {/* Left Column: Visual Showcase */}
          <div className="gateway-hero-panel glass-panel">
            <div className="hero-img-box">
              <img 
                src="/campus_portal_hero.jpg" 
                alt="Campus Lost and Found Portal" 
                className="portal-banner-img"
              />
              <div className="hero-img-overlay">
                <span className="live-secure-badge">
                  <Shield size={14} /> Encrypted & Verified Campus Network
                </span>
              </div>
            </div>

            <div className="gateway-hero-info">
              <h1 className="gateway-title">Campus Lost & Found Portal</h1>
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
                  <span>SMS Mobile OTP Security</span>
                </div>
                <div className="feat-pill">
                  <Shield size={16} color="#8b5cf6" />
                  <span>Single Admin Moderation</span>
                </div>
              </div>
            </div>
          </div>

          {/* Right Column: Protected Login & OTP Registration */}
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

            {/* LOGIN FORM */}
            {authMode === 'LOGIN' ? (
              <form onSubmit={handleLoginSubmit} className="gateway-form">
                <div className="form-legend">
                  <h3>Log in to access listings</h3>
                  <p>All campus property data is securely hidden until authentication.</p>
                </div>

                {/* Quick Presets */}
                <div className="demo-credentials-box">
                  <div className="demo-credentials-label">⚡ 1-Click Demo Logins:</div>
                  <div className="demo-btn-row">
                    <button 
                      type="button" 
                      className="btn-demo-fill admin"
                      onClick={() => fillPreset('ADMIN')}
                    >
                      <Shield size={14} /> Security Admin
                    </button>
                    <button 
                      type="button" 
                      className="btn-demo-fill student"
                      onClick={() => fillPreset('STUDENT')}
                    >
                      <UserCheck size={14} /> Verified Student
                    </button>
                  </div>
                </div>

                <div className="form-group">
                  <label className="form-label">
                    <Mail size={14} /> College Email or Roll Number
                  </label>
                  <input 
                    type="text" 
                    required 
                    className="form-input" 
                    placeholder="admin@campus.edu or student@campus.edu"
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

                <button type="submit" className="btn-primary btn-block">
                  <span>Enter Portal</span>
                  <ArrowRight size={18} />
                </button>
              </form>
            ) : (
              /* MULTI-STEP OTP REGISTRATION FORM */
              <div className="registration-flow">
                {/* Step Indicator */}
                <div className="step-indicator-bar">
                  <div className={`step-circle ${regStep >= 1 ? 'active' : ''}`}>1</div>
                  <div className={`step-line ${regStep >= 2 ? 'active' : ''}`}></div>
                  <div className={`step-circle ${regStep >= 2 ? 'active' : ''}`}>2</div>
                  <div className={`step-line ${regStep >= 3 ? 'active' : ''}`}></div>
                  <div className={`step-circle ${regStep >= 3 ? 'active' : ''}`}>3</div>
                </div>

                {/* Step 1: Student Details */}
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
                        onChange={(e) => setRegData({ ...regData, fullName: e.target.value })}
                      />
                    </div>

                    <div className="form-group">
                      <label className="form-label"><FileText size={14} /> Campus Roll / ID Number</label>
                      <input 
                        type="text" 
                        required 
                        className="form-input" 
                        placeholder="e.g. CS202699"
                        value={regData.rollNumber}
                        onChange={(e) => setRegData({ ...regData, rollNumber: e.target.value })}
                      />
                    </div>

                    <div className="form-group">
                      <label className="form-label"><Mail size={14} /> College Email ID</label>
                      <input 
                        type="email" 
                        required 
                        className="form-input" 
                        placeholder="jordan@campus.edu"
                        value={regData.collegeEmail}
                        onChange={(e) => setRegData({ ...regData, collegeEmail: e.target.value })}
                      />
                    </div>

                    <div className="form-group">
                      <label className="form-label"><Phone size={14} /> Mobile Phone Number</label>
                      <input 
                        type="tel" 
                        required 
                        className="form-input" 
                        placeholder="+1 (555) 234-5678"
                        value={regData.mobileNumber}
                        onChange={(e) => setRegData({ ...regData, mobileNumber: e.target.value })}
                      />
                    </div>

                    {authError && (
                      <div className="auth-alert error">
                        <AlertCircle size={16} />
                        <span>{authError}</span>
                      </div>
                    )}

                    <button type="submit" className="btn-primary btn-block">
                      <span>Send Mobile Verification OTP</span>
                      <ChevronRight size={18} />
                    </button>
                  </form>
                )}

                {/* Step 2: OTP Verification */}
                {regStep === 2 && (
                  <form onSubmit={handleVerifyOtp} className="gateway-form">
                    <div className="form-legend">
                      <h3>Step 2: Mobile OTP Verification</h3>
                      <p>{otpSentNotification}</p>
                    </div>

                    <div className="otp-simulation-callout">
                      <div className="otp-callout-header">
                        <Sparkles size={14} color="#60a5fa" />
                        <span>Simulated SMS Message Received</span>
                      </div>
                      <div className="otp-simulated-code">
                        Your verification code is: <strong>{generatedOtp}</strong>
                      </div>
                    </div>

                    <div className="form-group">
                      <label className="form-label"><Key size={14} /> Enter 6-Digit OTP Code</label>
                      <input 
                        type="text" 
                        required 
                        maxLength={6}
                        className="form-input otp-digit-input" 
                        placeholder="• • • • • •"
                        value={enteredOtp}
                        onChange={(e) => setEnteredOtp(e.target.value)}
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
                        onClick={() => setRegStep(1)}
                      >
                        Back
                      </button>
                      <button type="submit" className="btn-primary" style={{ flex: 2, justifyContent: 'center' }}>
                        <span>Verify OTP</span>
                        <Check size={18} />
                      </button>
                    </div>
                  </form>
                )}

                {/* Step 3: Set Password & Done */}
                {regStep === 3 && (
                  <form onSubmit={handleFinalizeRegistration} className="gateway-form">
                    <div className="form-legend">
                      <h3>Step 3: Create Password</h3>
                      <p>Set a permanent password for future 1-click logins.</p>
                    </div>

                    <div className="form-group">
                      <label className="form-label"><Lock size={14} /> Choose Password</label>
                      <input 
                        type="password" 
                        required 
                        className="form-input" 
                        placeholder="••••••••"
                        value={regData.password}
                        onChange={(e) => setRegData({ ...regData, password: e.target.value })}
                      />
                    </div>

                    <div className="form-group">
                      <label className="form-label"><Lock size={14} /> Confirm Password</label>
                      <input 
                        type="password" 
                        required 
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

                    <button type="submit" className="btn-primary btn-block">
                      <span>Complete Registration & Enter</span>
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

  // ==========================================
  // VIEW 2: AUTHENTICATED DASHBOARD
  // ==========================================
  const isAdmin = currentUser.role === 'ADMIN';

  return (
    <div className="app-root">
      {/* Toast Notification */}
      {toastMsg && (
        <div className="toast-notification">
          <Sparkles size={16} color="#60a5fa" />
          <span>{toastMsg}</span>
        </div>
      )}

      {/* Main Navbar */}
      <header className="navbar">
        <div className="nav-brand">
          <div className="brand-icon">
            <Compass size={24} color="#fff" />
          </div>
          <span>CampusReclaim</span>
        </div>

        <div className="nav-actions">
          {/* User Profile Badge */}
          <div className="user-profile-bar">
            <div className={`user-badge ${isAdmin ? 'badge-admin' : 'badge-student'}`}>
              {isAdmin ? <Shield size={16} /> : <UserCheck size={16} />}
              <span className="user-name">{currentUser.fullName}</span>
              <span className="user-role-tag">{isAdmin ? 'ADMIN' : 'VERIFIED STUDENT'}</span>
            </div>
            <button className="btn-secondary btn-icon" onClick={handleLogout} title="Log Out">
              <LogOut size={16} />
              <span>Sign Out</span>
            </button>
          </div>

          <button className="btn-primary" onClick={openReportModal}>
            <PlusCircle size={18} />
            Report Item
          </button>
        </div>
      </header>

      {/* Main Container */}
      <main className="container">
        {/* Admin or Student Dynamic Banner */}
        {isAdmin ? (
          <div className="admin-status-banner glass-panel">
            <div className="admin-banner-left">
              <Shield size={22} color="#60a5fa" />
              <div>
                <strong>Administrator Console:</strong> Sole authority over all {items.length} campus listings and {userList.length} registered accounts.
              </div>
            </div>
            <div className="admin-tab-switchers">
              <button 
                className={`admin-nav-btn ${activeTab === 'ALL_ITEMS' ? 'active' : ''}`}
                onClick={() => setActiveTab('ALL_ITEMS')}
              >
                <Layers size={16} /> All Listings ({items.length})
              </button>
              <button 
                className={`admin-nav-btn ${activeTab === 'USER_MANAGEMENT' ? 'active' : ''}`}
                onClick={() => setActiveTab('USER_MANAGEMENT')}
              >
                <Users size={16} /> User Accounts ({userList.length})
              </button>
            </div>
          </div>
        ) : (
          <div className="student-status-banner glass-panel">
            <div className="student-banner-left">
              <UserCheck size={22} color="#10b981" />
              <div>
                <strong>Student Portal:</strong> Viewing items filtered by your campus preferences.
              </div>
            </div>
            <div className="student-tab-switchers">
              <button 
                className={`student-nav-btn ${activeTab === 'BROWSE' ? 'active' : ''}`}
                onClick={() => setActiveTab('BROWSE')}
              >
                <Search size={16} /> Browse Lost & Found
              </button>
              <button 
                className={`student-nav-btn ${activeTab === 'MY_ITEMS' ? 'active' : ''}`}
                onClick={() => setActiveTab('MY_ITEMS')}
              >
                <FileText size={16} /> My Posted Items ({myPostedCount})
              </button>
            </div>
          </div>
        )}

        {/* SECTION A: USER MANAGEMENT TABLE (ADMIN ONLY) */}
        {isAdmin && activeTab === 'USER_MANAGEMENT' ? (
          <section className="user-management-section glass-panel">
            <div className="section-header-row">
              <div>
                <h2 className="section-title">Campus User Accounts</h2>
                <p className="section-subtitle">Manage and audit all registered student and administrator accounts.</p>
              </div>
              <button className="btn-primary" onClick={() => setShowAddUserModal(true)}>
                <UserPlus size={18} /> Add User Account
              </button>
            </div>

            <div className="users-table-wrapper">
              <table className="custom-table">
                <thead>
                  <tr>
                    <th>User ID</th>
                    <th>Full Name</th>
                    <th>Roll / ID Number</th>
                    <th>College Email</th>
                    <th>Mobile Phone</th>
                    <th>Role</th>
                    <th>Status</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {userList.map(u => (
                    <tr key={u.id}>
                      <td>#{u.id}</td>
                      <td>
                        <strong>{u.fullName}</strong>
                        {u.verifiedBadge && <span className="verified-check" title="Verified Mobile & Email"> ✓</span>}
                      </td>
                      <td><code>{u.rollNumber}</code></td>
                      <td>{u.collegeEmail}</td>
                      <td>{u.mobileNumber || 'N/A'}</td>
                      <td>
                        <span className={`role-badge ${u.role === 'ADMIN' ? 'role-admin' : 'role-student'}`}>
                          {u.role}
                        </span>
                      </td>
                      <td>
                        {u.role !== 'ADMIN' ? (
                          <button 
                            className={`status-pill ${u.status === 'ACTIVE' ? 'status-active' : 'status-pending'}`}
                            onClick={() => handleToggleUserStatus(u)}
                            title="Click to toggle status"
                            style={{ cursor: 'pointer', border: 'none' }}
                          >
                            {u.status}
                          </button>
                        ) : (
                          <span className="status-pill status-active">{u.status}</span>
                        )}
                      </td>
                      <td>
                        {u.role !== 'ADMIN' ? (
                          <div style={{ display: 'flex', gap: '0.4rem', alignItems: 'center' }}>
                            {u.status !== 'ACTIVE' && (
                              <button 
                                className="btn-table-approve"
                                onClick={() => handleToggleUserStatus(u)}
                                title="Approve Student Account"
                                style={{
                                  background: 'rgba(16, 185, 129, 0.2)',
                                  color: '#34d399',
                                  border: '1px solid rgba(16, 185, 129, 0.4)',
                                  padding: '0.35rem 0.6rem',
                                  borderRadius: '4px',
                                  fontSize: '0.78rem',
                                  cursor: 'pointer'
                                }}
                              >
                                Approve
                              </button>
                            )}
                            <button 
                              className="btn-table-delete" 
                              onClick={() => handleDeleteUser(u.id)}
                              title="Delete Account"
                            >
                              <Trash2 size={15} /> Delete
                            </button>
                          </div>
                        ) : (
                          <span className="admin-protected-tag">Master Admin</span>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </section>
        ) : (
          /* SECTION B: ITEM LISTINGS GRID (FOR ADMIN OR STUDENT) */
          <>
            {/* Statistics Banner */}
            <div className="stats-grid">
              <div className="stat-card glass-panel">
                <div className="stat-number">{items.length}</div>
                <div className="stat-label">Total Campus Listings</div>
              </div>
              <div className="stat-card glass-panel">
                <div className="stat-number" style={{ color: '#ef4444' }}>{totalLost}</div>
                <div className="stat-label">Lost Items</div>
              </div>
              <div className="stat-card glass-panel">
                <div className="stat-number" style={{ color: '#10b981' }}>{totalFound}</div>
                <div className="stat-label">Found Items</div>
              </div>
              <div className="stat-card glass-panel">
                <div className="stat-number" style={{ color: '#8b5cf6' }}>{totalResolved}</div>
                <div className="stat-label">Reunited</div>
              </div>
            </div>

            {/* Filter Controls Bar */}
            <section className="controls-bar">
              <div className="search-filter-row">
                <div className="search-input-wrapper">
                  <Search className="search-icon" size={18} />
                  <input
                    type="text"
                    className="search-input"
                    placeholder="Search by title, location, or description..."
                    value={searchQuery}
                    onChange={(e) => setSearchQuery(e.target.value)}
                  />
                </div>

                <div className="type-toggle">
                  <button 
                    className={`toggle-btn ${activeType === 'ALL' ? 'active' : ''}`}
                    onClick={() => setActiveType('ALL')}
                  >
                    All Types
                  </button>
                  <button 
                    className={`toggle-btn ${activeType === 'LOST' ? 'active' : ''}`}
                    onClick={() => setActiveType('LOST')}
                  >
                    Lost
                  </button>
                  <button 
                    className={`toggle-btn ${activeType === 'FOUND' ? 'active' : ''}`}
                    onClick={() => setActiveType('FOUND')}
                  >
                    Found
                  </button>
                </div>
              </div>

              {/* Category Pills */}
              <div className="category-pills">
                {['ALL', 'ELECTRONICS', 'KEYS', 'DOCUMENTS', 'CLOTHING', 'ACCESSORIES', 'OTHERS'].map((cat) => (
                  <button
                    key={cat}
                    className={`pill-btn ${activeCategory === cat ? 'active' : ''}`}
                    onClick={() => setActiveCategory(cat)}
                  >
                    {cat.charAt(0) + cat.slice(1).toLowerCase()}
                  </button>
                ))}
              </div>
            </section>

            {/* Item Cards Grid */}
            {displayItems.length > 0 ? (
              <div className="items-grid">
                {displayItems.map(item => (
                  <div 
                    key={item.id} 
                    className="item-card glass-panel"
                    onClick={() => setSelectedItem(item)}
                  >
                    <div className="card-image-wrapper">
                      <span className={`status-badge ${item.status === 'OPEN' ? item.type : item.status}`}>
                        {item.status === 'OPEN' ? item.type : item.status}
                      </span>
                      <img 
                        src={item.imageUrl || 'https://images.unsplash.com/photo-1584438784894-089d6a62b8fa?auto=format&fit=crop&w=800&q=80'} 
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

                      {/* Admin-Only Quick Controls */}
                      {isAdmin && (
                        <div className="admin-card-actions" onClick={(e) => e.stopPropagation()}>
                          <button 
                            className="btn-admin-action resolve" 
                            onClick={() => handleStatusUpdate(item.id, item.status === 'RESOLVED' ? 'OPEN' : 'RESOLVED')}
                            title="Toggle status"
                          >
                            <CheckCircle2 size={13} />
                            {item.status === 'RESOLVED' ? 'Reopen' : 'Resolve'}
                          </button>
                          <button 
                            className="btn-admin-action delete" 
                            onClick={(e) => handleDeleteItem(item.id, e)}
                            title="Delete listing"
                          >
                            <Trash2 size={13} />
                            Delete
                          </button>
                        </div>
                      )}
                    </div>
                  </div>
                ))}
              </div>
            ) : (
              <div className="empty-state glass-panel">
                <Filter className="empty-icon" />
                <h3>No matching items found</h3>
                <p>
                  {currentUser.role === 'STUDENT' && activeTab === 'MY_ITEMS'
                    ? "You haven't posted any lost or found items yet."
                    : "Try adjusting your search criteria or category filter."}
                </p>
              </div>
            )}
          </>
        )}
      </main>

      {/* Modal 1: Report Item Modal (Live Camera Enabled) */}
      {showReportModal && (
        <div className="modal-overlay">
          <div className="modal-content glass-panel">
            <div className="modal-header">
              <h2 className="modal-title">Report an Item</h2>
              <button className="close-btn" onClick={() => setShowReportModal(false)}><X size={20} /></button>
            </div>
            <form onSubmit={handleReportSubmit}>
              <div className="form-group">
                <label className="form-label">Report Type</label>
                <select 
                  className="form-select"
                  value={newItem.type}
                  onChange={(e) => setNewItem({ ...newItem, type: e.target.value })}
                >
                  <option value="LOST">I Lost an Item</option>
                  <option value="FOUND">I Found an Item</option>
                </select>
              </div>

              <div className="form-group">
                <label className="form-label">Title</label>
                <input 
                  type="text"
                  required
                  className="form-input"
                  placeholder="e.g. MacBook Pro or Blue Backpack"
                  value={newItem.title}
                  onChange={(e) => setNewItem({ ...newItem, title: e.target.value })}
                />
              </div>

              <div className="form-group">
                <label className="form-label">Category</label>
                <select 
                  className="form-select"
                  value={newItem.category}
                  onChange={(e) => setNewItem({ ...newItem, category: e.target.value })}
                >
                  <option value="ELECTRONICS">Electronics</option>
                  <option value="KEYS">Keys</option>
                  <option value="DOCUMENTS">Documents & Cards</option>
                  <option value="CLOTHING">Clothing & Bags</option>
                  <option value="ACCESSORIES">Accessories</option>
                  <option value="OTHERS">Others</option>
                </select>
              </div>

              <div className="form-group">
                <label className="form-label">Location</label>
                <input 
                  type="text"
                  required
                  className="form-input"
                  placeholder="e.g. Library 2nd Floor or Cafeteria"
                  value={newItem.location}
                  onChange={(e) => setNewItem({ ...newItem, location: e.target.value })}
                />
              </div>

              <div className="form-group">
                <label className="form-label">Contact Details</label>
                <input 
                  type="text"
                  required
                  className="form-input"
                  placeholder="Phone number or college email"
                  value={newItem.contactInfo}
                  onChange={(e) => setNewItem({ ...newItem, contactInfo: e.target.value })}
                />
              </div>

              {/* Live Photo / Camera Capture */}
              <div className="form-group">
                <label className="form-label">Live Item Photo</label>
                
                {newItem.imageUrl ? (
                  <div className="image-preview-container">
                    <img src={newItem.imageUrl} alt="Captured Live Preview" className="image-preview" />
                    <div className="preview-overlay-badge">
                      <Camera size={14} /> Live Photo Captured
                    </div>
                    <div className="image-actions-row">
                      <button 
                        type="button" 
                        className="btn-action-small retake-btn" 
                        onClick={() => { removeImage(); startCamera(); }}
                      >
                        <RefreshCw size={14} /> Retake Live Photo
                      </button>
                      <button 
                        type="button" 
                        className="btn-action-small remove-btn" 
                        onClick={removeImage}
                      >
                        <X size={14} /> Remove
                      </button>
                    </div>
                  </div>
                ) : isCameraActive ? (
                  <div className="live-camera-container">
                    <div className="viewfinder-box">
                      <video ref={videoRef} autoPlay playsInline className="live-video-feed" />
                      <div className="viewfinder-crosshair"></div>
                      <div className="camera-live-indicator">
                        <span className="live-dot"></span> LIVE CAMERA
                      </div>
                    </div>
                    
                    <div className="camera-controls">
                      <button 
                        type="button" 
                        className="btn-capture-photo" 
                        onClick={captureLivePhoto}
                      >
                        <Camera size={20} /> Snap Photo Now
                      </button>
                      <button 
                        type="button" 
                        className="btn-cancel-camera" 
                        onClick={stopCamera}
                      >
                        <CameraOff size={16} /> Cancel
                      </button>
                    </div>
                  </div>
                ) : (
                  <div className="camera-prompt-card glass-panel">
                    {cameraError && (
                      <div className="camera-error-banner">
                        {cameraError}
                      </div>
                    )}
                    <button 
                      type="button" 
                      className="btn-open-camera" 
                      onClick={startCamera}
                    >
                      <div className="camera-icon-circle">
                        <Camera size={26} />
                      </div>
                      <span className="camera-btn-title">Open Camera & Take Live Photo</span>
                      <span className="camera-btn-sub">Click to access your device camera directly</span>
                    </button>

                    <div className="divider-or">
                      <span>or choose file from device</span>
                    </div>

                    <label className="btn-file-alt">
                      <input 
                        type="file" 
                        accept="image/*"
                        capture="environment"
                        onChange={handleImageFileChange}
                        style={{ display: 'none' }}
                      />
                      <Upload size={16} /> Browse / Upload Photo
                    </label>
                  </div>
                )}
              </div>

              <div className="form-group">
                <label className="form-label">Description</label>
                <textarea 
                  className="form-textarea"
                  rows="3"
                  placeholder="Detailed description, distinct marks, serial numbers, etc."
                  value={newItem.description}
                  onChange={(e) => setNewItem({ ...newItem, description: e.target.value })}
                ></textarea>
              </div>

              <button type="submit" className="btn-primary" style={{ width: '100%', justifyContent: 'center', marginTop: '1.25rem' }}>
                Submit Listing
              </button>
            </form>
          </div>
        </div>
      )}

      {/* Modal 2: Item Detail & Claim Modal */}
      {selectedItem && (
        <div className="modal-overlay">
          <div className="modal-content glass-panel" style={{ maxWidth: '620px' }}>
            <div className="modal-header">
              <span className={`status-badge ${selectedItem.status === 'OPEN' ? selectedItem.type : selectedItem.status}`}>
                {selectedItem.type} - {selectedItem.status}
              </span>
              <button className="close-btn" onClick={() => setSelectedItem(null)}><X size={20} /></button>
            </div>

            <h2 className="modal-title" style={{ marginBottom: '0.5rem' }}>{selectedItem.title}</h2>
            <div style={{ fontSize: '0.85rem', color: '#60a5fa', marginBottom: '1rem', fontWeight: 600 }}>
              Category: {selectedItem.category}
            </div>

            <img 
              src={selectedItem.imageUrl || 'https://images.unsplash.com/photo-1584438784894-089d6a62b8fa?auto=format&fit=crop&w=800&q=80'} 
              alt={selectedItem.title} 
              style={{ width: '100%', height: '240px', objectFit: 'cover', borderRadius: '12px', marginBottom: '1.25rem' }} 
            />

            <p style={{ color: 'var(--text-muted)', marginBottom: '1.25rem' }}>{selectedItem.description}</p>

            <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: '1rem', marginBottom: '1.5rem', background: '#1a2234', padding: '1rem', borderRadius: '8px' }}>
              <div>
                <div style={{ fontSize: '0.75rem', color: 'var(--text-dim)' }}>LOCATION</div>
                <div style={{ fontWeight: 600 }}>{selectedItem.location}</div>
              </div>
              <div>
                <div style={{ fontSize: '0.75rem', color: 'var(--text-dim)' }}>CONTACT</div>
                <div style={{ fontWeight: 600 }}>{selectedItem.contactInfo || 'Campus Security'}</div>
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
                    value={selectedItem.status}
                    onChange={(e) => handleStatusUpdate(selectedItem.id, e.target.value)}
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
                    onClick={(e) => handleDeleteItem(selectedItem.id, e)}
                  >
                    <Trash2 size={16} /> Delete Listing
                  </button>
                </div>
              </div>
            ) : selectedItem.status === 'OPEN' ? (
              <button 
                className="btn-primary" 
                style={{ width: '100%', justifyContent: 'center' }}
                onClick={() => handleStatusUpdate(selectedItem.id, 'RESOLVED')}
              >
                <CheckCircle2 size={18} />
                Mark as Claimed / Reunited
              </button>
            ) : (
              <div style={{ textAlign: 'center', color: '#10b981', fontWeight: 600, padding: '0.5rem' }}>
                ✓ Item Status: {selectedItem.status}
              </div>
            )}
          </div>
        </div>
      )}

      {/* Modal 3: Admin Add User Modal */}
      {showAddUserModal && (
        <div className="modal-overlay">
          <div className="modal-content glass-panel" style={{ maxWidth: '480px' }}>
            <div className="modal-header">
              <h2 className="modal-title">Add Campus User</h2>
              <button className="close-btn" onClick={() => setShowAddUserModal(false)}><X size={20} /></button>
            </div>

            <form onSubmit={handleAdminCreateUser}>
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
                <label className="form-label">Initial Password</label>
                <input 
                  type="text" 
                  required 
                  className="form-input" 
                  placeholder="student123"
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
      )}
    </div>
  );
}

export default App;
