import React, { useState, useEffect } from 'react';
import { StudioMark, IconArrowUpRight, IconMenu } from './Icons';
import { STUDIO_REPO_URL } from '../data/mods';

const NAV_ITEMS = [
  { label: 'Mods', href: '#mods' },
  { label: 'Downloads', href: '#downloads' },
  { label: 'Install', href: '#install' },
];

export default function StudioHeader() {
  const [menuOpen, setMenuOpen] = useState(false);

  useEffect(() => {
    const onKeyDown = (event) => {
      if (event.key === 'Escape') {
        setMenuOpen(false);
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, []);

  return (
    <header className="studio-header">
      <div className="container studio-header__inner">
        <a className="studio-brand" href="#top" aria-label="ip762 Mods home">
          <StudioMark className="studio-brand__mark" />
          <span>ip762 Mods</span>
        </a>

        <nav className="studio-nav" aria-label="Primary navigation">
          {NAV_ITEMS.map((item) => (
            <a key={item.href} className="studio-nav__link" href={item.href}>
              {item.label}
            </a>
          ))}
          <a
            className="studio-nav__link"
            href={STUDIO_REPO_URL}
            target="_blank"
            rel="noopener noreferrer"
          >
            <span>GitHub</span>
            <IconArrowUpRight />
          </a>
        </nav>

        <button
          type="button"
          className="studio-menu-btn"
          aria-label={menuOpen ? 'Close navigation menu' : 'Open navigation menu'}
          aria-expanded={menuOpen}
          aria-controls="mobile-nav-drawer"
          onClick={() => setMenuOpen((prev) => !prev)}
        >
          <IconMenu open={menuOpen} />
        </button>
      </div>

      <nav
        id="mobile-nav-drawer"
        className={`mobile-drawer ${menuOpen ? 'is-open' : ''}`}
        aria-label="Mobile navigation"
      >
        <div className="container mobile-drawer__list">
          {NAV_ITEMS.map((item) => (
            <a
              key={item.href}
              className="mobile-drawer__link"
              href={item.href}
              onClick={() => setMenuOpen(false)}
            >
              <span>{item.label}</span>
            </a>
          ))}
          <a
            className="mobile-drawer__link"
            href={STUDIO_REPO_URL}
            target="_blank"
            rel="noopener noreferrer"
            onClick={() => setMenuOpen(false)}
          >
            <span>GitHub repository</span>
            <IconArrowUpRight />
          </a>
        </div>
      </nav>
    </header>
  );
}
