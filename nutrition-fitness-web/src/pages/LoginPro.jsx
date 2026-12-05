import { useState, useEffect } from 'react';
import { useNavigate, Link } from 'react-router-dom';
import { GoogleLogin } from '@react-oauth/google';
import api from '../api/api';
import { LogoBrand } from '../components/Logo';
import PasswordInput from '../components/PasswordInput';

export default function LoginPro() {
  const navigate = useNavigate();
  const [form, setForm] = useState({ email: '', motDePasse: '' });
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    setError('');
    setForm({ email: '', motDePasse: '' });
  }, []);

  const handleChange = e => {
    const { name, value } = e.target;
    const key = name === 'pro-email' ? 'email' : name;
    setForm({ ...form, [key]: value });
  };

  /* ── Connexion classique ─────────────────────────────────────────── */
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
      localStorage.setItem('proType', res.data.type);
      localStorage.setItem('proName', `${res.data.prenom} ${res.data.nom}`);
      navigate('/dashboard');
    } catch (err) {
      setError(err.response?.data?.message || 'Email ou mot de passe incorrect.');
    } finally {
      setLoading(false);
    }
  };

  /* ── Connexion Google — succès ───────────────────────────────────── */
  const handleGoogleSuccess = async ({ credential }) => {
    setError('');
    setLoading(true);
    try {
      const res = await api.post('/api/pro/google', { idToken: credential });
      localStorage.setItem('proType', res.data.type);
      localStorage.setItem('proName', `${res.data.prenom} ${res.data.nom}`);
      navigate('/dashboard');
    } catch (err) {
      setError(
        err.response?.data?.message ||
        'Connexion Google échouée. Veuillez réessayer.'
      );
    } finally {
      setLoading(false);
    }
  };

  /* ── Connexion Google — erreur ───────────────────────────────────── */
  const handleGoogleError = () => {
    setError('La connexion avec Google a échoué. Veuillez réessayer.');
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

        <form onSubmit={handleSubmit} autoComplete="off" name="pro-login-form">
          <div className="form-group">
            <label>Adresse e-mail</label>
            <input type="email" name="pro-email" autoComplete="off"
              value={form.email}
              onChange={handleChange} placeholder="exemple@email.com" required />
          </div>

          <div className="form-group">
            <label>Mot de passe</label>
            <PasswordInput name="motDePasse" autoComplete="off"
              value={form.motDePasse}
              onChange={handleChange} placeholder="Votre mot de passe" />
          </div>

          <button type="submit" className="btn-primary" disabled={loading}>
            {loading ? 'Connexion…' : 'Se connecter'}
          </button>
        </form>

        <div className="divider">
          <span>ou</span>
        </div>

        <div className="google-btn-wrapper">
          <GoogleLogin
            onSuccess={handleGoogleSuccess}
            onError={handleGoogleError}
            text="signin_with"
            shape="rectangular"
            logo_alignment="left"
            locale="fr"
          />
        </div>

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
