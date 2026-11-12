import { useState } from 'react';

export default function PasswordInput({ name, value, onChange, placeholder, autoComplete }) {
  const [visible, setVisible] = useState(false);

  return (
    <div style={{ position: 'relative', display: 'flex', alignItems: 'center' }}>
      <input
        type={visible ? 'text' : 'password'}
        name={name}
        value={value}
        onChange={onChange}
        placeholder={placeholder}
        autoComplete={autoComplete || 'off'}
        style={{ paddingRight: '40px', width: '100%' }}
        required
      />
      <button
        type="button"
        onClick={() => setVisible(v => !v)}
        tabIndex={-1}
        aria-label={visible ? 'Masquer' : 'Afficher'}
        style={{
          position: 'absolute',
          right: '12px',
          background: 'none',
          border: 'none',
          cursor: 'pointer',
          padding: 0,
          color: '#9ca3af',
          display: 'flex',
          alignItems: 'center',
        }}
      >
        {visible ? (
          /* Eye-off icon */
          <svg xmlns="http://www.w3.org/2000/svg" width="18" height="18" fill="none"
            viewBox="0 0 24 24" stroke="currentColor" strokeWidth="2">
            <path strokeLinecap="round" strokeLinejoin="round"
              d="M13.875 18.825A10.05 10.05 0 0112 19c-5 0-9-4-9-7
                 a9.77 9.77 0 012.168-3.568M6.343 6.343A9.956 9.956 0
                 0112 5c5 0 9 4 9 7a9.956 9.956 0 01-4.343 5.657M15
                 12a3 3 0 11-6 0 3 3 0 016 0zM3 3l18 18" />
          </svg>
        ) : (
          /* Eye icon */
          <svg xmlns="http://www.w3.org/2000/svg" width="18" height="18" fill="none"
            viewBox="0 0 24 24" stroke="currentColor" strokeWidth="2">
            <path strokeLinecap="round" strokeLinejoin="round"
              d="M15 12a3 3 0 11-6 0 3 3 0 016 0z" />
            <path strokeLinecap="round" strokeLinejoin="round"
              d="M2.458 12C3.732 7.943 7.523 5 12 5c4.477 0
                 8.268 2.943 9.542 7-1.274 4.057-5.065 7-9.542
                 7-4.477 0-8.268-2.943-9.542-7z" />
          </svg>
        )}
      </button>
    </div>
  );
}
