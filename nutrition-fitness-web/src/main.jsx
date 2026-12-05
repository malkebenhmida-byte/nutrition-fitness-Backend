import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { GoogleOAuthProvider } from '@react-oauth/google'
import './index.css'
import App from './App.jsx'

// Client ID WEB Google (Application Web - pas Android)
// À créer dans Google Cloud Console → APIs & Services → Identifiants → Application Web
// Origines JS autorisées : http://localhost:5173  http://localhost:5174
const GOOGLE_CLIENT_ID =
  '850298615839-3tt7bpvsp350h8f0one5qgtdgej5sffl.apps.googleusercontent.com';
createRoot(document.getElementById('root')).render(
  <StrictMode>
    <GoogleOAuthProvider clientId={GOOGLE_CLIENT_ID}>
      <App />
    </GoogleOAuthProvider>
  </StrictMode>,
)
