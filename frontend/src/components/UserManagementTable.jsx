import { Trash2, UserPlus } from 'lucide-react';

export default function UserManagementTable({
  userList,
  onOpenAddUser,
  onToggleUserStatus,
  onDeleteUser,
}) {
  return (
    <section className="user-management-section glass-panel">
      <div className="section-header-row">
        <div>
          <h2 className="section-title">Campus User Accounts</h2>
          <p className="section-subtitle">Manage and audit all registered student and administrator accounts.</p>
        </div>
        <button className="btn-primary" onClick={onOpenAddUser}>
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
            {userList.map((u) => (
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
                      onClick={() => onToggleUserStatus(u)}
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
                          onClick={() => onToggleUserStatus(u)}
                          title="Approve Student Account"
                          style={{
                            background: 'rgba(16, 185, 129, 0.2)',
                            color: '#34d399',
                            border: '1px solid rgba(16, 185, 129, 0.4)',
                            padding: '0.35rem 0.6rem',
                            borderRadius: '4px',
                            fontSize: '0.78rem',
                            cursor: 'pointer',
                          }}
                        >
                          Approve
                        </button>
                      )}
                      <button
                        className="btn-table-delete"
                        onClick={() => onDeleteUser(u.id)}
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
  );
}
