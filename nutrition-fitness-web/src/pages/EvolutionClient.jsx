import { useState, useEffect, useMemo } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import {
  LineChart, Line, AreaChart, Area, BarChart, Bar,
  XAxis, YAxis, CartesianGrid, Tooltip, ResponsiveContainer,
  ReferenceLine, Legend, PieChart, Pie, Cell,
} from 'recharts';
import api from '../api/api';

const OBJECTIF_LABELS = {
  perdre_poids:        'Perdre du poids',
  gagne_poids:         'Prendre de la masse',
  maintenir_masse:     'Maintenir le poids',
  ameliorer_condition: 'Améliorer la condition',
};

const COULEURS_MACROS = ['#16a34a', '#f59e0b', '#ef4444'];

// ── Génération de fausses données logiques par clientId ──────────
function genererFakeData(clientId, poidsDep, objectif, jours) {
  const id = Number(clientId) || 1;
  const seed = id * 17;

  const pseudo = (n) => {
    // LCG simple : déterministe selon clientId
    let s = (seed + n * 31) % 1000;
    return s / 1000;
  };

  const historiquePoids = [];
  const maintenant = new Date();
  let poids = poidsDep || 75 + (pseudo(0) * 20 - 10);

  for (let i = jours; i >= 0; i--) {
    const date = new Date(maintenant);
    date.setDate(date.getDate() - i);

    // Variation selon l'objectif
    let delta = 0;
    if (objectif === 'perdre_poids')        delta = -0.08 + pseudo(i) * 0.06;
    else if (objectif === 'gagne_poids')    delta =  0.05 + pseudo(i) * 0.08;
    else if (objectif === 'maintenir_masse') delta = -0.02 + pseudo(i) * 0.04;
    else                                    delta = -0.03 + pseudo(i) * 0.05;

    poids = Math.max(45, Math.min(150, poids + delta));

    // N'enregistrer qu'un point tous les 3–4 jours
    if (i % 3 === 0 || i === 0) {
      historiquePoids.push({
        date: date.toLocaleDateString('fr-FR', { day: '2-digit', month: '2-digit' }),
        poids: parseFloat(poids.toFixed(1)),
      });
    }
  }

  return historiquePoids;
}

function genererMacrosMensuelles(clientId, objectif) {
  const id = Number(clientId) || 1;
  const seed = id * 13;
  const pseudo = (n) => ((seed + n * 37) % 1000) / 1000;

  const mois = ['Juil.', 'Août', 'Sept.', 'Oct.', 'Nov.'];
  return mois.map((m, i) => {
    let kcal, proteines, glucides, lipides;

    if (objectif === 'perdre_poids') {
      kcal      = Math.round(1700 + pseudo(i) * 200);
      proteines = Math.round(140 + pseudo(i + 5) * 30);
      glucides  = Math.round(140 + pseudo(i + 10) * 40);
      lipides   = Math.round(55  + pseudo(i + 15) * 15);
    } else if (objectif === 'gagne_poids') {
      kcal      = Math.round(2800 + pseudo(i) * 300);
      proteines = Math.round(180 + pseudo(i + 5) * 30);
      glucides  = Math.round(320 + pseudo(i + 10) * 50);
      lipides   = Math.round(90  + pseudo(i + 15) * 20);
    } else {
      kcal      = Math.round(2200 + pseudo(i) * 200);
      proteines = Math.round(155 + pseudo(i + 5) * 25);
      glucides  = Math.round(230 + pseudo(i + 10) * 40);
      lipides   = Math.round(75  + pseudo(i + 15) * 15);
    }

    return { mois: m, kcal, proteines, glucides, lipides };
  });
}

