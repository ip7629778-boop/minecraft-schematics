import React from 'react';
import StudioHeader from './components/StudioHeader';
import ModHero from './components/ModHero';
import ModCatalog from './components/ModCatalog';
import ReleaseLedger from './components/ReleaseLedger';
import InstallGuide from './components/InstallGuide';
import StudioFooter from './components/StudioFooter';

export default function App() {
  return (
    <>
      <StudioHeader />
      <main id="main-content">
        <ModHero />
        <ModCatalog />
        <ReleaseLedger />
        <InstallGuide />
      </main>
      <StudioFooter />
    </>
  );
}
