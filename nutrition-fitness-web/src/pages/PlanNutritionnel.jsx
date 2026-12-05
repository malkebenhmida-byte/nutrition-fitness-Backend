import { useState, useEffect, useMemo } from 'react';
import { useParams, useNavigate, useSearchParams } from 'react-router-dom';
import api from '../api/api';

const OBJECTIF_LABELS = {
  perdre_poids: 'Perdre du poids',
  gagne_poids: 'Prendre du poids',
  maintenir_masse: 'Maintenir le poids',
  ameliorer_condition: 'Améliorer la condition',
};

const JOURS = [
  { num: 1, nom: 'Lundi' },
  { num: 2, nom: 'Mardi' },
  { num: 3, nom: 'Mercredi' },
  { num: 4, nom: 'Jeudi' },
  { num: 5, nom: 'Vendredi' },
  { num: 6, nom: 'Samedi' },
  { num: 7, nom: 'Dimanche' },
];

const REPAS = [
  { type: 'PETIT_DEJEUNER', nom: 'Petit-déjeuner', icon: '🥣' },
  { type: 'DEJEUNER', nom: 'Déjeuner', icon: '🍽️' },
  { type: 'DINER', nom: 'Dîner', icon: '🌙' },
];

export default function PlanNutritionnel() {
  const { clientId } = useParams();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const readOnly = searchParams.get('view') === 'true';

  // Un coach peut voir le plan en lecture seule, seul le nutritionniste peut modifier
  const proType = localStorage.getItem('proType');
  if (proType && proType !== 'nutritionniste' && !readOnly) {
    return (
      <div className="page-container">
        <button className="btn-back" onClick={() => navigate('/dashboard')}>← Mes clients</button>
        <div className="alert alert-error">
          Cet espace est réservé aux nutritionnistes.
        </div>
      </div>
    );
  }

  const [client, setClient] = useState(null);
  const [plats, setPlats] = useState([]);
  const [planning, setPlanning] = useState({});
  const [showModal, setShowModal] = useState(null);
  const [search, setSearch] = useState('');
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  // ── Chargement initial ──────────────────────────────────────────
  useEffect(() => { fetchData(); }, [clientId]);

  const fetchData = async () => {
    setLoading(true);
    setPlanning({});  // ← Vider le plan du client précédent
    try {
      const [clientRes, platsRes] = await Promise.all([
        api.get(`/api/pro/clients/${clientId}`),
        api.get('/api/pro/plats'),
      ]);
      setClient(clientRes.data);
      setPlats(platsRes.data);

      // Charger le plan existant
      try {
        const planRes = await api.get(`/api/pro/clients/${clientId}/plan`);
        console.log(`[PlanNutri] clientId=${clientId}, planData=`, planRes.data);
        if (planRes.data && planRes.data.repas) {
          const loaded = {};
          planRes.data.repas.forEach(r => {
            loaded[`${r.jour}-${r.typeRepas}`] = {
              id: r.platId,
              nomFr: r.platNom,
              kcal: Number(r.kcal) || 0,
              prot: Number(r.proteines) || 0,
              gluc: Number(r.glucides) || 0,
              lip: Number(r.lipides) || 0,
            };
          });
          setPlanning(loaded);
        }
      } catch { /* pas de plan existant, c'est OK */ }

    } catch (err) {
      if (err.response?.status === 401) navigate('/login');
      else setError('Impossible de charger les données.');
    } finally {
      setLoading(false);
    }
  };

  // ── Sélection / suppression ─────────────────────────────────────
  const handleSelectPlat = (plat) => {
    const key = `${showModal.jour}-${showModal.typeRepas}`;
    setPlanning(prev => ({
      ...prev,
      [key]: {
        id: plat.id,
        nomFr: plat.nomFr,
        kcal: Number(plat.kcal) || 0,
        prot: Number(plat.proteines) || 0,
        gluc: Number(plat.glucides) || 0,
        lip: Number(plat.lipides) || 0,
      },
    }));
    setShowModal(null);
    setSearch('');
    setSuccess('');
  };

  const handleRemovePlat = (jour, typeRepas) => {
    const key = `${jour}-${typeRepas}`;
    setPlanning(prev => {
      const copy = { ...prev };
      delete copy[key];
      return copy;
    });
    setSuccess('');
  };

  // ── Totaux journaliers ──────────────────────────────────────────
  const getDayTotals = (jour) => {
    let kcal = 0, prot = 0, gluc = 0, lip = 0;
    REPAS.forEach(r => {
      const p = planning[`${jour}-${r.type}`];
      if (p) {
        kcal += p.kcal;
        prot += p.prot;
        gluc += p.gluc;
        lip += p.lip;
      }
    });
    return {
      kcal: Math.round(kcal),
      prot: prot.toFixed(1),
      gluc: gluc.toFixed(1),
      lip: lip.toFixed(1),
    };
  };

  // ── Totaux hebdomadaires ─────────────────────────────────────────
  const weeklyTotals = useMemo(() => {
    let kcal = 0, prot = 0, gluc = 0, lip = 0, count = 0;
    JOURS.forEach(j => {
      REPAS.forEach(r => {
        const p = planning[`${j.num}-${r.type}`];
        if (p) {
          kcal += p.kcal; prot += p.prot; gluc += p.gluc; lip += p.lip;
          count++;
        }
      });
    });
    const daysFilled = JOURS.filter(j =>
      REPAS.some(r => planning[`${j.num}-${r.type}`])
    ).length || 1;
    return {
      kcalMoy: Math.round(kcal / daysFilled),
      protMoy: (prot / daysFilled).toFixed(1),
      glucMoy: (gluc / daysFilled).toFixed(1),
      lipMoy: (lip / daysFilled).toFixed(1),
      totalRepas: count,
    };
  }, [planning]);

  // ── Sauvegarde ──────────────────────────────────────────────────
  const handleSave = async () => {
    setSaving(true);
    setError(''); setSuccess('');

    const repas = Object.entries(planning).map(([key, plat]) => {
      const [jour, typeRepas] = key.split('-');
      return {
        platId: plat.id,
        jour: parseInt(jour),
        typeRepas,
        nbPortions: 1.0,
      };
    });

    if (repas.length === 0) {
      setError('Veuillez sélectionner au moins un repas.');
      setSaving(false);
      return;
    }

    const today = new Date();
    const weekEnd = new Date(today);
    weekEnd.setDate(today.getDate() + 6);

    try {
      await api.post(`/api/pro/clients/${clientId}/plan`, {
        titre: `Plan — ${client?.prenom} ${client?.nom}`,
        dateDebut: today.toISOString().split('T')[0],
        dateFin: weekEnd.toISOString().split('T')[0],
        kcalCible: null,
        repas,
      });
      setSuccess('Plan nutritionnel enregistré avec succès.');
    } catch (err) {
      setError(err.response?.data?.message || "Erreur lors de l'enregistrement.");
    } finally {
      setSaving(false);
    }
  };

  // ── Plats filtrés pour la modale ────────────────────────────────
  const filteredPlats = plats.filter(p => {
    if (showModal && p.typeRepas !== showModal.typeRepas) return false;
    if (search && !p.nomFr?.toLowerCase().includes(search.toLowerCase())) return false;
    return true;
  });

  // ── Render ──────────────────────────────────────────────────────
  if (loading) return <div className="page-container"><p className="loading-text">Chargement…</p></div>;

  return (
    <div className="page-container plan-nutri-page">
      <button className="btn-back" onClick={() => navigate('/dashboard')}>← Mes clients</button>

      <div className="page-header">
        <h1>Plan nutritionnel — {client?.prenom} {client?.nom}</h1>
        {!readOnly ? (
          <button className="btn-primary plan-save-btn" onClick={handleSave} disabled={saving}>
            {saving ? 'Enregistrement…' : '💾 Enregistrer'}
          </button>
        ) : (
          <span className="readonly-badge">👁️ Lecture seule</span>
        )}
      </div>

      {/* Profil client */}
      {client && (
        <div className="client-info-card">
          <div className="client-info-avatar">
            {client.prenom?.[0]}{client.nom?.[0]}
          </div>
          <div className="client-info-details">
            <span><strong>{client.prenom} {client.nom}</strong></span>
            <span className="client-info-meta">
              {client.age} ans · {client.poids} kg · {client.taille} m · {' '}
              {OBJECTIF_LABELS[client.objectif] || '—'}
            </span>
          </div>
        </div>
      )}

      {error && <div className="alert alert-error">{error}</div>}
      {success && <div className="alert alert-success">{success}</div>}

      {/* Grille hebdomadaire */}
      <div className="plan-grid-wrapper">
        <div className="plan-grid">
          {JOURS.map(jour => {
            const totals = getDayTotals(jour.num);
            return (
              <div key={jour.num} className="plan-day">
                <div className="plan-day-header">{jour.nom}</div>

                {REPAS.map(repas => {
                  const key = `${jour.num}-${repas.type}`;
                  const plat = planning[key];
                  return (
                    <div
                      key={key}
                      className={`plan-slot ${plat ? 'assigned' : 'empty'} ${readOnly ? 'readonly' : ''}`}
                      onClick={() => !readOnly && setShowModal({ jour: jour.num, typeRepas: repas.type })}
                    >
                      <div className="plan-meal-label">{repas.icon} {repas.nom}</div>

                      {plat ? (
                        <div className="plat-mini">
                          <div className="plat-mini-name">{plat.nomFr}</div>
                          <div className="plat-mini-macros">
                            <span>🔥 {plat.kcal}</span>
                            <span>💪 {plat.prot}g</span>
                            <span>🍞 {plat.gluc}g</span>
                            <span>🥑 {plat.lip}g</span>
                          </div>
                          {!readOnly && (
                            <button
                              className="btn-remove-plat"
                              title="Retirer ce repas"
                              onClick={(e) => {
                                e.stopPropagation();
                                handleRemovePlat(jour.num, repas.type);
                              }}
                            >✕</button>
                          )}
                        </div>
                      ) : (
                        !readOnly && <div className="plan-slot-empty">+ Ajouter</div>
                      )}
                    </div>
                  );
                })}

                {/* Totaux du jour */}
                <div className="day-totals">
                  <span className="day-totals-kcal">{totals.kcal} kcal</span>
                  <div className="day-totals-macros">
                    <span>P {totals.prot}</span>
                    <span>G {totals.gluc}</span>
                    <span>L {totals.lip}</span>
                  </div>
                </div>
              </div>
            );
          })}
        </div>
      </div>

      {/* Récapitulatif hebdomadaire */}
      <div className="weekly-recap">
        <h2>📊 Récapitulatif hebdomadaire</h2>
        <div className="recap-stats">
          <div className="recap-stat">
            <span className="recap-value">{weeklyTotals.kcalMoy}</span>
            <span className="recap-label">Kcal/jour (moy.)</span>
          </div>
          <div className="recap-stat">
            <span className="recap-value">{weeklyTotals.protMoy}g</span>
            <span className="recap-label">Protéines/jour</span>
          </div>
          <div className="recap-stat">
            <span className="recap-value">{weeklyTotals.glucMoy}g</span>
            <span className="recap-label">Glucides/jour</span>
          </div>
          <div className="recap-stat">
            <span className="recap-value">{weeklyTotals.lipMoy}g</span>
            <span className="recap-label">Lipides/jour</span>
          </div>
        </div>
        <p className="recap-count">
          {weeklyTotals.totalRepas} repas planifiés sur 21
        </p>
      </div>

      {/* Modale de sélection de repas */}
      {showModal && (
        <div className="meal-modal-overlay" onClick={() => setShowModal(null)}>
          <div className="meal-modal" onClick={e => e.stopPropagation()}>
            <div className="meal-modal-header">
              <h2>
                {REPAS.find(r => r.type === showModal.typeRepas)?.icon}{' '}
                {JOURS.find(j => j.num === showModal.jour)?.nom} — {' '}
                {REPAS.find(r => r.type === showModal.typeRepas)?.nom}
              </h2>
              <button className="meal-modal-close" onClick={() => setShowModal(null)}>✕</button>
            </div>

            <div className="meal-modal-search">
              <input
                type="text"
                placeholder="Rechercher un plat…"
                value={search}
                onChange={e => setSearch(e.target.value)}
                autoFocus
              />
            </div>

            <div className="meal-modal-body">
              {filteredPlats.length === 0 ? (
                <p className="empty-text">
                  {plats.length === 0
                    ? 'Aucun plat disponible dans la base. Ajoutez des plats depuis l\'administration.'
                    : 'Aucun plat trouvé pour cette recherche.'}
                </p>
              ) : (
                <div className="plat-search-grid">
                  {filteredPlats.map(plat => (
                    <div
                      key={plat.id}
                      className="plat-card"
                      onClick={() => handleSelectPlat(plat)}
                    >
                      <div className="plat-card-header">
                        <h3>{plat.nomFr}</h3>
                        {plat.typeRepas && (
                          <span className="plat-type-badge">
                            {REPAS.find(r => r.type === plat.typeRepas)?.icon}
                          </span>
                        )}
                      </div>
                      {plat.description && (
                        <p className="plat-card-desc">{plat.description}</p>
                      )}
                      <div className="plat-card-macros">
                        <span>🔥 {Number(plat.kcal) || 0} kcal</span>
                        <span>💪 {Number(plat.proteines) || 0}g</span>
                        <span>🍞 {Number(plat.glucides) || 0}g</span>
                        <span>🥑 {Number(plat.lipides) || 0}g</span>
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
