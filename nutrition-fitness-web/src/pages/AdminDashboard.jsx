import { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import api from '../api/api';
import { LogoBrand } from '../components/Logo';

export default function AdminDashboard() {
  const navigate = useNavigate();
  const [professionnels, setProfessionnels] = useState([]);
  const [clients, setClients] = useState([]);
  const [filter, setFilter] = useState('pending');
  const [searchPro, setSearchPro] = useState('');
  const [typePro, setTypePro] = useState('');
  const [loading, setLoading] = useState(true);
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');
  const [cvModal, setCvModal] = useState(null);

  // ── Pagination ──────────────────────────────────────────────────
  const PAGE_SIZE = 10;
  const [pagePro, setPagePro] = useState(1);
  const [pageClient, setPageClient] = useState(1);

  // Réinitialiser les pages quand on change d'onglet ou de filtre
  useEffect(() => { setPagePro(1); setPageClient(1); }, [filter]);
  useEffect(() => { setPagePro(1); }, [searchPro, typePro]);

  useEffect(() => {
    if (filter === 'clients') fetchClients();
    else fetchPros();
  }, [filter]);

  const fetchPros = async () => {
    setLoading(true);
    setError(''); setMessage('');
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

  const fetchClients = async () => {
    setLoading(true);
    setError(''); setMessage('');
    try {
      const res = await api.get('/api/admin/clients');
      setClients(res.data);
    } catch (err) {
      if (err.response?.status === 401) navigate('/admin');
      else setError('Impossible de charger les clients. Vérifiez que le backend est redémarré.');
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
      setError(err.response?.data?.message || "Erreur lors de l'activation.");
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

  const ouvrirCv = async (pro) => {
    setCvModal({ nom: `${pro.prenom} ${pro.nom}`, loading: true, url: null });
    try {
      const res = await api.get(
        `/api/admin/professionnels/${pro.id}/cv`,
        { responseType: 'blob' }
      );
      const blobUrl = URL.createObjectURL(res.data);
      setCvModal({ nom: `${pro.prenom} ${pro.nom}`, loading: false, url: blobUrl });
    } catch (err) {
      const msg = err.response?.data?.message || 'Impossible de charger le CV.';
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
    if (cvModal?.url) URL.revokeObjectURL(cvModal.url);
    setCvModal(null);
  };

  const logout = async () => {
    await api.post('/api/admin/logout').catch(() => {});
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
          <button
            className={`sidebar-link ${filter === 'clients' ? 'active' : ''}`}
            onClick={() => setFilter('clients')}>
            <span className="icon">🧑</span> Clients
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
              : filter === 'all'
              ? 'Tous les professionnels'
              : 'Liste des clients'}
          </h1>
          <span className="admin-badge">Administrateur</span>
        </div>

        {message && <div className="alert alert-success">{message}</div>}
        {error   && <div className="alert alert-error">{error}</div>}

        {/* Barre de recherche + filtre type — uniquement pour "Tous les pros" */}
        {filter === 'all' && (
          <div className="pro-filters">
            <input
              type="text"
              className="pro-search-input"
              placeholder="Rechercher par nom…"
              value={searchPro}
              onChange={e => setSearchPro(e.target.value)}
            />
            <select
              className="pro-type-select"
              value={typePro}
              onChange={e => setTypePro(e.target.value)}
            >
              <option value="">Tous les types</option>
              <option value="nutritionniste">🥗 Nutritionniste</option>
              <option value="coach">💪 Coach sportif</option>
            </select>
          </div>
        )}

        {loading ? (
          <p className="loading-text">Chargement…</p>
        ) : filter === 'clients' ? (

          /* ===== Tableau des clients ===== */
          clients.length === 0 ? (
            <p className="empty-text">Aucun client enregistré.</p>
          ) : (
            (() => {
              const totalPagesC = Math.ceil(clients.length / PAGE_SIZE);
              const debutC = (pageClient - 1) * PAGE_SIZE;
              const finC = debutC + PAGE_SIZE;
              const clientsPage = clients.slice(debutC, finC);
              return (
            <>
            <div className="pagination-indicator">
              <span>
                {debutC + 1}–{Math.min(finC, clients.length)} sur{' '}
                <strong>{clients.length}</strong> client{clients.length > 1 ? 's' : ''}
              </span>
              <div className="pagination-controls">
                <button className="pagination-btn"
                  onClick={() => setPageClient(p => Math.max(1, p - 1))}
                  disabled={pageClient === 1}>‹</button>
                <span className="pagination-pages">{pageClient} / {totalPagesC}</span>
                <button className="pagination-btn"
                  onClick={() => setPageClient(p => Math.min(totalPagesC, p + 1))}
                  disabled={pageClient === totalPagesC}>›</button>
              </div>
            </div>
            <div className="admin-table-wrapper">
              <table className="admin-table">
                <thead>
                  <tr>
                    <th>Nom</th>
                    <th>Email</th>
                    <th>Téléphone</th>
                    <th>Âge</th>
                    <th>Poids</th>
                    <th>Taille</th>
                    <th>Sexe</th>
                    <th>Objectif</th>
                    <th>Statut</th>
                  </tr>
                </thead>
                <tbody>
                  {clientsPage.map(c => (
                    <tr key={c.id}>
                      <td>
                        <div className="pro-name">
                          <div className="client-avatar" style={{ width: 36, height: 36, fontSize: '0.85rem' }}>
                            {c.prenom?.[0]}{c.nom?.[0]}
                          </div>
                          <span>{c.prenom} {c.nom}</span>
                        </div>
                      </td>
                      <td>{c.email}</td>
                      <td>{c.numTel || '—'}</td>
                      <td>{c.age || '—'}</td>
                      <td>{c.poids ? `${c.poids} kg` : '—'}</td>
                      <td>{c.taille ? `${c.taille} m` : '—'}</td>
                      <td>{c.sexe === 'HOMME' ? 'Homme' : c.sexe === 'FEMME' ? 'Femme' : '—'}</td>
                      <td>
                        <span className="objectif-badge">
                          {labelObjectif(c.objectif)}
                        </span>
                      </td>
                      <td>
                        {c.archive
                          ? <span className="status-badge status-pending">Archivé</span>
                          : <span className="status-badge status-actif">Actif</span>}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            {totalPagesC > 1 && (
              <div className="pagination-bottom">
                <button className="pagination-btn"
                  onClick={() => setPageClient(p => Math.max(1, p - 1))}
                  disabled={pageClient === 1}>‹ Précédent</button>
                <div className="pagination-dots">
                  {Array.from({ length: totalPagesC }, (_, i) => i + 1).map(n => (
                    <button key={n}
                      className={`pagination-dot ${n === pageClient ? 'active' : ''}`}
                      onClick={() => setPageClient(n)}>{n}</button>
                  ))}
                </div>
                <button className="pagination-btn"
                  onClick={() => setPageClient(p => Math.min(totalPagesC, p + 1))}
                  disabled={pageClient === totalPagesC}>Suivant ›</button>
              </div>
            )}
            </>
              );
            })()
          )

        ) : (

          /* ===== Tableau des professionnels ===== */
          (() => {
            const prosFiltres = professionnels.filter(p => {
              if (filter === 'pending') return !p.actif;
              if (!p.actif) return false;
              if (typePro && p.type !== typePro) return false;
              if (searchPro && !`${p.prenom} ${p.nom}`.toLowerCase()
                    .includes(searchPro.toLowerCase())) return false;
              return true;
            });
            const totalPagesP = Math.ceil(prosFiltres.length / PAGE_SIZE);
            const debutP = (pagePro - 1) * PAGE_SIZE;
            const finP = debutP + PAGE_SIZE;
            const prosPage = prosFiltres.slice(debutP, finP);

            if (prosFiltres.length === 0) return (
              <p className="empty-text">
                {filter === 'pending'
                  ? 'Aucun compte en attente de validation.'
                  : 'Aucun professionnel actif.'}
              </p>
            );

            return (
              <>
              <div className="pagination-indicator">
                <span>
                  {debutP + 1}–{Math.min(finP, prosFiltres.length)} sur{' '}
                  <strong>{prosFiltres.length}</strong>{' '}
                  professionnel{prosFiltres.length > 1 ? 's' : ''}
                </span>
                <div className="pagination-controls">
                  <button className="pagination-btn"
                    onClick={() => setPagePro(p => Math.max(1, p - 1))}
                    disabled={pagePro === 1}>‹</button>
                  <span className="pagination-pages">{pagePro} / {totalPagesP}</span>
                  <button className="pagination-btn"
                    onClick={() => setPagePro(p => Math.min(totalPagesP, p + 1))}
                    disabled={pagePro === totalPagesP}>›</button>
                </div>
              </div>
              <div className="admin-table-wrapper">
                <table className="admin-table">
                  <thead>
                    <tr>
                      <th>Nom</th>
                      <th>Email</th>
                      <th>Type</th>
                      <th>CV</th>
                      <th>Statut</th>
                      {filter === 'pending' && <th>Actions</th>}
                      {filter === 'all'     && <th>Actions</th>}
                    </tr>
                  </thead>
                  <tbody>
                    {prosPage.map(pro => (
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
                          <span className="type-badge">
                            {pro.type === 'nutritionniste' ? '🥗 Nutritionniste' : '💪 Coach'}
                          </span>
                        </td>
                        <td>
                          {pro.numeroProfessionnel ? (
                            <button className="btn-cv" onClick={() => ouvrirCv(pro)}>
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
                        {filter === 'pending' && (
                          <td>
                            <div className="action-btns">
                              <button className="btn-accept"
                                onClick={() => activer(pro.id, pro.nom, pro.prenom)}>
                                ✓ Accepter
                              </button>
                              <button className="btn-reject"
                                onClick={() => rejeter(pro.id, pro.nom, pro.prenom)}>
                                ✕ Rejeter
                              </button>
                            </div>
                          </td>
                        )}
                        {filter === 'all' && (
                          <td>
                            <button className="btn-reject"
                              onClick={() => rejeter(pro.id, pro.nom, pro.prenom)}>
                              🗑️ Supprimer
                            </button>
                          </td>
                        )}
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
              {totalPagesP > 1 && (
                <div className="pagination-bottom">
                  <button className="pagination-btn"
                    onClick={() => setPagePro(p => Math.max(1, p - 1))}
                    disabled={pagePro === 1}>‹ Précédent</button>
                  <div className="pagination-dots">
                    {Array.from({ length: totalPagesP }, (_, i) => i + 1).map(n => (
                      <button key={n}
                        className={`pagination-dot ${n === pagePro ? 'active' : ''}`}
                        onClick={() => setPagePro(n)}>{n}</button>
                    ))}
                  </div>
                  <button className="pagination-btn"
                    onClick={() => setPagePro(p => Math.min(totalPagesP, p + 1))}
                    disabled={pagePro === totalPagesP}>Suivant ›</button>
                </div>
              )}
              </>
            );
          })()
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
            <iframe src={cvModal.url} title={`CV de ${cvModal.nom}`} className="cv-modal-iframe" />
          )}
        </div>
      </div>
    )}
  </>
  );
}

function labelObjectif(objectif) {
  const map = {
    perdre_poids: 'Perdre du poids',
    gagne_poids: 'Prendre du poids',
    maintenir_masse: 'Maintenir le poids',
    ameliorer_condition: 'Améliorer la condition',
  };
  return map[objectif] || objectif || '—';
}
