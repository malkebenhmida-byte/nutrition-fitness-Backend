import { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import api from '../api/api';
import { LogoBrand } from '../components/Logo';

export default function AdminDashboard() {
  const navigate = useNavigate();
  const [professionnels, setProfessionnels] = useState([]);
  const [filter, setFilter] = useState('pending'); // 'pending' | 'all'
  const [loading, setLoading] = useState(true);
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  useEffect(() => { fetchPros(); }, [filter]);

  const fetchPros = async () => {
    setLoading(true);
    try {
      const url = filter === 'pending'
        ? '/api/admin/professionnels/pending'
        : '/api/admin/professionnels';
      const res = await api.get(url);
      setProfessionnels(res.data);
    } catch (err) {
      if (err.response?.status === 401) navigate('/admin');
      else setError('Impossible de charger les données.');
    } finally {
      setLoading(false);
    }
  };

  const activer = async (id, nom, prenom) => {
    setMessage(''); setError('');
    try {
      const res = await api.post(`/api/admin/professionnels/${id}/activer`);
      setMessage(res.data.message);
      fetchPros();
    } catch (err) {
      setError(err.response?.data?.message || 'Erreur lors de l\'activation.');
    }
  };

  const rejeter = async (id, nom, prenom) => {
    if (!window.confirm(`Rejeter le compte de ${prenom} ${nom} ?`)) return;
    setMessage(''); setError('');
    try {
      const res = await api.delete(`/api/admin/professionnels/${id}`);
      setMessage(res.data.message);
      fetchPros();
    } catch (err) {
      setError(err.response?.data?.message || 'Erreur lors du rejet.');
    }
  };

  const logout = async () => {
    await api.post('/api/admin/logout').catch(() => {});
    navigate('/admin');
  };

  return (
    <div className="dashboard-layout">
      {/* Sidebar */}
      <aside className="sidebar">
        <div className="sidebar-logo">
          <LogoBrand size="sm" />
        </div>
        <nav className="sidebar-nav">
          <button
            className={`sidebar-link ${filter === 'pending' ? 'active' : ''}`}
            onClick={() => setFilter('pending')}>
            <span className="icon">⏳</span> En attente
          </button>
          <button
            className={`sidebar-link ${filter === 'all' ? 'active' : ''}`}
            onClick={() => setFilter('all')}>
            <span className="icon">👥</span> Tous les pros
          </button>
        </nav>
        <div className="sidebar-bottom">
          <button className="sidebar-link" onClick={logout}>
            <span className="icon">🚪</span> Déconnexion
          </button>
        </div>
      </aside>

      {/* Main */}
      <main className="main-content">
        <div className="page-header">
          <h1>
            {filter === 'pending'
              ? 'Comptes en attente de validation'
              : 'Tous les professionnels'}
          </h1>
          <span className="admin-badge">Administrateur</span>
        </div>

        {message && <div className="alert alert-success">{message}</div>}
        {error && <div className="alert alert-error">{error}</div>}

        {loading ? (
          <p className="loading-text">Chargement…</p>
        ) : professionnels.length === 0 ? (
          <p className="empty-text">
            {filter === 'pending'
              ? 'Aucun compte en attente de validation.'
              : 'Aucun professionnel enregistré.'}
          </p>
        ) : (
          <div className="admin-table-wrapper">
            <table className="admin-table">
              <thead>
                <tr>
                  <th>Nom</th>
                  <th>Email</th>
                  <th>Type</th>
                  <th>N° professionnel</th>
                  <th>Statut</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {professionnels.map(pro => (
                  <tr key={pro.id}>
                    <td>
                      <div className="pro-name">
                        <div className="client-avatar" style={{ width: 36, height: 36, fontSize: '0.85rem' }}>
                          {pro.prenom?.[0]}{pro.nom?.[0]}
                        </div>
                        <span>{pro.prenom} {pro.nom}</span>
                      </div>
                    </td>
                    <td>{pro.email}</td>
                    <td>
                      <span className="type-badge type-badge--{pro.type}">
                        {pro.type === 'nutritionniste' ? '🥗 Nutritionniste' : '💪 Coach'}
                      </span>
                    </td>
                    <td>{pro.numeroProfessionnel}</td>
                    <td>
                      <span className={`status-badge ${pro.actif ? 'status-actif' : 'status-pending'}`}>
                        {pro.actif ? 'Actif' : 'En attente'}
                      </span>
                    </td>
                    <td>
                      <div className="action-btns">
                        {!pro.actif && (
                          <button className="btn-accept"
                            onClick={() => activer(pro.id, pro.nom, pro.prenom)}>
                            ✓ Accepter
                          </button>
                        )}
                        <button className="btn-reject"
                          onClick={() => rejeter(pro.id, pro.nom, pro.prenom)}>
                          ✕ Rejeter
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </main>
    </div>
  );
}
