import { useState } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import api from '../api/api';
import { LogoBrand } from '../components/Logo';
import PasswordInput from '../components/PasswordInput';

export default function LoginPro() {
  const navigate = useNavigate();
  const [form, setForm] = useState({ email: '', motDePasse: '' });
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const handleChange = e =>
    setForm({ ...form, [e.target.name]: e.target.value });

  const handleSubmit = async e => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      const res = await api.post('/api/pro/login', form);
      if (res.data.actif === false) {
        setError('Votre compte est en attente de validation par un administrateur.');
        return;
      }
      navigate('/dashboard');
    } catch (err) {
      setError(err.response?.data?.message || 'Email ou mot de passe incorrect.');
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
        <h1>Connexion</h1>
        <p className="subtitle">Espace nutritionniste / coach</p>

        {error && <div className="alert alert-error">{error}</div>}

        <form onSubmit={handleSubmit}>
          <div className="form-group">
            <label>Adresse e-mail</label>
            <input type="email" name="email" value={form.email}
              onChange={handleChange} placeholder="exemple@email.com" required />
          </div>

          <div className="form-group">
            <label>Mot de passe</label>
            <PasswordInput name="motDePasse" value={form.motDePasse}
              onChange={handleChange} placeholder="Votre mot de passe" />
          </div>

          <button type="submit" className="btn-primary" disabled={loading}>
            {loading ? 'Connexion…' : 'Se connecter'}
          </button>
        </form>

        <p className="auth-link">
          <Link to="/forgot-password">Mot de passe oublié ?</Link>
        </p>
        <p className="auth-link">
          Pas encore de compte ? <Link to="/register">Créer un compte</Link>
        </p>
      </div>
    </div>
  );
}
