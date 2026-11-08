import { useState } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import api from '../api/api';
import { LogoBrand } from '../components/Logo';
import PasswordInput from '../components/PasswordInput';

export default function RegisterPro() {
  const navigate = useNavigate();
  const [form, setForm] = useState({
    nom: '', prenom: '', email: '', motDePasse: '', numTel: '',
    type: 'nutritionniste', numeroProfessionnel: '',
  });
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [loading, setLoading] = useState(false);

  const handleChange = e =>
    setForm({ ...form, [e.target.name]: e.target.value });

  const handleSubmit = async e => {
    e.preventDefault();
    setError('');
    setSuccess('');
    setLoading(true);
    try {
      await api.post('/api/pro/register', form);
      setSuccess(
        'Compte créé avec succès ! Votre compte sera activé après validation par un administrateur.'
      );
    } catch (err) {
      const msg = err.response?.data?.message || err.response?.data || 'Erreur lors de l\'inscription.';
      setError(typeof msg === 'string' ? msg : 'Erreur lors de l\'inscription.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="auth-container">
      <div className="auth-card">
        <div className="logo-wrapper">
          <LogoBrand size="md" />
        </div>
        <h1>Créer un compte</h1>
        <p className="subtitle">Nutritionniste ou coach sportif</p>

        {error && <div className="alert alert-error">{error}</div>}
        {success && <div className="alert alert-success">{success}</div>}

        {!success && (
          <form onSubmit={handleSubmit}>
            <div className="form-row">
              <div className="form-group">
                <label>Nom</label>
                <input name="nom" value={form.nom} onChange={handleChange}
                  placeholder="Votre nom" required />
              </div>
              <div className="form-group">
                <label>Prénom</label>
                <input name="prenom" value={form.prenom} onChange={handleChange}
                  placeholder="Votre prénom" required />
              </div>
            </div>

            <div className="form-group">
              <label>Adresse e-mail</label>
              <input type="email" name="email" value={form.email}
                onChange={handleChange} placeholder="exemple@email.com" required />
            </div>

            <div className="form-group">
              <label>Mot de passe</label>
              <PasswordInput name="motDePasse" value={form.motDePasse}
                onChange={handleChange}
                placeholder="8-12 car. : majuscule, chiffre, symbole" />
            </div>

            <div className="form-group">
              <label>Numéro de téléphone</label>
              <input name="numTel" value={form.numTel} onChange={handleChange}
                placeholder="8 chiffres" required />
            </div>

            <div className="form-group">
              <label>Type de professionnel</label>
              <select name="type" value={form.type} onChange={handleChange}>
                <option value="nutritionniste">Nutritionniste</option>
                <option value="coach">Coach sportif</option>
              </select>
            </div>

            <div className="form-group">
              <label>Numéro professionnel / justificatif</label>
              <input name="numeroProfessionnel" value={form.numeroProfessionnel}
                onChange={handleChange}
                placeholder="Numéro d'ordre ou référence du justificatif" required />
            </div>

            <button type="submit" className="btn-primary" disabled={loading}>
              {loading ? 'Inscription en cours…' : 'Créer mon compte'}
            </button>
          </form>
        )}

        <p className="auth-link">
          Déjà un compte ? <Link to="/login">Se connecter</Link>
        </p>
      </div>
    </div>
  );
}
