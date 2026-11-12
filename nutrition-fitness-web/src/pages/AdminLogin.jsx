import { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import api from '../api/api';
import { LogoBrand } from '../components/Logo';

export default function AdminLogin() {
  const navigate = useNavigate();
  const [form, setForm] = useState({ email: '', password: '' });
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const handleSubmit = async e => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      await api.post('/api/admin/login', form);
      navigate('/admin/dashboard');
    } catch (err) {
      setError(err.response?.data?.message || 'Identifiants incorrects.');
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
        <h1>Espace Administrateur</h1>
        <p className="subtitle">Validation des comptes professionnels</p>

        {error && <div className="alert alert-error">{error}</div>}

        <form onSubmit={handleSubmit} autoComplete="off" name="admin-login-form">
          <div className="form-group">
            <label>Email</label>
            <input type="email" name="admin-email" autoComplete="off"
              value={form.email}
              onChange={e => setForm({ ...form, email: e.target.value })}
              placeholder="admin@nutrifit.com" required />
          </div>
          <div className="form-group">
            <label>Mot de passe</label>
            <input type="password" name="admin-password" autoComplete="off"
              value={form.password}
              onChange={e => setForm({ ...form, password: e.target.value })}
              placeholder="••••••••" required />
          </div>
          <button type="submit" className="btn-primary" disabled={loading}>
            {loading ? 'Connexion…' : 'Se connecter'}
          </button>
        </form>
      </div>
    </div>
  );
}
