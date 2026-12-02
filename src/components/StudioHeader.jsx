import React, { useState, useEffect } from 'react';
import { StudioMark, IconArrowUpRight, IconMenu } from './Icons';
import { STUDIO_REPO_URL } from '../data/mods';

const NAV_ITEMS = [
  { id: 'home', label: 'Home', href: '#/' },
  { id: 'mods', label: 'Mods', href: '#/mods' },
  { id: 'downloads', label: 'Downloads', href: '#/downloads' },
  { id: 'install', label: 'Install', href: '#/install' },
];

export default function StudioHeader({ currentView, onNavigate }) {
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

  const handleLinkClick = (event, viewId) => {
    event.preventDefault();
    setMenuOpen(false);
    onNavigate(viewId);
  };

  return (
    <header className="studio-header">
      <div className="container studio-header__inner">
        <a
          className="studio-brand"
          href="#/"
          aria-label="ip762 Mods home"
          onClick={(e) => handleLinkClick(e, 'home')}
        >
          <StudioMark className="studio-brand__mark" />
          <span>ip762 Mods</span>
        </a>

        <nav className="studio-nav" aria-label="Primary navigation">
          {NAV_ITEMS.map((item) => {
            const active = currentView === item.id;
            return (
              <a
                key={item.id}
                className={`studio-nav__link ${active ? 'is-current' : ''}`}
                href={item.href}
                aria-current={active ? 'page' : undefined}
                onClick={(e) => handleLinkClick(e, item.id)}
              >
                {item.label}
              </a>
            );
          })}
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
          {NAV_ITEMS.map((item) => {
            const active = currentView === item.id;
            return (
              <a
                key={item.id}
                className={`mobile-drawer__link ${active ? 'is-current' : ''}`}
                href={item.href}
                aria-current={active ? 'page' : undefined}
                onClick={(e) => handleLinkClick(e, item.id)}
              >
                <span>{item.label}</span>
              </a>
            );
          })}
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
