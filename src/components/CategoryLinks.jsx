import React from 'react';
import { IconArrowUpRight } from './Icons';

const ALL_CATEGORIES = [
  {
    id: 'home',
    hash: '#/',
    title: 'Overview & Matrix',
    summary: 'Studio frontispiece and live Minecraft 1.20.1–1.21.5 loader compatibility matrix.',
  },
  {
    id: 'mods',
    hash: '#/mods',
    title: 'Flagship Mods',
    summary: 'Original multi-loader Minecraft mods, mechanics overview, and current bench status.',
  },
  {
    id: 'downloads',
    hash: '#/downloads',
    title: 'Downloads & Ledger',
    summary: 'Filter compiled JARs by Fabric, NeoForge, Forge, and Minecraft version with SHA-256.',
  },
  {
    id: 'install',
    hash: '#/install',
    title: 'Installation Guide',
    summary: 'Loader setup steps, copyable .minecraft/mods paths, and server setup terms.',
  },
];

export default function CategoryLinks({ currentView, onNavigate }) {
  const items = ALL_CATEGORIES.filter((cat) => cat.id !== currentView);

  return (
    <nav className="category-strip" aria-label="Switch category">
      <div className="container">
        <div className="category-strip__grid">
          {items.map((item) => (
            <a
              key={item.id}
              href={item.hash}
              className="category-link"
              onClick={(e) => {
                e.preventDefault();
                onNavigate(item.id);
              }}
            >
              <div className="category-link__top">
                <span className="category-link__title">{item.title}</span>
                <IconArrowUpRight />
              </div>
              <p className="category-link__desc">{item.summary}</p>
            </a>
          ))}
        </div>
      </div>
    </nav>
  );
}
