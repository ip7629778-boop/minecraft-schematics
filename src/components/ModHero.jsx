import React, { useState } from 'react';
import { COMPAT_MATRIX } from '../data/mods';

const VERSIONS = Object.keys(COMPAT_MATRIX);

export default function ModHero({ onNavigate }) {
  const [selectedVersion, setSelectedVersion] = useState(VERSIONS[0]);
  const spec = COMPAT_MATRIX[selectedVersion];

  return (
    <section id="top" className="hero">
      <div className="container hero__grid hero-enter">
        <div className="hero__copy">
          <h1>
            Original Minecraft mods built for <span className="hero__accent">every modern loader.</span>
          </h1>
          <p className="hero__lead">
            Independent gameplay mods engineered from scratch for singleplayer and dedicated
            servers. Direct open-source JARs, verified SHA-256 hashes, and zero ad-link wrappers.
          </p>
          <div className="hero__actions">
            <a
              className="btn btn--primary"
              href="#/downloads"
              onClick={(e) => {
                e.preventDefault();
                onNavigate('downloads');
              }}
            >
              Browse downloads
            </a>
            <a
              className="btn btn--secondary"
              href="#/mods"
              onClick={(e) => {
                e.preventDefault();
                onNavigate('mods');
              }}
            >
              Explore mods
            </a>
          </div>

          <dl className="hero__facts" aria-label="Mod studio specifications">
            <div className="fact-item">
              <dt>Minecraft targets</dt>
              <dd>1.20.1 – 1.21.5</dd>
            </div>
            <div className="fact-item">
              <dt>Loaders</dt>
              <dd>Fabric · NeoForge · Forge</dd>
            </div>
            <div className="fact-item">
              <dt>License</dt>
              <dd>All Rights Reserved</dd>
            </div>
          </dl>
        </div>

        <aside className="matrix-panel" aria-label="Minecraft version and loader compatibility matrix">
          <div className="matrix-panel__head">
            <span className="matrix-panel__title">Loader Target Matrix</span>
            <div className="matrix-panel__tabs" role="tablist" aria-label="Select Minecraft version">
              {VERSIONS.map((ver) => (
                <button
                  key={ver}
                  type="button"
                  role="tab"
                  aria-selected={selectedVersion === ver}
                  className={`ver-tab ${selectedVersion === ver ? 'is-active' : ''}`}
                  onClick={() => setSelectedVersion(ver)}
                >
                  {ver}
                </button>
              ))}
            </div>
          </div>

          <div className="matrix-panel__rows" role="tabpanel">
            {spec.loaders.map((item) => (
              <div key={item.name} className="matrix-row">
                <span className="matrix-row__loader">{item.name}</span>
                <span className="matrix-row__req">{item.requirement}</span>
                <span
                  className={`status-pill ${item.status === 'Target' ? 'status-pill--ok' : ''}`}
                >
                  {item.status}
                </span>
              </div>
            ))}
          </div>

          <div className="matrix-panel__foot">
            <span>RUNTIME {spec.java}</span>
            <span>{spec.environment}</span>
          </div>
        </aside>
      </div>
    </section>
  );
}