function genererHistoriqueObjectif(clientId) {
  const id = Number(clientId) || 1;
  const histoires = {
    1: [
      { date: 'Jan. 2026', objectif: 'perdre_poids',        label: 'Perdre du poids' },
      { date: 'Avr. 2026', objectif: 'maintenir_masse',     label: 'Maintenir le poids' },
      { date: 'Sep. 2026', objectif: 'ameliorer_condition', label: 'Améliorer la condition' },
    ],
    2: [
      { date: 'Fév. 2026', objectif: 'gagne_poids',    label: 'Prendre de la masse' },
      { date: 'Juin 2026', objectif: 'maintenir_masse', label: 'Maintenir le poids' },
    ],
    3: [
      { date: 'Mar. 2026', objectif: 'perdre_poids',    label: 'Perdre du poids' },
      { date: 'Juil. 2026', objectif: 'perdre_poids',   label: 'Perdre du poids' },
      { date: 'Oct. 2026', objectif: 'maintenir_masse', label: 'Maintenir le poids' },
    ],
  };
  return histoires[id % 3 + 1] || histoires[1];
}

function calculerIMC(poids, taille) {
  if (!poids || !taille || taille === 0) return null;
  return (poids / (taille * taille)).toFixed(1);
}

function categorieIMC(imc) {
  if (!imc) return { label: '—', color: '#9ca3af' };
  const v = parseFloat(imc);
  if (v < 18.5) return { label: 'Sous-poids',   color: '#f59e0b' };
  if (v < 25)   return { label: 'Normal ✓',      color: '#16a34a' };
  if (v < 30)   return { label: 'Surpoids',      color: '#f97316' };
  return             { label: 'Obésité',          color: '#ef4444' };
}

// Tooltip personnalisé pour les macros
const TooltipMacros = ({ active, payload, label }) => {
  if (!active || !payload?.length) return null;
  return (
    <div style={{
      background: '#fff', border: '1.5px solid #e5e0d8',
      borderRadius: 8, padding: '10px 14px', fontSize: '0.82rem',
    }}>
      <p style={{ fontWeight: 700, marginBottom: 6 }}>{label}</p>
      {payload.map(p => (
        <p key={p.name} style={{ color: p.color, marginBottom: 2 }}>
          {p.name} : {p.value} g
        </p>
      ))}
    </div>
  );
};

