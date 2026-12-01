import React from 'react';
import StudioHeader from './components/StudioHeader';
import HeroPlate from './components/HeroPlate';
import TemporalLoopToy from './components/TemporalLoopToy';
import OrganicLoomToy from './components/OrganicLoomToy';
import ModWorkshop from './components/ModWorkshop';
import ColophonFooter from './components/ColophonFooter';

export default function App() {
  return (
    <>
      <StudioHeader />
      <main id="main-content">
        <HeroPlate />

        <section id="lab" className="band band--surface" aria-labelledby="lab-heading">
          <div className="container">
            <div className="section-head">
              <h2 id="lab-heading">Interactive Web Lab</h2>
              <p className="section-head__body">
                Playable drawing and simulation toys that run locally in your browser with zero
                installs. Built both as standalone instruments for any visitor and as live sketches
                for mechanics we test before bringing them into Minecraft.
              </p>
            </div>

            <div className="lab-stack">
              <TemporalLoopToy />
              <OrganicLoomToy />
            </div>
          </div>
        </section>

        <ModWorkshop />
      </main>
      <ColophonFooter />
    </>
  );
}
