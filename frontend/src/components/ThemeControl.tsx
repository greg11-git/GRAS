import { useEffect, useState } from 'react';

type Theme = 'system' | 'dark' | 'light';
function storedTheme(): Theme {
  try {
    const value = localStorage.getItem('gras.theme');
    return value === 'dark' || value === 'light' ? value : 'system';
  } catch { return 'system'; }
}

export function ThemeControl() {
  const [theme, setTheme] = useState<Theme>(storedTheme);
  useEffect(() => {
    const preference = window.matchMedia('(prefers-color-scheme: dark)');
    const apply = () => {
      const resolved = theme === 'system' ? (preference.matches ? 'dark' : 'light') : theme;
      document.documentElement.dataset.theme = resolved;
      document.querySelector('meta[name="theme-color"]')?.setAttribute('content', resolved === 'dark' ? '#101116' : '#f5f4f0');
    };
    apply();
    preference.addEventListener('change', apply);
    try { localStorage.setItem('gras.theme', theme); } catch { /* Theme still works without storage. */ }
    return () => preference.removeEventListener('change', apply);
  }, [theme]);
  return <label className="theme-control"><span aria-hidden="true">◐</span><span className="sr-only">Apparence</span>
    <select aria-label="Apparence" value={theme} onChange={event => setTheme(event.target.value as Theme)}>
      <option value="system">Système</option><option value="dark">Sombre</option><option value="light">Clair</option>
    </select>
  </label>;
}
