import { useState, useEffect, useRef } from 'react';
import {
  Search, PlusCircle, Filter, UserCheck, Compass,
  Shield, LogOut, Sparkles, Users, Layers, FileText, Download,
} from 'lucide-react';
import { api } from './api/client';
import { useInstallPrompt } from './hooks/useInstallPrompt';
import AuthGateway from './components/AuthGateway';
import UserManagementTable from './components/UserManagementTable';
import ItemCard from './components/ItemCard';
import ReportItemModal from './components/ReportItemModal';
import ItemDetailModal from './components/ItemDetailModal';
import AddUserModal from './components/AddUserModal';
import './App.css';

const ITEM_CATEGORIES = ['ALL', 'ELECTRONICS', 'KEYS', 'DOCUMENTS', 'CLOTHING', 'ACCESSORIES', 'OTHERS'];

function App() {
  const [currentUser, setCurrentUser] = useState(() => {
    try {
      const saved = localStorage.getItem('campus_user');
      return saved ? JSON.parse(saved) : null;
    } catch {
      return null;
    }
  });

  const [items, setItems] = useState([]);
  const [userList, setUserList] = useState([]);
  const [activeTab, setActiveTab] = useState('BROWSE');

  // Filters & Search
  const [activeType, setActiveType] = useState('ALL');
  const [activeCategory, setActiveCategory] = useState('ALL');
  const [searchQuery, setSearchQuery] = useState('');

  // Modals & Popups
  const [showReportModal, setShowReportModal] = useState(false);
  const [selectedItem, setSelectedItem] = useState(null);
  const [showAddUserModal, setShowAddUserModal] = useState(false);
  const { canInstall, promptInstall } = useInstallPrompt();

  // Toast Notification with debounced timeout cleanup
  const [toastMsg, setToastMsg] = useState('');
  const toastTimerRef = useRef(null);
  const showToast = (msg) => {
    if (toastTimerRef.current) {
      clearTimeout(toastTimerRef.current);
    }
    setToastMsg(msg);
    toastTimerRef.current = setTimeout(() => {
      setToastMsg('');
      toastTimerRef.current = null;
    }, 4000);
  };

  useEffect(() => {
    return () => {
      if (toastTimerRef.current) {
        clearTimeout(toastTimerRef.current);
      }
    };
  }, []);

  // Verify active backend session on mount (also primes XSRF-TOKEN cookie)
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

  // Load authorized data on user change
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

  const handleAuthenticated = (user, message) => {
    setCurrentUser(user);
    localStorage.setItem('campus_user', JSON.stringify(user));
    showToast(message);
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
    showToast('Signed out. All data is securely locked.');
  };

  const handleReportSubmit = async (newItem) => {
    const defaultContact = currentUser
      ? `${currentUser.mobileNumber || ''} / ${currentUser.collegeEmail}`
      : '';
    const reportPayload = {
      ...newItem,
      userEmail: currentUser ? currentUser.collegeEmail : 'anonymous@campus.edu',
      contactInfo: newItem.contactInfo || defaultContact,
      eventDate: new Date().toISOString().slice(0, 19),
    };

    try {
      const res = await api.post('/items', reportPayload);
      setItems((prev) => [res.data, ...prev]);
      showToast('Listing published successfully!');
      setShowReportModal(false);
      return true;
    } catch (err) {
      if (!handleSessionExpired(err)) {
        alert('Failed to submit item: ' + (err.response?.data?.error || 'Server error'));
      }
      return false;
    }
  };

  const handleStatusUpdate = async (itemId, newStatus) => {
    try {
      const res = await api.patch(`/items/${itemId}/status`, { status: newStatus });
      const updated = res.data;
      setItems((prev) => prev.map((i) => (i.id === itemId ? updated : i)));
      if (selectedItem?.id === itemId) setSelectedItem(updated);
      showToast(`Listing status updated to: ${updated.status}`);
    } catch (err) {
      if (!handleSessionExpired(err)) {
        alert('Failed to update status: ' + (err.response?.data?.error || 'Server error'));
      }
    }
  };

  const handleDeleteItem = async (itemId, e) => {
    if (e) e.stopPropagation();
    if (!window.confirm('Admin Action: Delete this listing permanently?')) return;

    try {
      await api.delete(`/items/${itemId}`);
      setItems((prev) => prev.filter((i) => i.id !== itemId));
      if (selectedItem && selectedItem.id === itemId) setSelectedItem(null);
      showToast('Listing permanently removed by Admin.');
    } catch (err) {
      if (!handleSessionExpired(err)) {
        alert('Failed to delete item: ' + (err.response?.data?.error || 'Server error'));
      }
    }
  };

  const handleDeleteUser = async (userId) => {
    if (!window.confirm('Admin Action: Delete this student account permanently?')) return;

    try {
      await api.delete(`/users/${userId}`);
      setUserList((prev) => prev.filter((u) => u.id !== userId));
      showToast('Student account removed by Admin.');
    } catch (err) {
      if (!handleSessionExpired(err)) {
        alert('Failed to delete user: ' + (err.response?.data?.error || 'Server error'));
      }
    }
  };

  const handleToggleUserStatus = async (user) => {
    const nextStatus = user.status === 'ACTIVE' ? 'PENDING_APPROVAL' : 'ACTIVE';
    try {
      const res = await api.patch(`/users/${user.id}/status`, {
        status: nextStatus,
        verifiedBadge: nextStatus === 'ACTIVE',
      });
      setUserList((prev) => prev.map((u) => (u.id === user.id ? res.data : u)));
      showToast(`User ${user.fullName} is now ${nextStatus}`);
    } catch (err) {
      if (!handleSessionExpired(err)) {
        alert('Failed to update user status: ' + (err.response?.data?.error || 'Server error'));
      }
    }
  };

  const handleAdminCreateUser = async (adminNewUser) => {
    try {
      const res = await api.post('/users', adminNewUser);
      setUserList((prev) => [...prev, res.data]);
      showToast(`Created account for ${res.data.fullName}`);
      setShowAddUserModal(false);
      return true;
    } catch (err) {
      if (!handleSessionExpired(err)) {
        alert('Cannot create account: ' + (err.response?.data?.error || 'Server error'));
      }
      return false;
    }
  };

  const isUserItemOwner = (item) => {
    if (!currentUser?.collegeEmail || !item?.userEmail) return false;
    return item.userEmail.toLowerCase() === currentUser.collegeEmail.toLowerCase();
  };

  const normalizedQuery = searchQuery.trim().toLowerCase();
  const displayItems = items.filter((item) => {
    if (currentUser?.role === 'STUDENT' && activeTab === 'MY_ITEMS' && !isUserItemOwner(item)) {
      return false;
    }

    const matchesType = activeType === 'ALL' || item.type === activeType;
    const matchesCategory = activeCategory === 'ALL' || item.category === activeCategory;
    const matchesSearch =
      normalizedQuery === '' ||
      (item.title || '').toLowerCase().includes(normalizedQuery) ||
      (item.location || '').toLowerCase().includes(normalizedQuery) ||
      (item.description || '').toLowerCase().includes(normalizedQuery);
    return matchesType && matchesCategory && matchesSearch;
  });

  const myPostedCount = currentUser?.role === 'STUDENT' ? items.filter(isUserItemOwner).length : 0;
  const totalLost = items.filter((i) => i.type === 'LOST').length;
  const totalFound = items.filter((i) => i.type === 'FOUND').length;
  const totalResolved = items.filter((i) => i.status === 'RESOLVED' || i.status === 'CLAIMED').length;

  if (!currentUser) {
    return (
      <AuthGateway
        toastMsg={toastMsg}
        showToast={showToast}
        onAuthenticated={handleAuthenticated}
        canInstall={canInstall}
        onInstallApp={promptInstall}
      />
    );
  }

  const isAdmin = currentUser.role === 'ADMIN';
  const defaultContactInfo = `${currentUser.mobileNumber || ''} / ${currentUser.collegeEmail}`;

  return (
    <div className="app-root">
      {toastMsg && (
        <div className="toast-notification">
          <Sparkles size={16} color="#60a5fa" />
          <span>{toastMsg}</span>
        </div>
      )}

      <header className="navbar">
        <div className="nav-brand">
          <div className="brand-icon">
            <Compass size={24} color="#fff" />
          </div>
          <span>CampusReclaim</span>
        </div>

        <div className="nav-actions">
          {canInstall && (
            <button type="button" className="btn-secondary" onClick={promptInstall}>
              <Download size={16} />
              <span>Install App</span>
            </button>
          )}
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

          <button className="btn-primary" onClick={() => setShowReportModal(true)}>
            <PlusCircle size={18} />
            Report Item
          </button>
        </div>
      </header>

      <main className="container">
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
                <Search size={16} /> Browse Lost &amp; Found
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

        {isAdmin && activeTab === 'USER_MANAGEMENT' ? (
          <UserManagementTable
            userList={userList}
            onOpenAddUser={() => setShowAddUserModal(true)}
            onToggleUserStatus={handleToggleUserStatus}
            onDeleteUser={handleDeleteUser}
          />
        ) : (
          <>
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

              <div className="category-pills">
                {ITEM_CATEGORIES.map((cat) => (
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

            {displayItems.length > 0 ? (
              <div className="items-grid">
                {displayItems.map((item) => (
                  <ItemCard
                    key={item.id}
                    item={item}
                    isAdmin={isAdmin}
                    onSelect={setSelectedItem}
                    onStatusUpdate={handleStatusUpdate}
                    onDelete={handleDeleteItem}
                  />
                ))}
              </div>
            ) : (
              <div className="empty-state glass-panel">
                <Filter className="empty-icon" />
                <h3>No matching items found</h3>
                <p>
                  {currentUser.role === 'STUDENT' && activeTab === 'MY_ITEMS'
                    ? "You haven't posted any lost or found items yet."
                    : 'Try adjusting your search criteria or category filter.'}
                </p>
              </div>
            )}
          </>
        )}
      </main>

      {showReportModal && (
        <ReportItemModal
          initialContactInfo={defaultContactInfo}
          onClose={() => setShowReportModal(false)}
          onSubmit={handleReportSubmit}
        />
      )}

      <ItemDetailModal
        item={selectedItem}
        isAdmin={isAdmin}
        onClose={() => setSelectedItem(null)}
        onStatusUpdate={handleStatusUpdate}
        onDelete={handleDeleteItem}
      />

      {showAddUserModal && (
        <AddUserModal
          onClose={() => setShowAddUserModal(false)}
          onCreateUser={handleAdminCreateUser}
        />
      )}
    </div>
  );
}

export default App;
