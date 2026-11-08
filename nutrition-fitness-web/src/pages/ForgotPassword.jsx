import { useState } from 'react';
import { Link } from 'react-router-dom';
import api from '../api/api';
import { LogoBrand } from '../components/Logo';

export default function ForgotPassword() {
  const [email, setEmail] = useState('');
  const [status, setStatus] = useState('');
  const [isError, setIsError] = useState(false);
  const [loading, setLoading] = useState(false);

  const handleSubmit = async e => {
    e.preventDefault();
    setStatus(''); setIsError(false);
    setLoading(true);
    try {
      await api.post('/api/pro/forgot-password', { email });
      setStatus('Un lien de réinitialisation a été envoyé à ' + email + '.');
    } catch (err) {
      const msg = err.response?.data?.message || '';
      if (err.response?.status === 404 || msg.toLowerCase().includes('n\'existe pas') || msg.toLowerCase().includes('not found')) {
        setIsError(true);
        setStatus('Cet e-mail n\'existe pas.');
      } else {
        setIsError(true);
        setStatus(msg || 'Une erreur est survenue.');
      }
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
        <h1>Mot de passe oublié ?</h1>
        <p className="subtitle">
          Saisissez votre e-mail. Si un compte existe, un lien de réinitialisation vous sera envoyé.
        </p>

        {status && (
          <div className={`alert ${isError ? 'alert-error' : 'alert-success'}`}>
            {status}
          </div>
        )}

        <form onSubmit={handleSubmit}>
          <div className="form-group">
            <label>Adresse e-mail</label>
            <input type="email" value={email} onChange={e => setEmail(e.target.value)}
              placeholder="exemple@email.com" required />
          </div>

          <button type="submit" className="btn-primary" disabled={loading}>
            {loading ? 'Envoi en cours…' : 'Envoyer le lien'}
          </button>
        </form>

        <p className="auth-link">
          <Link to="/login">Retour à la connexion</Link>
        </p>
      </div>
    </div>
  );
}
