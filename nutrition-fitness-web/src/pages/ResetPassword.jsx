import { useState } from 'react';
import { useSearchParams, useNavigate } from 'react-router-dom';
import api from '../api/api';
import PasswordInput from '../components/PasswordInput';

export default function ResetPassword() {
  const [searchParams] = useSearchParams();
  const token = searchParams.get('token') || '';
  const navigate = useNavigate();

  const [form, setForm] = useState({ nouveauMotDePasse: '', confirm: '' });
  const [status, setStatus] = useState('');
  const [isError, setIsError] = useState(false);
  const [loading, setLoading] = useState(false);

  const handleSubmit = async e => {
    e.preventDefault();
    setStatus(''); setIsError(false);

    if (form.nouveauMotDePasse !== form.confirm) {
      setIsError(true);
      setStatus('Les mots de passe ne correspondent pas.');
      return;
    }

    setLoading(true);
    try {
      await api.post('/api/pro/reset-password', {
        token,
        nouveauMotDePasse: form.nouveauMotDePasse,
      });
      setStatus('Mot de passe réinitialisé avec succès !');
      setTimeout(() => navigate('/login'), 2000);
    } catch (err) {
      setIsError(true);
      const msg = err.response?.data?.message || '';
      if (err.response?.status === 410 || msg.toLowerCase().includes('expiré')) {
        setStatus('Ce lien a expiré (15 min). Redemandez un e-mail.');
      } else if (err.response?.status === 404 || msg.toLowerCase().includes('invalide')) {
        setStatus('Ce lien est invalide ou a déjà été utilisé.');
      } else {
        setStatus(msg || 'Une erreur est survenue.');
      }
    } finally {
      setLoading(false);
    }
  };

  if (!token) {
    return (
      <div className="auth-container">
        <div className="auth-card">
          <div className="alert alert-error">
            Lien invalide. Redemandez un e-mail de réinitialisation.
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className="auth-container">
      <div className="auth-card">
        <h1>Nouveau mot de passe</h1>
        <p className="subtitle">
          Choisissez un nouveau mot de passe (8–12 caractères, majuscule, minuscule, chiffre, symbole).
        </p>

        {status && (
          <div className={`alert ${isError ? 'alert-error' : 'alert-success'}`}>
            {status}
          </div>
        )}

        <form onSubmit={handleSubmit}>
          <div className="form-group">
            <label>Nouveau mot de passe</label>
            <PasswordInput value={form.nouveauMotDePasse}
              onChange={e => setForm({ ...form, nouveauMotDePasse: e.target.value })}
              placeholder="Nouveau mot de passe" />
          </div>
          <div className="form-group">
            <label>Confirmer le mot de passe</label>
            <PasswordInput value={form.confirm}
              onChange={e => setForm({ ...form, confirm: e.target.value })}
              placeholder="Répétez le mot de passe" />
          </div>

          <button type="submit" className="btn-primary" disabled={loading}>
            {loading ? 'Réinitialisation…' : 'Réinitialiser le mot de passe'}
          </button>
        </form>
      </div>
    </div>
  );
}
