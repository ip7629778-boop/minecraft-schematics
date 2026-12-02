import React, { useState, useEffect, useCallback } from 'react';
import StudioHeader from './components/StudioHeader';
import ModHero from './components/ModHero';
import ModCatalog from './components/ModCatalog';
import ReleaseLedger from './components/ReleaseLedger';
import InstallGuide from './components/InstallGuide';
import CategoryLinks from './components/CategoryLinks';
import StudioFooter from './components/StudioFooter';

const VALID_VIEWS = new Set(['home', 'mods', 'downloads', 'install']);

function readViewFromHash() {
  const cleaned = window.location.hash.replace(/^#\/?/, '').toLowerCase();
  return VALID_VIEWS.has(cleaned) ? cleaned : 'home';
}

export default function App() {
  const [view, setView] = useState(readViewFromHash);

  useEffect(() => {
    const onHashChange = () => {
      setView(readViewFromHash());
      window.scrollTo({ top: 0, behavior: 'auto' });
    };
    window.addEventListener('hashchange', onHashChange);
    return () => window.removeEventListener('hashchange', onHashChange);
  }, []);

  const navigate = useCallback((nextView) => {
    const target = VALID_VIEWS.has(nextView) ? nextView : 'home';
    const nextHash = target === 'home' ? '#/' : `#/${target}`;
    if (window.location.hash !== nextHash) {
      window.location.hash = nextHash;
    } else {
      setView(target);
    }
    window.scrollTo({ top: 0, behavior: 'auto' });
  }, []);

  return (
    <div className="page-shell">
      <StudioHeader currentView={view} onNavigate={navigate} />

      <main id="main-content" className="page-main">
        <div key={view} className="page-view">
          {view === 'home' && <ModHero onNavigate={navigate} />}
          {view === 'mods' && <ModCatalog />}
          {view === 'downloads' && <ReleaseLedger />}
          {view === 'install' && <InstallGuide />}
        </div>

        <CategoryLinks currentView={view} onNavigate={navigate} />
      </main>

      <StudioFooter onNavigate={navigate} />
    </div>
  );
}
