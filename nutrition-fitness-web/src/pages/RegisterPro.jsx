import { useState } from 'react';
import { Link } from 'react-router-dom';
import api from '../api/api';
import { LogoBrand } from '../components/Logo';
import PasswordInput from '../components/PasswordInput';

/* ─── Règles de validation par champ ──────────────────────────────── */
function validerChamp(nom, valeur) {
  switch (nom) {
    case 'nom':
      if (!valeur.trim()) return 'Le nom est obligatoire.';
      if (/[0-9]/.test(valeur)) return 'Le nom ne doit contenir que des lettres.';
      if (!/^[A-Za-zÀ-ÿ\s\-']+$/.test(valeur.trim()))
        return 'Le nom ne doit contenir que des lettres.';
      return '';
    case 'prenom':
      if (!valeur.trim()) return 'Le prénom est obligatoire.';
      if (/[0-9]/.test(valeur)) return 'Le prénom ne doit contenir que des lettres.';
      if (!/^[A-Za-zÀ-ÿ\s\-']+$/.test(valeur.trim()))
        return 'Le prénom ne doit contenir que des lettres.';
      return '';
    case 'email':
      if (!valeur.trim()) return "L'adresse e-mail est obligatoire.";
      if (!/^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/.test(valeur))
        return "L'adresse e-mail n'est pas valide.";
      return '';
    case 'motDePasse':
      if (!valeur) return 'Le mot de passe est obligatoire.';
      if (valeur.length < 8) return 'Le mot de passe doit contenir au moins 8 caractères.';
      if (valeur.length > 12) return 'Le mot de passe ne doit pas dépasser 12 caractères.';
      if (!/[A-Z]/.test(valeur)) return 'Ajoutez au moins une lettre majuscule.';
      if (!/[a-z]/.test(valeur)) return 'Ajoutez au moins une lettre minuscule.';
      if (!/[0-9]/.test(valeur)) return 'Ajoutez au moins un chiffre.';
      if (!/[^a-zA-Z0-9]/.test(valeur)) return 'Ajoutez au moins un symbole (ex : !, @, #...).';
      return '';
    case 'numTel':
      if (!valeur.trim()) return 'Le numéro de téléphone est obligatoire.';
      if (!/^[0-9]{8}$/.test(valeur)) return 'Le numéro de téléphone doit contenir exactement 8 chiffres.';
      return '';
    default:
      return '';
  }
}

/* ─── Composant message d'erreur sous un champ ────────────────────── */
function FieldError({ message }) {
  if (!message) return null;
  return (
    <span style={{ color: 'red', fontSize: '0.8rem', marginTop: '3px', display: 'block' }}>
      {message}
    </span>
  );
}

export default function RegisterPro() {
  const [form, setForm] = useState({
    nom: '', prenom: '', email: '', motDePasse: '', numTel: '',
    type: 'nutritionniste', sexe: '',
  });

  /* touched : garde en mémoire les champs que l'utilisateur a quittés */
  const [touched, setTouched] = useState({});
  const [fieldErrors, setFieldErrors] = useState({});

  const [cv, setCv] = useState(null);
  const [cvNom, setCvNom] = useState('');
  const [cvError, setCvError] = useState('');
  const [cvTouched, setCvTouched] = useState(false);

  const [globalError, setGlobalError] = useState('');
  const [success, setSuccess] = useState('');
  const [loading, setLoading] = useState(false);

  /* ── Changement d'un champ texte ─────────────────────────────────── */
  const handleChange = e => {
    const { name, value } = e.target;
    setForm(prev => ({ ...prev, [name]: value }));

    // Mot de passe : valider en temps réel dès la première frappe
    // Nom/prénom : valider en temps réel aussi (pour bloquer les chiffres immédiatement)
    // Autres champs : seulement si déjà touché (onBlur)
    if (name === 'motDePasse' || name === 'nom' || name === 'prenom') {
      setTouched(prev => ({ ...prev, [name]: true }));
      setFieldErrors(prev => ({ ...prev, [name]: validerChamp(name, value) }));
    } else if (touched[name]) {
      setFieldErrors(prev => ({ ...prev, [name]: validerChamp(name, value) }));
    }
  };

  /* ── Quitter un champ (onBlur) ───────────────────────────────────── */
  const handleBlur = e => {
    const { name, value } = e.target;
    setTouched(prev => ({ ...prev, [name]: true }));
    setFieldErrors(prev => ({ ...prev, [name]: validerChamp(name, value) }));
  };

  /* ── Upload CV ───────────────────────────────────────────────────── */
  const handleCv = e => {
    setCvTouched(true);
    const file = e.target.files[0];
    if (!file) {
      setCvError('Veuillez sélectionner un fichier PDF.');
      setCv(null); setCvNom('');
      return;
    }
    if (file.type !== 'application/pdf') {
      setCvError('Le fichier doit être au format PDF.');
      setCv(null); setCvNom('');
      return;
    }
    if (file.size > 5 * 1024 * 1024) {
      setCvError('Le fichier PDF ne doit pas dépasser 5 Mo.');
      setCv(null); setCvNom('');
      return;
    }
    setCvError('');
    setCv(file);
    setCvNom(file.name);
  };

  /* ── Soumission ──────────────────────────────────────────────────── */
  const handleSubmit = async e => {
    e.preventDefault();
    setGlobalError('');

    // Marquer tous les champs comme touchés et recalculer les erreurs
    const tousLesChamps = ['nom', 'prenom', 'email', 'motDePasse', 'numTel'];
    const nouvellesTouched = {};
    const nouvellesErreurs = {};
    tousLesChamps.forEach(champ => {
      nouvellesTouched[champ] = true;
      nouvellesErreurs[champ] = validerChamp(champ, form[champ]);
    });
    setTouched(nouvellesTouched);
    setFieldErrors(nouvellesErreurs);
    setCvTouched(true);

    // Vérifier les erreurs CV
    let erreurCv = '';
    if (!cv) erreurCv = 'Veuillez insérer votre CV (PDF).';
    setCvError(erreurCv);

    // Vérifier sexe
    const erreurSexe = !form.sexe ? 'Veuillez choisir votre sexe.' : '';

    // Si au moins une erreur → arrêt
    const aDesErreurs = tousLesChamps.some(c => nouvellesErreurs[c]) || erreurCv || erreurSexe;
    if (aDesErreurs) {
      if (erreurSexe) setGlobalError(erreurSexe);
      return;
    }
    setLoading(true);
    try {
      const data = new FormData();
      data.append('nom', form.nom);
      data.append('prenom', form.prenom);
      data.append('email', form.email);
      data.append('motDePasse', form.motDePasse);
      data.append('numTel', form.numTel);
      data.append('type', form.type);
      data.append('sexe', form.sexe);
      data.append('cv', cv);

      await api.post('/api/pro/register', data, {
        headers: { 'Content-Type': 'multipart/form-data' },
      });

      setSuccess(
        'Compte créé avec succès ! Votre compte sera activé après validation par un administrateur.'
      );
    } catch (err) {
      const msg =
        err.response?.data?.message ||
        err.response?.data ||
        "Erreur lors de l'inscription.";
      setGlobalError(typeof msg === 'string' ? msg : "Erreur lors de l'inscription.");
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

        {globalError && <div className="alert alert-error">{globalError}</div>}
        {success && <div className="alert alert-success">{success}</div>}

        {!success && (
          <form onSubmit={handleSubmit} noValidate autoComplete="off">

            {/* Nom + Prénom */}
            <div className="form-row">
              <div className="form-group">
                <label>Nom <span style={{ color: 'red' }}>*</span></label>
                <input
                  name="nom"
                  value={form.nom}
                  onChange={handleChange}
                  onBlur={handleBlur}
                  placeholder="Votre nom"
                  style={touched.nom && fieldErrors.nom
                    ? { borderColor: 'red' } : {}}
                />
                <FieldError message={touched.nom && fieldErrors.nom} />
              </div>
              <div className="form-group">
                <label>Prénom <span style={{ color: 'red' }}>*</span></label>
                <input
                  name="prenom"
                  value={form.prenom}
                  onChange={handleChange}
                  onBlur={handleBlur}
                  placeholder="Votre prénom"
                  style={touched.prenom && fieldErrors.prenom
                    ? { borderColor: 'red' } : {}}
                />
                <FieldError message={touched.prenom && fieldErrors.prenom} />
              </div>
            </div>

            {/* Email */}
            <div className="form-group">
              <label>Adresse e-mail <span style={{ color: 'red' }}>*</span></label>
              <input
                type="email"
                name="email"
                autoComplete="off"
                value={form.email}
                onChange={handleChange}
                onBlur={handleBlur}
                placeholder="exemple@email.com"
                style={touched.email && fieldErrors.email
                  ? { borderColor: 'red' } : {}}
              />
              <FieldError message={touched.email && fieldErrors.email} />
            </div>

            {/* Mot de passe */}
            <div className="form-group">
              <label>Mot de passe <span style={{ color: 'red' }}>*</span></label>
              <PasswordInput
                name="motDePasse"
                autoComplete="new-password"
                value={form.motDePasse}
                onChange={handleChange}
                onBlur={handleBlur}
                placeholder="8-12 car. : majuscule, chiffre, symbole"
                style={touched.motDePasse && fieldErrors.motDePasse
                  ? { borderColor: 'red' } : {}}
              />
              <FieldError message={touched.motDePasse && fieldErrors.motDePasse} />
            </div>

            {/* Numéro de téléphone */}
            <div className="form-group">
              <label>Numéro de téléphone <span style={{ color: 'red' }}>*</span></label>
              <input
                name="numTel"
                value={form.numTel}
                onChange={handleChange}
                onBlur={handleBlur}
                placeholder="8 chiffres"
                style={touched.numTel && fieldErrors.numTel
                  ? { borderColor: 'red' } : {}}
              />
              <FieldError message={touched.numTel && fieldErrors.numTel} />
            </div>

            {/* Sexe */}
            <div className="form-group">
              <label>Sexe <span style={{ color: 'red' }}>*</span></label>
              <select name="sexe" value={form.sexe} onChange={handleChange}>
                <option value="">— Choisir —</option>
                <option value="HOMME">Homme</option>
                <option value="FEMME">Femme</option>
              </select>
            </div>

            {/* Type de professionnel */}
            <div className="form-group">
              <label>Type de professionnel <span style={{ color: 'red' }}>*</span></label>
              <select name="type" value={form.type} onChange={handleChange}>
                <option value="nutritionniste">Nutritionniste</option>
                <option value="coach">Coach sportif</option>
              </select>
            </div>

            {/* Upload CV PDF */}
            <div className="form-group">
              <label>
                Insérer votre CV <span style={{ color: 'red' }}>*</span>
              </label>

              <label
                className="cv-upload-zone"
                htmlFor="cv-input"
                style={cvTouched && cvError ? { borderColor: 'red' } : {}}
              >
                <svg xmlns="http://www.w3.org/2000/svg" width="28" height="28"
                  viewBox="0 0 24 24" fill="none" stroke="currentColor"
                  strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round">
                  <path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4" />
                  <polyline points="17 8 12 3 7 8" />
                  <line x1="12" y1="3" x2="12" y2="15" />
                </svg>
                {cvNom
                  ? <span className="cv-filename">{cvNom}</span>
                  : <span>Cliquer pour sélectionner un PDF<br />
                    <small>Taille max : 5 Mo</small>
                  </span>
                }
              </label>
              <input
                id="cv-input"
                type="file"
                accept="application/pdf"
                onChange={handleCv}
                style={{ display: 'none' }}
              />
              <FieldError message={cvTouched && cvError} />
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
