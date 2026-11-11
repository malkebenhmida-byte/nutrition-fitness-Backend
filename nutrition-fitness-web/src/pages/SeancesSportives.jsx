import { useState, useEffect } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import api from '../api/api';

export default function SeancesSportives() {
  const { clientId } = useParams();
  const navigate = useNavigate();

  // Réservé au coach sportif
  const proType = localStorage.getItem('proType');
  if (proType && proType !== 'coach') {
    return (
      <div className="page-container">
        <button className="btn-back" onClick={() => navigate('/dashboard')}>← Mes clients</button>
        <div className="alert alert-error">
          Cet espace est réservé aux coachs sportifs.
        </div>
      </div>
    );
  }

  const [seances, setSeances] = useState([]);
  const [showForm, setShowForm] = useState(false);
  const [editingSeance, setEditingSeance] = useState(null);
  const [form, setForm] = useState({ nom: '', description: '', dureeMinutes: '', exercices: [] });
  const [exerciceForm, setExerciceForm] = useState({ nom: '', series: '', repetitions: '', reposSecondes: '' });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');

  useEffect(() => { fetchSeances(); }, [clientId]);

  const fetchSeances = async () => {
    setLoading(true);
    try {
      const res = await api.get(`/api/pro/clients/${clientId}/seances`);
      setSeances(res.data);
    } catch (err) {
      if (err.response?.status === 401) navigate('/login');
      else setError('Impossible de charger les séances.');
    } finally {
      setLoading(false);
    }
  };

  const openCreate = () => {
    setEditingSeance(null);
    setForm({ nom: '', description: '', dureeMinutes: '', exercices: [] });
    setShowForm(true);
  };

  const openEdit = seance => {
    setEditingSeance(seance);
    setForm({
      nom: seance.nom,
      description: seance.description || '',
      dureeMinutes: seance.dureeMinutes || '',
      exercices: seance.exercices || [],
    });
    setShowForm(true);
  };

  const addExercice = () => {
    if (!exerciceForm.nom.trim()) return;
    setForm(f => ({ ...f, exercices: [...f.exercices, { ...exerciceForm }] }));
    setExerciceForm({ nom: '', series: '', repetitions: '', reposSecondes: '' });
  };

  const removeExercice = index => {
    setForm(f => ({ ...f, exercices: f.exercices.filter((_, i) => i !== index) }));
  };

  const handleSubmit = async e => {
    e.preventDefault();
    setError(''); setSuccess('');
    try {
      if (editingSeance) {
        await api.put(`/api/pro/clients/${clientId}/seances/${editingSeance.id}`, form);
        setSuccess('Séance modifiée avec succès.');
      } else {
        await api.post(`/api/pro/clients/${clientId}/seances`, form);
        setSuccess('Séance créée avec succès.');
      }
      setShowForm(false);
      fetchSeances();
    } catch (err) {
      setError(err.response?.data?.message || 'Erreur lors de l\'enregistrement.');
    }
  };

  const handleDelete = async id => {
    if (!window.confirm('Supprimer cette séance ?')) return;
    try {
      await api.delete(`/api/pro/clients/${clientId}/seances/${id}`);
      setSuccess('Séance supprimée.');
      fetchSeances();
    } catch {
      setError('Erreur lors de la suppression.');
    }
  };

  return (
    <div className="page-container">
      <button className="btn-back" onClick={() => navigate('/dashboard')}>← Mes clients</button>

      <div className="page-header">
        <h1>Séances sportives</h1>
        <button className="btn-primary" onClick={openCreate}>+ Nouvelle séance</button>
      </div>

      {error && <div className="alert alert-error">{error}</div>}
      {success && <div className="alert alert-success">{success}</div>}

      {/* Form */}
      {showForm && (
        <div className="form-card">
          <h2>{editingSeance ? 'Modifier la séance' : 'Nouvelle séance'}</h2>
          <form onSubmit={handleSubmit}>
            <div className="form-group">
              <label>Nom de la séance</label>
              <input value={form.nom} onChange={e => setForm({ ...form, nom: e.target.value })}
                placeholder="ex: Séance force jambes" required />
            </div>
            <div className="form-group">
              <label>Description</label>
              <textarea value={form.description}
                onChange={e => setForm({ ...form, description: e.target.value })}
                placeholder="Description de la séance (optionnel)" rows={2} />
            </div>
            <div className="form-group">
              <label>Durée (minutes)</label>
              <input type="number" value={form.dureeMinutes}
                onChange={e => setForm({ ...form, dureeMinutes: e.target.value })}
                placeholder="ex: 45" min="1" />
            </div>

            {/* Exercices */}
            <div className="exercices-section">
              <h3>Exercices</h3>
              {form.exercices.map((ex, i) => (
                <div key={i} className="exercice-item">
                  <span><strong>{ex.nom}</strong> — {ex.series} séries × {ex.repetitions} reps, repos {ex.reposSecondes}s</span>
                  <button type="button" className="btn-remove" onClick={() => removeExercice(i)}>✕</button>
                </div>
              ))}

              <div className="exercice-add-form">
                <input value={exerciceForm.nom}
                  onChange={e => setExerciceForm({ ...exerciceForm, nom: e.target.value })}
                  placeholder="Nom de l'exercice" />
                <input type="number" value={exerciceForm.series}
                  onChange={e => setExerciceForm({ ...exerciceForm, series: e.target.value })}
                  placeholder="Séries" min="1" />
                <input type="number" value={exerciceForm.repetitions}
                  onChange={e => setExerciceForm({ ...exerciceForm, repetitions: e.target.value })}
                  placeholder="Répétitions" min="1" />
                <input type="number" value={exerciceForm.reposSecondes}
                  onChange={e => setExerciceForm({ ...exerciceForm, reposSecondes: e.target.value })}
                  placeholder="Repos (sec)" min="0" />
                <button type="button" className="btn-secondary" onClick={addExercice}>
                  + Ajouter
                </button>
              </div>
            </div>

            <div className="form-actions">
              <button type="submit" className="btn-primary">
                {editingSeance ? 'Enregistrer les modifications' : 'Créer la séance'}
              </button>
              <button type="button" className="btn-secondary" onClick={() => setShowForm(false)}>
                Annuler
              </button>
            </div>
          </form>
        </div>
      )}

      {/* List */}
      {loading ? (
        <p className="loading-text">Chargement…</p>
      ) : seances.length === 0 ? (
        <p className="empty-text">Aucune séance sportive créée pour ce client.</p>
      ) : (
        <div className="seances-list">
          {seances.map(seance => (
            <div key={seance.id} className="seance-card">
              <div className="seance-header">
                <div>
                  <h3>{seance.nom}</h3>
                  {seance.dureeMinutes && <span className="seance-duree">⏱ {seance.dureeMinutes} min</span>}
                </div>
                <div className="seance-actions">
                  <button className="btn-edit" onClick={() => openEdit(seance)}>Modifier</button>
                  <button className="btn-delete" onClick={() => handleDelete(seance.id)}>Supprimer</button>
                </div>
              </div>
              {seance.description && <p className="seance-desc">{seance.description}</p>}
              {seance.exercices?.length > 0 && (
                <ul className="exercices-list">
                  {seance.exercices.map((ex, i) => (
                    <li key={i}>
                      <strong>{ex.nom}</strong> — {ex.series} séries × {ex.repetitions} reps
                      {ex.reposSecondes ? `, repos ${ex.reposSecondes}s` : ''}
                    </li>
                  ))}
                </ul>
              )}
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
