import { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import api from '../api/api';
import { LogoBrand } from '../components/Logo';

export default function MesClients() {
  const navigate = useNavigate();
  const [clients, setClients] = useState([]);
  const [search, setSearch] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  // Type du pro connecté : "nutritionniste" ou "coach"
  const proType = localStorage.getItem('proType') || '';

  useEffect(() => { fetchClients(); }, []);

  const fetchClients = async () => {
    setLoading(true);
    try {
      const res = await api.get('/api/pro/clients');
      setClients(res.data);
    } catch (err) {
      if (err.response?.status === 401) navigate('/login');
      else setError('Impossible de charger la liste des clients.');
    } finally {
      setLoading(false);
    }
  };

  const filtered = clients.filter(c =>
    `${c.nom} ${c.prenom}`.toLowerCase().includes(search.toLowerCase())
  );

  const handleLogout = async () => {
    await api.post('/api/pro/logout').catch(() => { });
    localStorage.removeItem('proType');
    localStorage.removeItem('proName');
    navigate('/login');
  };

  return (
    <div className="dashboard-layout">
      {/* Sidebar */}
      <aside className="sidebar">
        <div className="sidebar-logo">
          <LogoBrand size="sm" />
        </div>
        <nav className="sidebar-nav">
          <button className="sidebar-link active">
            <span className="icon">👥</span> Mes clients
          </button>
        </nav>
        <div className="sidebar-bottom">
          <button className="sidebar-link" onClick={handleLogout}>
            <span className="icon">🚪</span> Déconnexion
          </button>
        </div>
      </aside>

      {/* Main content */}
      <main className="main-content">
        <div className="page-header">
          <h1>Mes clients</h1>
        </div>

        {error && <div className="alert alert-error">{error}</div>}

        <div className="search-bar">
          <input
            type="text"
            placeholder="Rechercher par nom…"
            value={search}
            onChange={e => setSearch(e.target.value)}
          />
        </div>

        {loading ? (
          <p className="loading-text">Chargement…</p>
        ) : filtered.length === 0 ? (
          <p className="empty-text">
            {search
              ? 'Aucun client trouvé pour cette recherche.'
              : 'Aucun client rattaché pour l\'instant.'}
          </p>
        ) : (
          <div className="clients-grid">
            {filtered.map(client => (
              <div key={client.id} className="client-card"
                onClick={() => navigate(`/clients/${client.id}/evolution`)}>
                <div className="client-avatar">
                  {client.prenom?.[0]}{client.nom?.[0]}
                </div>
                <div className="client-info">
                  <h3>{client.prenom} {client.nom}</h3>
                  <p>{client.email}</p>
                  <span className="objectif-badge">
                    {labelObjectif(client.objectif)}
                  </span>
                </div>
                <div className="client-actions">
                  {/* Nutritionniste : modifie le plan, voit les séances */}
                  {proType === 'nutritionniste' && (
                    <>
                      <button className="client-action-btn"
                        onClick={(e) => { e.stopPropagation(); navigate(`/clients/${client.id}/plan`); }}
                        title="Plan nutritionnel">
                        🍽️ Plan
                      </button>
                      <button className="client-action-btn"
                        onClick={(e) => { e.stopPropagation(); navigate(`/clients/${client.id}/seances?view=true`); }}
                        title="Voir les séances sportives">
                        👁️ Séances
                      </button>
                    </>
                  )}
                  {/* Coach : modifie les séances, voit le plan */}
                  {proType === 'coach' && (
                    <>
                      <button className="client-action-btn"
                        onClick={(e) => { e.stopPropagation(); navigate(`/clients/${client.id}/seances`); }}
                        title="Séances sportives">
                        🏋️ Séances
                      </button>
                      <button className="client-action-btn"
                        onClick={(e) => { e.stopPropagation(); navigate(`/clients/${client.id}/plan?view=true`); }}
                        title="Voir le plan nutritionnel">
                        👁️ Plan
                      </button>
                    </>
                  )}
                  <span className="client-arrow">›</span>
                </div>
              </div>
            ))}
          </div>
        )}
      </main>
    </div>
  );
}

function labelObjectif(objectif) {
  const map = {
    perdre_poids: 'Perdre du poids',
    gagne_poids: 'Prendre de la masse',
    maintenir_masse: 'Maintenir le poids',
    ameliorer_condition: 'Améliorer la condition',
  };
  return map[objectif] || objectif || '—';
}
