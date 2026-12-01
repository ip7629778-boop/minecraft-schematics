import React from 'react';
import { STUDIO_REPO_URL } from '../data/mods';
import { IconArrowUpRight } from './Icons';

export default function ColophonFooter() {
  return (
    <footer className="colophon">
      <div className="container">
        <div className="colophon__grid">
          <div>
            <h2 className="colophon__heading">ip762 Studio</h2>
            <p>
              An independent software workshop building tactile browser instruments and original
              open-source Minecraft mods. No trackers, no ad wrappers, no inflated metrics.
            </p>
          </div>

          <div>
            <div className="colophon__label">Type &amp; Paper</div>
            <ul className="colophon__list">
              <li>Display: Instrument Serif</li>
              <li>Text: Space Grotesk</li>
              <li>Data: IBM Plex Mono (tabular numerals)</li>
              <li>Palette: Archival Bone, Carbon Ink, Industrial Vermilion</li>
            </ul>
          </div>

          <div>
            <div className="colophon__label">Navigation</div>
            <ul className="colophon__list">
              <li>
                <a href="#top">Frontispiece</a>
              </li>
              <li>
                <a href="#lab">Interactive Web Lab</a>
              </li>
              <li>
                <a href="#works">Mod Workshop</a>
              </li>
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
            </ul>
          </div>
        </div>

        <div className="colophon__bottom">
          <span>ip762 Studio · MIT License</span>
          <span>Published via GitHub Pages</span>
        </div>
      </div>
    </footer>
  );
}
