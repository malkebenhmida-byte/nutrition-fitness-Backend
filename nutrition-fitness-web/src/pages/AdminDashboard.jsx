import { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import api from '../api/api';
import { LogoBrand } from '../components/Logo';

export default function AdminDashboard() {
  const navigate = useNavigate();
  const [professionnels, setProfessionnels] = useState([]);
  const [filter, setFilter] = useState('pending');
  const [loading, setLoading] = useState(true);
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');

  // PDF viewer : null = fermé, sinon { url, nom, loading }
  const [cvModal, setCvModal] = useState(null);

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

  const ouvrirCv = async (pro) => {
    setCvModal({ nom: `${pro.prenom} ${pro.nom}`, loading: true, url: null });

    try {
      // Récupérer le PDF via axios (envoie le cookie de session)
      const res = await api.get(
        `/api/admin/professionnels/${pro.id}/cv`,
        { responseType: 'blob' }   // recevoir les données binaires
      );

      // Créer une URL temporaire pour le blob
      const blobUrl = URL.createObjectURL(res.data);
      setCvModal({ nom: `${pro.prenom} ${pro.nom}`, loading: false, url: blobUrl });

    } catch (err) {
      const msg = err.response?.data?.message
        || 'Impossible de charger le CV. Le fichier est peut-être introuvable.';
      // Essayer de lire le message d'erreur depuis le blob
      if (err.response?.data instanceof Blob) {
        try {
          const text = await err.response.data.text();
          const json = JSON.parse(text);
          setCvModal({ nom: `${pro.prenom} ${pro.nom}`, loading: false, url: null, error: json.message || msg });
        } catch {
          setCvModal({ nom: `${pro.prenom} ${pro.nom}`, loading: false, url: null, error: msg });
        }
      } else {
        setCvModal({ nom: `${pro.prenom} ${pro.nom}`, loading: false, url: null, error: msg });
      }
    }
  };

  const fermerCv = () => {
    // Libérer la mémoire du blob URL
    if (cvModal?.url) URL.revokeObjectURL(cvModal.url);
    setCvModal(null);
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
    const action = filter === 'all' ? 'Supprimer' : 'Rejeter';
    if (!window.confirm(`${action} le compte de ${prenom} ${nom} ?`)) return;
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
    await api.post('/api/admin/logout').catch(() => { });
    navigate('/admin');
  };

  return (
    <>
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
                    <th>CV</th>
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
                      <td>
                        {pro.numeroProfessionnel ? (
                          <button
                            className="btn-cv"
                            onClick={() => ouvrirCv(pro)}
                            title="Visualiser le CV PDF"
                          >
                            📄 Voir le CV
                          </button>
                        ) : (
                          <span style={{ color: '#aaa', fontSize: '0.85rem' }}>Aucun CV</span>
                        )}
                      </td>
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
                          {filter === 'pending' && (
                            <button className="btn-reject"
                              onClick={() => rejeter(pro.id, pro.nom, pro.prenom)}>
                              ✕ Rejeter
                            </button>
                          )}
                          {filter === 'all' && (
                            <button className="btn-reject"
                              onClick={() => rejeter(pro.id, pro.nom, pro.prenom)}>
                              🗑 Supprimer
                            </button>
                          )}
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

      {/* ── Modale visualisation CV PDF ─────────────────────────── */}
      {cvModal && (
        <div className="cv-modal-overlay" onClick={fermerCv}>
          <div className="cv-modal" onClick={e => e.stopPropagation()}>
            <div className="cv-modal-header">
              <h2>📄 CV — {cvModal.nom}</h2>
              <button className="cv-modal-close" onClick={fermerCv}>✕</button>
            </div>

            {cvModal.loading ? (
              <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'center', flex: 1 }}>
                <p style={{ color: '#888' }}>Chargement du CV…</p>
              </div>
            ) : cvModal.error ? (
              <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'center', flex: 1, padding: 40, textAlign: 'center' }}>
                <div>
                  <p style={{ fontSize: '2rem', marginBottom: 10 }}>⚠️</p>
                  <p style={{ color: '#c0392b', fontSize: '0.9rem' }}>{cvModal.error}</p>
                </div>
              </div>
            ) : (
              <iframe
                src={cvModal.url}
                title={`CV de ${cvModal.nom}`}
                className="cv-modal-iframe"
              />
            )}
          </div>
        </div>
      )}
    </>
  );
}
