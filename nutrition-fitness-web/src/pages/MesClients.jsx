import { useState, useEffect, useRef } from 'react';
import { useNavigate } from 'react-router-dom';
import api from '../api/api';
import { LogoBrand } from '../components/Logo';

export default function MesClients() {
  const navigate = useNavigate();
  const [clients, setClients] = useState([]);
  const [search, setSearch] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  // Type du pro connecté
  const proType = localStorage.getItem('proType') || '';

  // ── Chat ────────────────────────────────────────────────────────
  // chatClient = client sélectionné pour le chat (null = fermé)
  const [chatClient, setChatClient] = useState(null);
  const [messages, setMessages] = useState([]);
  const [nouveauMsg, setNouveauMsg] = useState('');
  const [chatLoading, setChatLoading] = useState(false);
  const [chatError, setChatError] = useState('');
  // compteurs non lus par clientId
  const [nonLus, setNonLus] = useState({});
  const messagesEndRef = useRef(null);

  // ── Chargement des clients ──────────────────────────────────────
  useEffect(() => { fetchClients(); }, []);

  const fetchClients = async () => {
    setLoading(true);
    try {
      const res = await api.get('/api/pro/clients');
      setClients(res.data);
      // Récupérer le nombre de messages non lus pour chaque client
      fetchTousNonLus(res.data);
    } catch (err) {
      if (err.response?.status === 401) navigate('/login');
      else setError('Impossible de charger la liste des clients.');
    } finally {
      setLoading(false);
    }
  };

  const fetchTousNonLus = async (liste) => {
    const counts = {};
    await Promise.allSettled(
      liste.map(async (c) => {
        try {
          const res = await api.get(`/api/pro/messages/${c.id}/nonlus`);
          counts[c.id] = res.data.nonLus || 0;
        } catch {
          counts[c.id] = 0;
        }
      })
    );
    setNonLus(counts);
  };

  // ── Ouvrir / fermer le chat ─────────────────────────────────────
  const ouvrirChat = async (client) => {
    setChatClient(client);
    setChatError('');
    setNouveauMsg('');
    await chargerMessages(client.id);
    // Réinitialiser le compteur non lus
    setNonLus(prev => ({ ...prev, [client.id]: 0 }));
  };

  const fermerChat = () => {
    setChatClient(null);
    setMessages([]);
    setChatError('');
  };

  const chargerMessages = async (clientId) => {
    setChatLoading(true);
    setChatError('');
    try {
      const res = await api.get(`/api/pro/messages/${clientId}`);
      setMessages(res.data);
    } catch (err) {
      const msg = err.response?.data?.message
        || err.response?.data
        || err.message
        || 'Impossible de charger la conversation.';
      setChatError(typeof msg === 'string' ? msg : 'Erreur serveur. Vérifiez que le backend est redémarré.');
    } finally {
      setChatLoading(false);
    }
  };

  // Scroll automatique vers le dernier message
  useEffect(() => {
    if (messagesEndRef.current) {
      messagesEndRef.current.scrollIntoView({ behavior: 'smooth' });
    }
  }, [messages]);

  const envoyerMessage = async (e) => {
    e.preventDefault();
    if (!nouveauMsg.trim() || !chatClient) return;
    const contenu = nouveauMsg.trim();
    setNouveauMsg('');
    try {
      const res = await api.post(`/api/pro/messages/${chatClient.id}`, { contenu });
      setMessages(prev => [...prev, res.data]);
    } catch (err) {
      const msg = err.response?.data?.message
        || err.response?.data
        || "Erreur lors de l'envoi du message.";
      setChatError(typeof msg === 'string' ? msg : 'Erreur serveur.');
      setNouveauMsg(contenu);
    }
  };

  const filtered = clients.filter(c =>
    `${c.nom} ${c.prenom}`.toLowerCase().includes(search.toLowerCase())
  );

  // ── Pagination ──────────────────────────────────────────────────
  const PAGE_SIZE = 10;
  const [page, setPage] = useState(1);

  // Réinitialiser à la page 1 quand la recherche change
  useEffect(() => { setPage(1); }, [search]);

  const totalPages = Math.ceil(filtered.length / PAGE_SIZE);
  const debut = (page - 1) * PAGE_SIZE;
  const fin   = debut + PAGE_SIZE;
  const clientsPage = filtered.slice(debut, fin);

  const handleLogout = async () => {
    await api.post('/api/pro/logout').catch(() => {});
    localStorage.removeItem('proType');
    localStorage.removeItem('proName');
    navigate('/login');
  };

  const formatHeure = (dateStr) => {
    if (!dateStr) return '';
    const d = new Date(dateStr);
    const maintenant = new Date();
    const memeJour = d.toDateString() === maintenant.toDateString();
    if (memeJour) {
      return d.toLocaleTimeString('fr-FR', { hour: '2-digit', minute: '2-digit' });
    }
    return d.toLocaleDateString('fr-FR', {
      day: '2-digit', month: '2-digit',
      hour: '2-digit', minute: '2-digit'
    });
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
              : "Aucun client rattaché pour l'instant."}
          </p>
        ) : (
          <>
            {/* Indicateur de position */}
            <div className="pagination-indicator">
              <span>
                {filtered.length === 0 ? '0' : debut + 1}–{Math.min(fin, filtered.length)} sur{' '}
                <strong>{filtered.length}</strong> client{filtered.length > 1 ? 's' : ''}
              </span>
              <div className="pagination-controls">
                <button
                  className="pagination-btn"
                  onClick={() => setPage(p => Math.max(1, p - 1))}
                  disabled={page === 1}
                  title="Page précédente"
                >
                  ‹
                </button>
                <span className="pagination-pages">
                  {page} / {totalPages}
                </span>
                <button
                  className="pagination-btn"
                  onClick={() => setPage(p => Math.min(totalPages, p + 1))}
                  disabled={page === totalPages}
                  title="Page suivante"
                >
                  ›
                </button>
              </div>
            </div>

            <div className="clients-grid">
              {clientsPage.map(client => (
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

                  {/* Bouton Message — visible pour tous les types de pro */}
                  <button
                    className="client-action-btn chat-btn"
                    onClick={(e) => { e.stopPropagation(); ouvrirChat(client); }}
                    title="Ouvrir la discussion"
                  >
                    💬
                    {nonLus[client.id] > 0 && (
                      <span className="chat-badge">{nonLus[client.id]}</span>
                    )}
                  </button>

                  {/* Nutritionniste */}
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

                  {/* Coach */}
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

          {/* Pagination bas de liste */}
          {totalPages > 1 && (
            <div className="pagination-bottom">
              <button
                className="pagination-btn"
                onClick={() => setPage(p => Math.max(1, p - 1))}
                disabled={page === 1}
              >
                ‹ Précédent
              </button>
              <div className="pagination-dots">
                {Array.from({ length: totalPages }, (_, i) => i + 1).map(n => (
                  <button
                    key={n}
                    className={`pagination-dot ${n === page ? 'active' : ''}`}
                    onClick={() => setPage(n)}
                  >
                    {n}
                  </button>
                ))}
              </div>
              <button
                className="pagination-btn"
                onClick={() => setPage(p => Math.min(totalPages, p + 1))}
                disabled={page === totalPages}
              >
                Suivant ›
              </button>
            </div>
          )}
          </>
        )}
      </main>

      {/* ── Boîte de chat ────────────────────────────────────────── */}
      {chatClient && (
        <div className="chat-panel">

          {/* En-tête */}
          <div className="chat-header">
            <div className="chat-header-info">
              <div className="chat-avatar">
                {chatClient.prenom?.[0]}{chatClient.nom?.[0]}
              </div>
              <div>
                <div className="chat-client-name">
                  {chatClient.prenom} {chatClient.nom}
                </div>
                <div className="chat-client-sub">Discussion</div>
              </div>
            </div>
            <button className="chat-close" onClick={fermerChat}>✕</button>
          </div>

          {/* Corps — liste des messages */}
          <div className="chat-body">
            {chatLoading ? (
              <p className="chat-loading">Chargement…</p>
            ) : chatError ? (
              <p className="chat-err">{chatError}</p>
            ) : messages.length === 0 ? (
              <p className="chat-empty">
                Aucun message. Commencez la discussion !
              </p>
            ) : (
              messages.map(msg => (
                <div
                  key={msg.id}
                  className={`chat-bubble ${msg.expediteur === 'PRO' ? 'bubble-pro' : 'bubble-client'}`}
                >
                  <div className="bubble-text">{msg.contenu}</div>
                  <div className="bubble-time">{formatHeure(msg.dateEnvoi)}</div>
                </div>
              ))
            )}
            <div ref={messagesEndRef} />
          </div>

          {/* Pied — saisie du message */}
          <form className="chat-footer" onSubmit={envoyerMessage}>
            <input
              className="chat-input"
              type="text"
              placeholder="Écrire un message…"
              value={nouveauMsg}
              onChange={e => setNouveauMsg(e.target.value)}
              maxLength={2000}
              autoFocus
            />
            <button
              type="submit"
              className="chat-send"
              disabled={!nouveauMsg.trim()}
              title="Envoyer"
            >
              ➤
            </button>
          </form>
        </div>
      )}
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
