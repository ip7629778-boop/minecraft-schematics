import React from 'react';
import { MODS, ENGINEERING_STANDARDS, STUDIO_REPO_URL } from '../data/mods';
import { IconArrowUpRight } from './Icons';

export default function ModCatalog() {
  return (
    <section id="mods" className="band band--elevated" aria-labelledby="mods-heading">
      <div className="container">
        <div className="section-head">
          <h1 id="mods-heading" className="page-title">Flagship Mods</h1>
          <p className="section-head__body">
            Every project in this catalog is built as a standalone gameplay mod with full
            singleplayer and multiplayer support. New releases appear here automatically once
            published.
          </p>
        </div>

        {MODS.length > 0 ? (
          <div className="mod-spreads">
            {MODS.map((mod) => (
              <article key={mod.id} className="mod-spread">
                <div>
                  <h3 className="mod-spread__title">{mod.name}</h3>
                  <p>{mod.tagline}</p>
                  <div className="mod-spread__tags">
                    <span className="tag-inline">{mod.status}</span>
                    {mod.loaders.map((loader) => (
                      <span key={loader} className="tag-inline">
                        {loader}
                      </span>
                    ))}
                    <span className="tag-inline">{mod.minecraftVersions}</span>
                    {mod.environment && <span className="tag-inline">{mod.environment}</span>}
                  </div>
                </div>

                <div>
                  <p>{mod.summary}</p>
                  <div className="mod-spread__actions">
                    {mod.downloadUrl && (
                      <a
                        className="btn btn--primary btn--compact"
                        href={mod.downloadUrl}
                        download={mod.downloadUrl.endsWith('.jar') ? '' : undefined}
                        target={mod.downloadUrl.endsWith('.jar') ? undefined : '_blank'}
                        rel={mod.downloadUrl.endsWith('.jar') ? undefined : 'noopener noreferrer'}
                      >
                        <span>Download latest JAR</span>
                        <IconArrowUpRight />
                      </a>
                    )}
                    {mod.repoUrl && (
                      <a
                        className="btn btn--secondary btn--compact"
                        href={mod.repoUrl}
                        target="_blank"
                        rel="noopener noreferrer"
                      >
                        <span>Inspect source</span>
                        <IconArrowUpRight />
                      </a>
                    )}
                  </div>
                </div>
              </article>
            ))}
          </div>
        ) : (
          <div className="bench-grid">
            <article className="bench-slot" aria-label="Next flagship mod in development">
              <h3 className="bench-slot__title">Flagship Mod 01 — In Development</h3>
              <p>
                Our first large-scale original mod is currently in design and prototyping. Rather
                than rushing out small single-block utilities, this release targets deeper
                mechanics, custom world interaction, and clean performance on both clients and
                dedicated servers.
              </p>

              <dl className="bench-slot__specs">
                <div>
                  <dt>Target loaders</dt>
                  <dd>Fabric · NeoForge · Forge</dd>
                </div>
                <div>
                  <dt>Target Minecraft</dt>
                  <dd>1.20.1 / 1.21.1 – 1.21.5</dd>
                </div>
                <div>
                  <dt>Multiplayer</dt>
                  <dd>Client + Dedicated Server</dd>
                </div>
                <div>
                  <dt>Registry file</dt>
                  <dd>src/data/mods.js</dd>
                </div>
              </dl>

              <div>
                <a
                  className="btn btn--secondary btn--compact"
                  href={STUDIO_REPO_URL}
                  target="_blank"
                  rel="noopener noreferrer"
                >
                  <span>Watch repository on GitHub</span>
                  <IconArrowUpRight />
                </a>
              </div>
            </article>

            <div className="bench-list" aria-label="Mod engineering standards">
              {ENGINEERING_STANDARDS.map((item) => (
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
      </div>
    </section>
  );
}
