import React, { useState } from 'react';
import {
  MODS,
  RELEASES,
  LOADER_TARGETS,
  STUDIO_BENCH,
  STUDIO_REPO_URL,
} from '../data/mods';
import { IconArrowUpRight } from './Icons';

export default function ModWorkshop() {
  const [selectedLoader, setSelectedLoader] = useState('All');

  const visibleReleases =
    selectedLoader === 'All'
      ? RELEASES
      : RELEASES.filter((row) => row.loader === selectedLoader);

  return (
    <section id="works" className="band" aria-labelledby="works-heading">
      <div className="container">
        <div className="section-head">
          <h2 id="works-heading">Minecraft Mod Workshop</h2>
          <p className="section-head__body">
            The previous catalog was cleared to build fewer, deeper mods with original gameplay
            systems. Every future flagship release mounts directly into this monograph and ledger.
          </p>
        </div>

        {MODS.length > 0 ? (
          <div className="mod-spreads">
            {MODS.map((mod) => (
              <article key={mod.id} className="mod-spread">
                <div>
                  <h3 className="mod-spread__title">{mod.name}</h3>
                  <p>{mod.tagline}</p>
                  <div className="mod-spread__meta">
                    <span className="tag-inline">{mod.status}</span>
                    {mod.loaders.map((loader) => (
                      <span key={loader} className="tag-inline">
                        {loader}
                      </span>
                    ))}
                    <span className="tag-inline">{mod.minecraftVersions}</span>
                  </div>
                </div>
                <div>
                  <p>{mod.summary}</p>
                  {mod.repoUrl && (
                    <div style={{ marginTop: '18px' }}>
                      <a
                        className="btn btn--secondary btn--compact"
                        href={mod.repoUrl}
                        target="_blank"
                        rel="noopener noreferrer"
                      >
                        <span>Inspect repository</span>
                        <IconArrowUpRight />
                      </a>
                    </div>
                  )}
                </div>
              </article>
            ))}
          </div>
        ) : (
          <div className="bench-grid">
            <div>
              <h3 className="bench-heading">On the drafting bench</h3>
              <p>
                Flagship Mod 01 is currently in early systems design. Rather than shipping another
                small utility wrapper or clone, the studio is prototyping larger mechanical worlds
                and releasing them here only once client and server builds pass full multi-loader
                verification.
              </p>
              <div style={{ marginTop: '22px' }}>
                <a
                  className="btn btn--secondary"
                  href={STUDIO_REPO_URL}
                  target="_blank"
                  rel="noopener noreferrer"
                >
                  <span>Follow repository updates</span>
                  <IconArrowUpRight />
                </a>
              </div>
            </div>

            <div className="bench-list" aria-label="Engineering standards for upcoming mods">
              {STUDIO_BENCH.map((item) => (
                <div key={item.label} className="bench-item">
                  <div className="bench-item__label">{item.label}</div>
                  <div className="bench-item__content">
                    <h3>{item.title}</h3>
                    <p>{item.detail}</p>
                  </div>
                </div>
              ))}
            </div>
          </div>
        )}

        <div id="releases">
          <div className="ledger-head">
            <h3>Multi-Loader Release Ledger</h3>
            <div className="filter-group" role="group" aria-label="Filter releases by mod loader">
              {LOADER_TARGETS.map((loader) => {
                const active = selectedLoader === loader;
                return (
                  <button
                    key={loader}
                    type="button"
                    className={`btn btn--compact ${active ? 'btn--active' : 'btn--secondary'}`}
                    aria-pressed={active}
                    onClick={() => setSelectedLoader(loader)}
                  >
                    {loader === 'All' ? 'All loaders' : loader}
                  </button>
                );
              })}
            </div>
          </div>

          <div className="ledger-wrap">
            {visibleReleases.length > 0 ? (
              <div className="ledger-scroll">
                <table className="ledger-table">
                  <thead>
                    <tr>
                      <th scope="col">Mod</th>
                      <th scope="col">Version</th>
                      <th scope="col">Loader</th>
                      <th scope="col">Minecraft</th>
                      <th scope="col">Released</th>
                      <th scope="col">SHA-256</th>
                      <th scope="col">Artifact</th>
                    </tr>
                  </thead>
                  <tbody>
                    {visibleReleases.map((row) => (
                      <tr key={row.id}>
                        <td>{row.modName}</td>
                        <td className="mono">{row.version}</td>
                        <td className="mono">{row.loader}</td>
                        <td className="mono">{row.minecraft}</td>
                        <td className="mono">{row.date}</td>
                        <td className="mono">{row.sha256}</td>
                        <td>
                          <a
                            href={row.downloadUrl}
                            target="_blank"
                            rel="noopener noreferrer"
                          >
                            Download JAR
                          </a>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            ) : (
              <>
                <div className="ledger-scroll">
                  <table className="ledger-table" aria-hidden="true">
                    <thead>
                      <tr>
                        <th scope="col">Mod</th>
                        <th scope="col">Version</th>
                        <th scope="col">Loader</th>
                        <th scope="col">Minecraft</th>
                        <th scope="col">Released</th>
                        <th scope="col">SHA-256</th>
                        <th scope="col">Artifact</th>
                      </tr>
                    </thead>
                  </table>
                </div>
                <div className="ledger-empty-box">
                  <strong>
                    No {selectedLoader === 'All' ? '' : `${selectedLoader} `}builds published yet.
                  </strong>{' '}
                  Verified builds for Fabric, NeoForge, and Forge across Minecraft 1.20.1–1.21.5
                  will populate this ledger automatically from{' '}
                  <span className="mono">src/data/mods.js</span> as soon as Flagship Mod 01 ships.
                </div>
              </>
            )}
          </div>
        </div>
      </div>
    </section>
  );
}
