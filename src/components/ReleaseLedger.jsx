import React, { useState } from 'react';
import { RELEASES, LOADER_FILTERS, MC_VERSION_FILTERS } from '../data/mods';

export default function ReleaseLedger() {
  const [selectedLoader, setSelectedLoader] = useState('All');
  const [selectedVersion, setSelectedVersion] = useState('All');

  const visibleReleases = RELEASES.filter((row) => {
    const loaderMatch = selectedLoader === 'All' || row.loader === selectedLoader;
    const versionMatch = selectedVersion === 'All' || row.minecraft === selectedVersion;
    return loaderMatch && versionMatch;
  });

  const activeScope = [
    selectedLoader !== 'All' ? selectedLoader : null,
    selectedVersion !== 'All' ? `MC ${selectedVersion}` : null,
  ]
    .filter(Boolean)
    .join(' · ');

  return (
    <section id="downloads" className="band" aria-labelledby="downloads-heading">
      <div className="container">
        <div className="section-head">
          <h1 id="downloads-heading" className="page-title">Downloads &amp; Release Ledger</h1>
          <p className="section-head__body">
            Filter compiled builds by mod loader and Minecraft version. Every published artifact
            links directly to GitHub Releases with its SHA-256 verification hash.
          </p>
        </div>

        <div className="ledger-controls">
          <div className="filter-group" role="group" aria-label="Filter releases by mod loader">
            {LOADER_FILTERS.map((loader) => {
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

          <div className="filter-group" role="group" aria-label="Filter releases by Minecraft version">
            {MC_VERSION_FILTERS.map((ver) => {
              const active = selectedVersion === ver;
              return (
                <button
                  key={ver}
                  type="button"
                  className={`btn btn--compact mono ${active ? 'btn--active' : 'btn--secondary'}`}
                  aria-pressed={active}
                  onClick={() => setSelectedVersion(ver)}
                >
                  {ver === 'All' ? 'All versions' : ver}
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
                          download={row.downloadUrl.endsWith('.jar') ? '' : undefined}
                          target={row.downloadUrl.endsWith('.jar') ? undefined : '_blank'}
                          rel={row.downloadUrl.endsWith('.jar') ? undefined : 'noopener noreferrer'}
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
                  No {activeScope ? `${activeScope} ` : ''}builds published yet.
                </strong>{' '}
                Direct JAR downloads and SHA-256 hashes for Fabric, NeoForge, and Forge will appear
                here automatically as soon as Flagship Mod 01 is tagged on GitHub Releases.
              </div>
            </>
          )}
        </div>
      </div>
    </section>
  );
}