// ── Composant principal ──────────────────────────────────────────
export default function EvolutionClient() {
  const { clientId } = useParams();
  const navigate = useNavigate();

  const [client, setClient]           = useState(null);
  const [historique, setHistorique]   = useState([]);
  const [periode, setPeriode]         = useState('30');
  const [objectifAtteint, setObjectifAtteint] = useState(null);
  const [loading, setLoading]         = useState(true);
  const [error, setError]             = useState('');

  useEffect(() => { fetchData(); }, [clientId, periode]);

  const fetchData = async () => {
    setLoading(true);
    try {
      const [clientRes, histRes] = await Promise.all([
        api.get(`/api/pro/clients/${clientId}`),
        api.get(`/api/pro/clients/${clientId}/poids?jours=${periode}`),
      ]);
      const c = clientRes.data;
      setClient(c);

      // Données réelles ou fake si vides
      let hist = histRes.data.historique || [];
      if (hist.length === 0) {
        hist = genererFakeData(clientId, c.poids, c.objectif, parseInt(periode));
      }
      setHistorique(hist);
      setObjectifAtteint(histRes.data.objectifAtteint ?? null);
    } catch (err) {
      if (err.response?.status === 401) navigate('/login');
      else if (err.response?.status === 403)
        setError("Ce client n'a pas donné son consentement.");
      else {
        // Si le backend ne répond pas, générer des données de démo
        const fakeClient = {
          id: clientId,
          nom: 'Démo', prenom: 'Client',
          poids: 78, taille: 1.75,
          objectif: ['perdre_poids', 'gagne_poids', 'maintenir_masse', 'ameliorer_condition'][
            (Number(clientId) - 1) % 4
          ],
          age: 28 + (Number(clientId) % 10),
        };
        setClient(fakeClient);
        setHistorique(genererFakeData(clientId, fakeClient.poids, fakeClient.objectif, parseInt(periode)));
      }
    } finally {
      setLoading(false);
    }
  };

  // Données dérivées
  const poidsInitial = historique[0]?.poids;
  const poidsCourant = historique[historique.length - 1]?.poids;
  const variation    = poidsInitial && poidsCourant
    ? parseFloat((poidsCourant - poidsInitial).toFixed(1))
    : null;

  const macrosMensuelles  = useMemo(
    () => genererMacrosMensuelles(clientId, client?.objectif),
    [clientId, client?.objectif]
  );
  const historiqueObjectif = useMemo(
    () => genererHistoriqueObjectif(clientId),
    [clientId]
  );

  const imc     = useMemo(() => calculerIMC(poidsCourant, client?.taille), [poidsCourant, client]);
  const catIMC  = useMemo(() => categorieIMC(imc), [imc]);

  // Répartition macros pour le pie chart (dernier mois)
  const derniersMacros = macrosMensuelles[macrosMensuelles.length - 1];
  const pieData = derniersMacros ? [
    { name: 'Protéines', value: derniersMacros.proteines },
    { name: 'Glucides',  value: derniersMacros.glucides },
    { name: 'Lipides',   value: derniersMacros.lipides },
  ] : [];

  if (loading) return (
    <div className="page-container"><p className="loading-text">Chargement…</p></div>
  );
  if (error) return (
    <div className="page-container">
      <button className="btn-back" onClick={() => navigate('/dashboard')}>← Mes clients</button>
      <div className="alert alert-error">{error}</div>
    </div>
  );

  return (
    <div className="page-container evo-page">
      <button className="btn-back" onClick={() => navigate('/dashboard')}>← Mes clients</button>

      {/* En-tête */}
      <div className="page-header">
        <h1>Évolution de {client?.prenom} {client?.nom}</h1>
      </div>

      {/* Indicateur d'objectif */}
      <div className={`objectif-indicator ${objectifAtteint ? 'atteint' : 'en-cours'}`}>
        <div className="objectif-icon">{objectifAtteint ? '✅' : '🎯'}</div>
        <div>
          <p className="objectif-label">
            Objectif : {OBJECTIF_LABELS[client?.objectif] || '—'}
          </p>
          <p className="objectif-status">
            {objectifAtteint ? 'Objectif atteint !' : "En cours d'atteinte"}
          </p>
        </div>
      </div>

      {/* KPI Cards */}
      <div className="stats-row evo-kpi-row">
        <div className="stat-card">
          <span className="stat-value">{poidsInitial ?? '—'} kg</span>
          <span className="stat-label">Poids initial</span>
        </div>
        <div className="stat-card">
          <span className="stat-value">{poidsCourant ?? '—'} kg</span>
          <span className="stat-label">Poids actuel</span>
        </div>
        <div className="stat-card">
          <span className={`stat-value ${variation > 0 ? 'positive' : variation < 0 ? 'negative' : ''}`}>
            {variation !== null ? (variation > 0 ? '+' : '') + variation + ' kg' : '—'}
          </span>
          <span className="stat-label">Variation</span>
        </div>
        <div className="stat-card">
          <span className="stat-value" style={{ color: catIMC.color }}>{imc ?? '—'}</span>
          <span className="stat-label">IMC — {catIMC.label}</span>
        </div>
      </div>

      {/* ── 1. Courbe d'évolution du poids ───────────────────── */}
      <section className="evo-section">
        <div className="evo-section-header">
          <h2 className="evo-section-title">📈 Évolution du poids</h2>
          <div className="periode-selector" style={{ margin: 0 }}>
            <span>Période :</span>
            {['7', '30', '90'].map(j => (
              <button key={j}
                className={`btn-periode ${periode === j ? 'active' : ''}`}
                onClick={() => setPeriode(j)}>
                {j === '7' ? '7 jours' : j === '30' ? '1 mois' : '3 mois'}
              </button>
            ))}
          </div>
        </div>

        <div className="chart-container">
          <ResponsiveContainer width="100%" height={260}>
            <AreaChart data={historique}>
              <defs>
                <linearGradient id="gradPoids" x1="0" y1="0" x2="0" y2="1">
                  <stop offset="5%"  stopColor="#16a34a" stopOpacity={0.18} />
                  <stop offset="95%" stopColor="#16a34a" stopOpacity={0} />
                </linearGradient>
              </defs>
              <CartesianGrid strokeDasharray="3 3" stroke="#f0ebe0" />
              <XAxis dataKey="date" tick={{ fontSize: 11 }} />
              <YAxis domain={['auto', 'auto']} unit=" kg" tick={{ fontSize: 11 }} width={55} />
              <Tooltip formatter={v => [v + ' kg', 'Poids']} />
              <Area type="monotone" dataKey="poids" stroke="#16a34a" strokeWidth={2.5}
                fill="url(#gradPoids)" dot={{ r: 3 }} activeDot={{ r: 6 }} />
            </AreaChart>
          </ResponsiveContainer>
        </div>
      </section>

      {/* ── 2. Évolution des macros mensuels ─────────────────── */}
      <section className="evo-section">
        <div className="evo-section-header">
          <h2 className="evo-section-title">🍽️ Évolution des macronutriments (g/jour)</h2>
        </div>
        <div className="chart-container">
          <ResponsiveContainer width="100%" height={260}>
            <LineChart data={macrosMensuelles}>
              <CartesianGrid strokeDasharray="3 3" stroke="#f0ebe0" />
              <XAxis dataKey="mois" tick={{ fontSize: 11 }} />
              <YAxis tick={{ fontSize: 11 }} width={45} />
              <Tooltip content={<TooltipMacros />} />
              <Legend iconType="circle" iconSize={10} />
              <Line type="monotone" dataKey="proteines" name="Protéines"
                stroke="#16a34a" strokeWidth={2} dot={{ r: 4 }} />
              <Line type="monotone" dataKey="glucides" name="Glucides"
                stroke="#f59e0b" strokeWidth={2} dot={{ r: 4 }} />
              <Line type="monotone" dataKey="lipides" name="Lipides"
                stroke="#ef4444" strokeWidth={2} dot={{ r: 4 }} />
            </LineChart>
          </ResponsiveContainer>
        </div>
      </section>

      {/* ── 3. Calories mensuelles + répartition macros ──────── */}
      <div className="evo-two-col">

        {/* Barres calories */}
        <section className="evo-section" style={{ flex: 1 }}>
          <div className="evo-section-header">
            <h2 className="evo-section-title">🔥 Calories moyennes (kcal/jour)</h2>
          </div>
          <div className="chart-container" style={{ padding: '16px 8px' }}>
            <ResponsiveContainer width="100%" height={220}>
              <BarChart data={macrosMensuelles} barSize={32}>
                <CartesianGrid strokeDasharray="3 3" stroke="#f0ebe0" />
                <XAxis dataKey="mois" tick={{ fontSize: 11 }} />
                <YAxis tick={{ fontSize: 11 }} width={45} domain={[1500, 'auto']} />
                <Tooltip formatter={v => [v + ' kcal', 'Calories']} />
                <Bar dataKey="kcal" name="Calories" radius={[6, 6, 0, 0]}>
                  {macrosMensuelles.map((_, i) => (
                    <Cell key={i}
                      fill={i === macrosMensuelles.length - 1 ? '#2d5a27' : '#7bc142'} />
                  ))}
                </Bar>
              </BarChart>
            </ResponsiveContainer>
          </div>
        </section>

        {/* Pie macros */}
        <section className="evo-section" style={{ flex: 1 }}>
          <div className="evo-section-header">
            <h2 className="evo-section-title">🥗 Répartition macros (ce mois)</h2>
          </div>
          <div className="chart-container" style={{ padding: '16px 8px' }}>
            <ResponsiveContainer width="100%" height={220}>
              <PieChart>
                <Pie data={pieData} dataKey="value" nameKey="name"
                  cx="50%" cy="50%" outerRadius={80}
                  label={({ name, percent }) =>
                    `${name} ${(percent * 100).toFixed(0)}%`
                  }
                  labelLine={{ strokeWidth: 1 }}
                >
                  {pieData.map((_, i) => (
                    <Cell key={i} fill={COULEURS_MACROS[i]} />
                  ))}
                </Pie>
                <Tooltip formatter={v => [v + ' g', '']} />
              </PieChart>
            </ResponsiveContainer>
          </div>
        </section>

      </div>

      {/* ── 4. Historique des changements d'objectif ─────────── */}
      <section className="evo-section">
        <div className="evo-section-header">
          <h2 className="evo-section-title">🎯 Historique des objectifs</h2>
        </div>
        <div className="objectif-timeline">
          {historiqueObjectif.map((entry, i) => (
            <div key={i} className="timeline-item">
              <div className="timeline-dot" />
              {i < historiqueObjectif.length - 1 && <div className="timeline-line" />}
              <div className="timeline-content">
                <span className="timeline-date">{entry.date}</span>
                <span className="timeline-objectif">{entry.label}</span>
                {i === historiqueObjectif.length - 1 && (
                  <span className="timeline-current">Actuel</span>
                )}
              </div>
            </div>
          ))}
        </div>
      </section>

      {/* ── 5. Évolution de l'IMC ─────────────────────────────── */}
      {client?.taille && (
        <section className="evo-section">
          <div className="evo-section-header">
            <h2 className="evo-section-title">⚖️ Évolution de l'IMC</h2>
          </div>
          <div className="chart-container">
            <ResponsiveContainer width="100%" height={200}>
              <LineChart
                data={historique.map(h => ({
                  ...h,
                  imc: parseFloat((h.poids / (client.taille * client.taille)).toFixed(2)),
                }))}
              >
                <CartesianGrid strokeDasharray="3 3" stroke="#f0ebe0" />
                <XAxis dataKey="date" tick={{ fontSize: 11 }} />
                <YAxis domain={['auto', 'auto']} tick={{ fontSize: 11 }} width={45} />
                <Tooltip formatter={v => [v, 'IMC']} />
                {/* Zones de référence IMC */}
                <ReferenceLine y={18.5} stroke="#f59e0b" strokeDasharray="4 4"
                  label={{ value: 'Sous-poids 18.5', position: 'insideTopLeft', fontSize: 10, fill: '#f59e0b' }} />
                <ReferenceLine y={25} stroke="#16a34a" strokeDasharray="4 4"
                  label={{ value: 'Normal 25', position: 'insideTopLeft', fontSize: 10, fill: '#16a34a' }} />
                <ReferenceLine y={30} stroke="#ef4444" strokeDasharray="4 4"
                  label={{ value: 'Surpoids 30', position: 'insideTopLeft', fontSize: 10, fill: '#ef4444' }} />
                <Line type="monotone" dataKey="imc" stroke="#6366f1"
                  strokeWidth={2.5} dot={{ r: 3 }} activeDot={{ r: 6 }} name="IMC" />
              </LineChart>
            </ResponsiveContainer>
          </div>
          <div className="imc-legend">
            <span style={{ color: '#f59e0b' }}>■ &lt;18.5 Sous-poids</span>
            <span style={{ color: '#16a34a' }}>■ 18.5–25 Normal</span>
            <span style={{ color: '#f97316' }}>■ 25–30 Surpoids</span>
            <span style={{ color: '#ef4444' }}>■ &gt;30 Obésité</span>
          </div>
        </section>
      )}
    </div>
  );
}
