import React from 'react';
import { STUDIO_REPO_URL, STUDIO_RELEASES_URL, STUDIO_ISSUES_URL } from '../data/mods';
import { IconArrowUpRight } from './Icons';

export default function StudioFooter() {
  return (
    <footer className="studio-footer">
      <div className="container">
        <div className="studio-footer__grid">
          <div>
            <h2 className="studio-footer__heading">ip762 Mods</h2>
            <p>
              Independent open-source Minecraft mods engineered for Fabric, NeoForge, and Forge.
              Direct GitHub artifacts, zero tracking, zero ad-link redirects.
            </p>
          </div>

          <div>
            <div className="studio-footer__label">Sections</div>
            <ul className="studio-footer__list">
              <li>
                <a href="#top">Compatibility Matrix</a>
              </li>
              <li>
                <a href="#mods">Flagship Mods</a>
              </li>
              <li>
                <a href="#downloads">Release Ledger</a>
              </li>
              <li>
                <a href="#install">Installation Guide</a>
              </li>
            </ul>
          </div>

          <div>
            <div className="studio-footer__label">Repository</div>
            <ul className="studio-footer__list">
              <li>
                <a
                  href={STUDIO_REPO_URL}
                  target="_blank"
                  rel="noopener noreferrer"
                  style={{ display: 'inline-flex', alignItems: 'center', gap: '4px' }}
                >
                  <span>GitHub source</span>
                  <IconArrowUpRight />
                </a>
              </li>
              <li>
                <a
                  href={STUDIO_RELEASES_URL}
                  target="_blank"
                  rel="noopener noreferrer"
                  style={{ display: 'inline-flex', alignItems: 'center', gap: '4px' }}
                >
                  <span>Releases &amp; JARs</span>
                  <IconArrowUpRight />
                </a>
              </li>
              <li>
                <a
                  href={STUDIO_ISSUES_URL}
                  target="_blank"
                  rel="noopener noreferrer"
                  style={{ display: 'inline-flex', alignItems: 'center', gap: '4px' }}
                >
                  <span>Report a bug</span>
                  <IconArrowUpRight />
                </a>
              </li>
            </ul>
          </div>
        </div>

        <div className="studio-footer__bottom">
          <span>ip762 Mods · MIT License</span>
          <span>Not an official Minecraft product · Not approved by or associated with Mojang or Microsoft</span>
        </div>
      </div>
    </footer>
  );
}
