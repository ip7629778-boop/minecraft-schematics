import React, { useState } from 'react';
import { LOADER_GUIDES, MODS_FOLDER_PATHS } from '../data/mods';
import { IconCopy } from './Icons';

const LOADERS = Object.keys(LOADER_GUIDES);
const PLATFORMS = Object.keys(MODS_FOLDER_PATHS);

export default function InstallGuide() {
  const [loader, setLoader] = useState(LOADERS[0]);
  const [platform, setPlatform] = useState(PLATFORMS[0]);
  const [copied, setCopied] = useState(false);

  const guide = LOADER_GUIDES[loader];
  const folderPath = MODS_FOLDER_PATHS[platform];

  const handleCopy = async () => {
    try {
      await navigator.clipboard.writeText(folderPath);
      setCopied(true);
      window.setTimeout(() => setCopied(false), 1800);
    } catch {
      setCopied(false);
    }
  };

  return (
    <section id="install" className="band band--elevated" aria-labelledby="install-heading">
      <div className="container">
        <div className="section-head">
          <h1 id="install-heading" className="page-title">Installation &amp; Modpack Guide</h1>
          <p className="section-head__body">
            Standard drop-in installation for Minecraft clients and dedicated servers. Pick your
            loader and operating system below for exact requirements and folder paths.
          </p>
        </div>

        <div className="install-grid">
          <div className="install-card">
            <div className="filter-group" role="tablist" aria-label="Select mod loader">
              {LOADERS.map((name) => (
                <button
                  key={name}
                  type="button"
                  role="tab"
                  aria-selected={loader === name}
                  className={`btn btn--compact ${loader === name ? 'btn--active' : 'btn--secondary'}`}
                  onClick={() => setLoader(name)}
                >
                  {name}
                </button>
              ))}
            </div>

            <div className="install-dep">{guide.dependency}</div>

            <ol className="install-steps">
              {guide.steps.map((step, idx) => (
                <li key={step}>
                  <span className="install-steps__num">{`0${idx + 1}`}</span>
                  <span>{step}</span>
                </li>
              ))}
            </ol>
          </div>

          <div className="install-card">
            <h3>Default mods folder</h3>
            <div className="filter-group" role="tablist" aria-label="Select operating system">
              {PLATFORMS.map((os) => (
                <button
                  key={os}
                  type="button"
                  role="tab"
                  aria-selected={platform === os}
                  className={`btn btn--compact ${platform === os ? 'btn--active' : 'btn--secondary'}`}
                  onClick={() => {
                    setPlatform(os);
                    setCopied(false);
                  }}
                >
                  {os}
                </button>
              ))}
            </div>

            <div className="path-box">
              <code>{folderPath}</code>
              <button
                type="button"
                className="btn btn--secondary btn--compact"
                onClick={handleCopy}
                aria-label={`Copy ${platform} mods folder path`}
              >
                <IconCopy copied={copied} />
                <span>{copied ? 'Copied' : 'Copy path'}</span>
              </button>
            </div>

            <ul className="policy-list">
              <li>
                <strong>License:</strong> All Rights Reserved — please download from official ip762
                Mods, Modrinth, or CurseForge links only; no unauthorized re-uploads.
              </li>
              <li>
                <strong>Servers:</strong> Drop the matching loader JAR into your dedicated server{' '}
                <span className="mono">mods/</span> directory and restart.
              </li>
            </ul>
          </div>
        </div>
      </div>
    </section>
  );
}
