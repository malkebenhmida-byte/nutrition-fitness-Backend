import { useState, useEffect } from 'react';
import { useParams, useNavigate, useSearchParams } from 'react-router-dom';
import api from '../api/api';

const NIVEAU_LABELS = {
  debutant: 'Débutant',
  intermediaire: 'Intermédiaire',
  avance: 'Avancé',
};

const NIVEAU_COLORS = {
  debutant: '#15803d',
  intermediaire: '#b45309',
  avance: '#b91c1c',
};

const INTENSITE_LABELS = {
  faible: 'Faible',
  moderee: 'Modérée',
  elevee: 'Élevée',
};

// Construit l'URL d'une image d'exercice (dossier /public/exercices/).
const exImg = (photo) =>
  photo ? `/exercices/${encodeURIComponent(photo)}` : null;

// Résumé lisible d'un exercice (séries × reps ou durée).
const exResume = (ex) => {
  if (!ex) return '';
  if (ex.repetitions) {
    return `${ex.series ?? '?'} séries × ${ex.repetitions} reps`;
  }
  if (ex.dureeSecondes) {
    return `${ex.series ?? '?'} séries × ${ex.dureeSecondes}s`;
  }
  return `${ex.series ?? '?'} séries`;
};

export default function SeancesSportives() {
  const { clientId } = useParams();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const readOnly = searchParams.get('view') === 'true';

  const [client, setClient] = useState(null);
  const [seances, setSeances] = useState([]);
  const [exercices, setExercices] = useState([]); // bibliothèque

  const [showForm, setShowForm] = useState(false);
  const [editingSeance, setEditingSeance] = useState(null);
  const [form, setForm] = useState({ nom: '', description: '', dureeMinutes: '', exercices: [] });

  const [showPicker, setShowPicker] = useState(false);
  const [niveauFiltre, setNiveauFiltre] = useState('');
  const [search, setSearch] = useState('');

  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  // ── Chargement initial ──────────────────────────────────────────
  useEffect(() => { fetchAll(); }, [clientId, readOnly]);

  const fetchAll = async () => {
    setLoading(true);
    try {
      // En mode lecture seule (nutritionniste), on n'a pas besoin
      // de charger la bibliothèque d'exercices
      const promises = [api.get(`/api/pro/clients/${clientId}`)];
      if (!readOnly) promises.push(api.get('/api/pro/exercices'));

      const [clientRes, exRes] = await Promise.all(promises);
      setClient(clientRes.data);
      if (exRes) setExercices(exRes.data);
      await fetchSeances();
    } catch (err) {
      if (err.response?.status === 401) navigate('/login');
      else setError('Impossible de charger les données.');
    } finally {
      setLoading(false);
    }
  };

  const fetchSeances = async () => {
    try {
      const res = await api.get(`/api/pro/clients/${clientId}/seances`);
      setSeances(res.data);
    } catch (err) {
      if (err.response?.status === 401) navigate('/login');
      else setError('Impossible de charger les séances.');
    }
  };

  // ── Formulaire ──────────────────────────────────────────────────
  const openCreate = () => {
    setEditingSeance(null);
    setForm({ nom: '', description: '', dureeMinutes: '', exercices: [] });
    setError(''); setSuccess('');
    setShowForm(true);
  };

  const openEdit = (seance) => {
    setEditingSeance(seance);
    setForm({
      nom: seance.nom,
      description: seance.description || '',
      dureeMinutes: seance.dureeMinutes || '',
      exercices: seance.exercices || [],
    });
    setError(''); setSuccess('');
    setShowForm(true);
  };

  const isSelected = (id) => form.exercices.some((e) => e.id === id);

  const addExercice = (ex) => {
    if (isSelected(ex.id)) return;
    setForm((f) => ({ ...f, exercices: [...f.exercices, ex] }));
  };

  const removeExercice = (id) => {
    setForm((f) => ({ ...f, exercices: f.exercices.filter((e) => e.id !== id) }));
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError(''); setSuccess(''); setSaving(true);

    const body = {
      nom: form.nom,
      description: form.description || null,
      dureeMinutes: form.dureeMinutes ? Number(form.dureeMinutes) : null,
      exerciceIds: form.exercices.map((ex) => ex.id),
    };

    try {
      if (editingSeance) {
        await api.put(`/api/pro/clients/${clientId}/seances/${editingSeance.id}`, body);
        setSuccess('Séance modifiée. Le client a été notifié.');
      } else {
        await api.post(`/api/pro/clients/${clientId}/seances`, body);
        setSuccess('Séance créée et assignée. Le client a été notifié.');
      }
      setShowForm(false);
      await fetchSeances();
    } catch (err) {
      setError(err.response?.data?.message || "Erreur lors de l'enregistrement.");
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async (id) => {
    if (!window.confirm('Supprimer cette séance ?')) return;
    try {
      await api.delete(`/api/pro/clients/${clientId}/seances/${id}`);
      setSuccess('Séance supprimée.');
      await fetchSeances();
    } catch {
      setError('Erreur lors de la suppression.');
    }
  };

  // ── Exercices filtrés pour le sélecteur ─────────────────────────
  const filteredExercices = exercices.filter((ex) => {
    if (niveauFiltre && ex.niveau !== niveauFiltre) return false;
    if (search && !ex.nom?.toLowerCase().includes(search.toLowerCase())) return false;
    return true;
  });

  // ── Render ──────────────────────────────────────────────────────
  if (loading) {
    return <div className="page-container"><p className="loading-text">Chargement…</p></div>;
  }

  return (
    <div className="page-container seances-page">
      <button className="btn-back" onClick={() => navigate('/dashboard')}>← Mes clients</button>

      <div className="page-header">
        <h1>Séances sportives — {client?.prenom} {client?.nom}</h1>
        {!readOnly && (
          <button className="btn-primary seance-new-btn" onClick={openCreate}>+ Nouvelle séance</button>
        )}
        {readOnly && (
          <span className="readonly-badge">👁️ Lecture seule</span>
        )}
      </div>

      {client && (
        <div className="client-info-card">
          <div className="client-info-avatar">
            {client.prenom?.[0]}{client.nom?.[0]}
          </div>
          <div className="client-info-details">
            <span><strong>{client.prenom} {client.nom}</strong></span>
            <span className="client-info-meta">
              {client.age} ans · {client.poids} kg · {client.taille} m ·{' '}
              {client.objectif || '—'}
            </span>
          </div>
        </div>
      )}

      {error && <div className="alert alert-error">{error}</div>}
      {success && <div className="alert alert-success">{success}</div>}

      {/* Formulaire de création / modification */}
      {showForm && (
        <div className="form-card">
          <h2>{editingSeance ? 'Modifier la séance' : 'Nouvelle séance'}</h2>
          <form onSubmit={handleSubmit}>
            <div className="form-group">
              <label>Nom de la séance</label>
              <input value={form.nom}
                onChange={(e) => setForm({ ...form, nom: e.target.value })}
                placeholder="ex: Séance force jambes" required />
            </div>
            <div className="form-group">
              <label>Description</label>
              <textarea value={form.description}
                onChange={(e) => setForm({ ...form, description: e.target.value })}
                placeholder="Description de la séance (optionnel)" rows={2} />
            </div>
            <div className="form-group">
              <label>Durée (minutes)</label>
              <input type="number" value={form.dureeMinutes}
                onChange={(e) => setForm({ ...form, dureeMinutes: e.target.value })}
                placeholder="ex: 45" min="1" />
            </div>

            {/* Exercices sélectionnés */}
            <div className="exercices-section">
              <div className="exercices-section-header">
                <h3>Exercices de la séance ({form.exercices.length})</h3>
                <button type="button" className="btn-secondary" onClick={() => setShowPicker(true)}>
                  + Choisir des exercices
                </button>
              </div>

              {form.exercices.length === 0 ? (
                <p className="empty-text" style={{ padding: '16px 0' }}>
                  Aucun exercice. Cliquez sur « Choisir des exercices ».
                </p>
              ) : (
                <div className="selected-exercices-list">
                  {form.exercices.map((ex) => (
                    <div key={ex.id} className="selected-exercice">
                      {exImg(ex.photo) && (
                        <img src={exImg(ex.photo)} alt={ex.nom} className="ex-thumb" />
                      )}
                      <div className="selected-exercice-info">
                        <strong>{ex.nom}</strong>
                        <span>{exResume(ex)}{ex.reposSecondes ? ` · repos ${ex.reposSecondes}s` : ''}</span>
                      </div>
                      <button type="button" className="btn-remove" onClick={() => removeExercice(ex.id)}>✕</button>
                    </div>
                  ))}
                </div>
              )}
            </div>

            <div className="form-actions">
              <button type="submit" className="btn-primary" disabled={saving}>
                {saving ? 'Enregistrement…' : editingSeance ? 'Enregistrer les modifications' : 'Créer la séance'}
              </button>
              <button type="button" className="btn-secondary" onClick={() => setShowForm(false)}>
                Annuler
              </button>
            </div>
          </form>
        </div>
      )}

      {/* Liste des séances */}
      {seances.length === 0 ? (
        <p className="empty-text">Aucune séance sportive créée pour ce client.</p>
      ) : (
        <div className="seances-list">
          {seances.map((seance) => (
            <div key={seance.id} className="seance-card">
              <div className="seance-header">
                <div>
                  <h3>{seance.nom}</h3>
                  <div className="seance-meta">
                    {seance.dureeMinutes && <span>⏱ {seance.dureeMinutes} min</span>}
                    {seance.exercices?.length > 0 && <span>💪 {seance.exercices.length} exercices</span>}
                    {seance.dateModification && (
                      <span className="seance-updated">Modifiée le {new Date(seance.dateModification).toLocaleDateString('fr-FR')}</span>
                    )}
                  </div>
                </div>
                <div className="seance-actions">
                  {!readOnly && (
                    <>
                      <button className="btn-edit" onClick={() => openEdit(seance)}>Modifier</button>
                      <button className="btn-delete" onClick={() => handleDelete(seance.id)}>Supprimer</button>
                    </>
                  )}
                </div>
              </div>

              {seance.description && <p className="seance-desc">{seance.description}</p>}

              {seance.exercices?.length > 0 && (
                <div className="seance-exercices-grid">
                  {seance.exercices.map((ex) => (
                    <div key={ex.id} className="seance-exercice-card">
                      {exImg(ex.photo) && (
                        <img src={exImg(ex.photo)} alt={ex.nom} className="ex-thumb-lg" />
                      )}
                      <div className="seance-exercice-body">
                        <div className="seance-exercice-title">
                          <strong>{ex.nom}</strong>
                          {ex.niveau && (
                            <span className="niveau-badge" style={{ background: NIVEAU_COLORS[ex.niveau] || '#6b7280' }}>
                              {NIVEAU_LABELS[ex.niveau] || ex.niveau}
                            </span>
                          )}
                        </div>
                        <div className="seance-exercice-stats">
                          <span>{exResume(ex)}</span>
                          {ex.reposSecondes && <span>Repos {ex.reposSecondes}s</span>}
                          {ex.intensite && <span>Intensité {INTENSITE_LABELS[ex.intensite] || ex.intensite}</span>}
                        </div>
                        {ex.musclesCibles && (
                          <p className="seance-exercice-muscles">🎯 {ex.musclesCibles}</p>
                        )}
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </div>
          ))}
        </div>
      )}

      {/* Modale de sélection d'exercices */}
      {showPicker && (
        <div className="meal-modal-overlay" onClick={() => setShowPicker(false)}>
          <div className="meal-modal seance-picker" onClick={(e) => e.stopPropagation()}>
            <div className="meal-modal-header">
              <h2>Choisir des exercices</h2>
              <button className="meal-modal-close" onClick={() => setShowPicker(false)}>✕</button>
            </div>

            <div className="seance-picker-filters">
              <input
                type="text"
                placeholder="Rechercher un exercice…"
                value={search}
                onChange={(e) => setSearch(e.target.value)}
                autoFocus
              />
              <div className="niveau-filtres">
                {['', 'debutant', 'intermediaire', 'avance'].map((n) => (
                  <button
                    key={n}
                    type="button"
                    className={`btn-periode ${niveauFiltre === n ? 'active' : ''}`}
                    onClick={() => setNiveauFiltre(n)}
                  >
                    {n === '' ? 'Tous' : NIVEAU_LABELS[n] || n}
                  </button>
                ))}
              </div>
            </div>

            <div className="meal-modal-body">
              {filteredExercices.length === 0 ? (
                <p className="empty-text">Aucun exercice trouvé.</p>
              ) : (
                <div className="exercice-picker-grid">
                  {filteredExercices.map((ex) => {
                    const selected = isSelected(ex.id);
                    return (
                      <div
                        key={ex.id}
                        className={`exercice-pick-card ${selected ? 'selected' : ''}`}
                        onClick={() => (selected ? removeExercice(ex.id) : addExercice(ex))}
                      >
                        <div className="exercice-pick-thumb">
                          {exImg(ex.photo)
                            ? <img src={exImg(ex.photo)} alt={ex.nom} />
                            : <span className="exercice-pick-placeholder">🏋️</span>}
                          {selected && <span className="exercice-pick-check">✓</span>}
                        </div>
                        <div className="exercice-pick-info">
                          <strong>{ex.nom}</strong>
                          {ex.niveau && (
                            <span className="niveau-badge" style={{ background: NIVEAU_COLORS[ex.niveau] || '#6b7280' }}>
                              {NIVEAU_LABELS[ex.niveau] || ex.niveau}
                            </span>
                          )}
                        </div>
                      </div>
                    );
                  })}
                </div>
              )}
            </div>

            <div className="seance-picker-footer">
              <span>{form.exercices.length} exercice(s) sélectionné(s)</span>
              <button className="btn-primary" style={{ width: 'auto', marginTop: 0 }} onClick={() => setShowPicker(false)}>
                Terminé
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
