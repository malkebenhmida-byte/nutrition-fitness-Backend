import { useState, useEffect } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import {
  LineChart, Line, XAxis, YAxis, CartesianGrid,
  Tooltip, ResponsiveContainer, ReferenceLine,
} from 'recharts';
import api from '../api/api';

const OBJECTIF_LABELS = {
  perdre_poids: 'Perdre du poids',
  gagne_poids: 'Prendre de la masse',
  maintenir_masse: 'Maintenir le poids',
  ameliorer_condition: 'Améliorer la condition',
};

export default function EvolutionClient() {
  const { clientId } = useParams();
  const navigate = useNavigate();

  const [client, setClient] = useState(null);
  const [historique, setHistorique] = useState([]);
  const [periode, setPeriode] = useState('30'); // days
  const [objectifAtteint, setObjectifAtteint] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    fetchData();
  }, [clientId, periode]);

  const fetchData = async () => {
    setLoading(true);
    try {
      const [clientRes, histRes] = await Promise.all([
        api.get(`/api/pro/clients/${clientId}`),
        api.get(`/api/pro/clients/${clientId}/poids?jours=${periode}`),
      ]);
      setClient(clientRes.data);
      setHistorique(histRes.data.historique || []);
      setObjectifAtteint(histRes.data.objectifAtteint);
    } catch (err) {
      if (err.response?.status === 401) navigate('/login');
      else if (err.response?.status === 403) setError('Ce client n\'a pas donné son consentement.');
      else setError('Impossible de charger les données.');
    } finally {
      setLoading(false);
    }
  };

  if (loading) return <div className="page-container"><p className="loading-text">Chargement…</p></div>;
  if (error) return (
    <div className="page-container">
      <button className="btn-back" onClick={() => navigate('/dashboard')}>← Mes clients</button>
      <div className="alert alert-error">{error}</div>
    </div>
  );

  const poidsInitial = historique[0]?.poids;
  const poidsCourant = historique[historique.length - 1]?.poids;
  const variation = poidsInitial && poidsCourant
    ? (poidsCourant - poidsInitial).toFixed(1)
    : null;

  return (
    <div className="page-container">
      <button className="btn-back" onClick={() => navigate('/dashboard')}>← Mes clients</button>

      <div className="page-header">
        <h1>Évolution de {client?.prenom} {client?.nom}</h1>
      </div>

      {/* Indicateur d'objectif */}
      <div className={`objectif-indicator ${objectifAtteint ? 'atteint' : 'en-cours'}`}>
        <div className="objectif-icon">{objectifAtteint ? '✅' : '🎯'}</div>
        <div>
          <p className="objectif-label">Objectif : {OBJECTIF_LABELS[client?.objectif] || '—'}</p>
          <p className="objectif-status">
            {objectifAtteint
              ? 'Objectif atteint !'
              : 'En cours d\'atteinte'}
          </p>
        </div>
      </div>

      {/* Stats rapides */}
      {historique.length > 0 && (
        <div className="stats-row">
          <div className="stat-card">
            <span className="stat-value">{poidsInitial} kg</span>
            <span className="stat-label">Poids initial</span>
          </div>
          <div className="stat-card">
            <span className="stat-value">{poidsCourant} kg</span>
            <span className="stat-label">Poids actuel</span>
          </div>
          <div className="stat-card">
            <span className={`stat-value ${variation > 0 ? 'positive' : variation < 0 ? 'negative' : ''}`}>
              {variation !== null ? (variation > 0 ? '+' : '') + variation + ' kg' : '—'}
            </span>
            <span className="stat-label">Variation</span>
          </div>
        </div>
      )}

      {/* Sélecteur de période */}
      <div className="periode-selector">
        <span>Période :</span>
        {['7', '30', '90'].map(j => (
          <button key={j}
            className={`btn-periode ${periode === j ? 'active' : ''}`}
            onClick={() => setPeriode(j)}>
            {j === '7' ? '7 jours' : j === '30' ? '1 mois' : '3 mois'}
          </button>
        ))}
      </div>

      {/* Graphique */}
      {historique.length === 0 ? (
        <p className="empty-text">Aucune donnée de poids sur cette période.</p>
      ) : (
        <div className="chart-container">
          <ResponsiveContainer width="100%" height={300}>
            <LineChart data={historique}>
              <CartesianGrid strokeDasharray="3 3" />
              <XAxis dataKey="date" tick={{ fontSize: 12 }} />
              <YAxis domain={['auto', 'auto']} unit=" kg" tick={{ fontSize: 12 }} />
              <Tooltip formatter={v => v + ' kg'} />
              {client?.objectifPoids && (
                <ReferenceLine y={client.objectifPoids} stroke="#22c55e"
                  strokeDasharray="5 5" label="Objectif" />
              )}
              <Line type="monotone" dataKey="poids" stroke="#16a34a"
                strokeWidth={2} dot={{ r: 4 }} activeDot={{ r: 6 }} />
            </LineChart>
          </ResponsiveContainer>
        </div>
      )}
    </div>
  );
}
