import React, { useEffect, useRef, useState } from 'react';
import { IconPause } from './Icons';

const MAX_NODES = 340;
const STEP_LEN = 11;
const PERCEPTION_RADIUS = 155;
const KILL_RADIUS = 16;
const BRIDGE_RADIUS = 30;

function createInitialGarden(width, height) {
  const seeds = [
    { x: width * 0.22, y: height * 0.56 },
    { x: width * 0.44, y: height * 0.42 },
    { x: width * 0.62, y: height * 0.58 },
    { x: width * 0.80, y: height * 0.45 },
  ];

  const nodes = seeds.map((s, idx) => ({
    x: s.x,
    y: s.y,
    parent: -1,
    depth: 0,
    seedId: idx,
    isOrigin: true,
    dirX: 0,
    dirY: -1,
    children: 0,
  }));

  const attractors = [];
  for (let i = 0; i < 64; i++) {
    const angle = (i / 64) * Math.PI * 2 + (i % 5) * 0.35;
    const rx = width * (0.12 + ((i * 29) % 76) / 100);
    const ry = height * (0.14 + ((i * 43) % 72) / 100);
    attractors.push({
      x: Math.max(22, Math.min(width - 22, rx + Math.cos(angle) * 12)),
      y: Math.max(22, Math.min(height - 22, ry + Math.sin(angle) * 12)),
      active: true,
    });
  }

  return { nodes, attractors, bridges: [] };
}

export default function OrganicLoomToy() {
  const canvasRef = useRef(null);
  const wrapRef = useRef(null);

  const simRef = useRef({
    width: 760,
    height: 380,
    nodes: [],
    attractors: [],
    bridges: [],
    pointer: { x: 0, y: 0, inside: false },
    cursorPull: true,
    paused: false,
    seedCounter: 3,
  });

  const [paused, setPaused] = useState(false);
  const [cursorPull, setCursorPull] = useState(true);
  const [stats, setStats] = useState({ nodes: 3, bridges: 0, beacons: 42 });

  useEffect(() => {
    const reduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    if (reduced) {
      simRef.current.paused = true;
      setPaused(true);
    }

    const canvas = canvasRef.current;
    const wrap = wrapRef.current;
    if (!canvas || !wrap) return undefined;

    const ctx = canvas.getContext('2d');

    const initSize = () => {
      const rect = wrap.getBoundingClientRect();
      const w = Math.max(260, Math.round(rect.width));
      const h = Math.max(300, Math.min(410, Math.round(w * 0.48)));
      const dpr = Math.min(window.devicePixelRatio || 1, 2);
      canvas.width = Math.round(w * dpr);
      canvas.height = Math.round(h * dpr);
      canvas.style.height = `${h}px`;
      ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
      simRef.current.width = w;
      simRef.current.height = h;
      if (simRef.current.nodes.length === 0) {
        const init = createInitialGarden(w, h);
        simRef.current.nodes = init.nodes;
        simRef.current.attractors = init.attractors;
        simRef.current.bridges = init.bridges;
        // Pre-grow 58 quiet steps so the loom opens as a finished branching lattice with cross-bridges
        for (let step = 0; step < 58; step++) {
          growStep(simRef.current);
        }
      }
    };

    const growStep = (sim) => {
      if (sim.nodes.length >= MAX_NODES) return;

      const influences = new Map();
      const targets = [];

      for (let i = 0; i < sim.attractors.length; i++) {
        if (sim.attractors[i].active) targets.push({ idx: i, x: sim.attractors[i].x, y: sim.attractors[i].y, isPointer: false });
      }
      if (sim.cursorPull && sim.pointer.inside) {
        targets.push({ idx: -1, x: sim.pointer.x, y: sim.pointer.y, isPointer: true });
      }

      for (let t = 0; t < targets.length; t++) {
        const attr = targets[t];
        let closestIdx = -1;
        let closestDist = PERCEPTION_RADIUS;

        for (let n = 0; n < sim.nodes.length; n++) {
          const node = sim.nodes[n];
          if (node.children >= 3) continue;
          const dist = Math.hypot(attr.x - node.x, attr.y - node.y);
          if (dist < KILL_RADIUS) {
            if (!attr.isPointer) {
              sim.attractors[attr.idx].active = false;
            }
            closestIdx = -1;
            break;
          }
          if (dist < closestDist) {
            closestDist = dist;
            closestIdx = n;
          }
        }

        if (closestIdx !== -1) {
          const node = sim.nodes[closestIdx];
          const dx = (attr.x - node.x) / closestDist;
          const dy = (attr.y - node.y) / closestDist;
          const entry = influences.get(closestIdx) || { x: 0, y: 0, count: 0 };
          entry.x += dx;
          entry.y += dy;
          entry.count += 1;
          influences.set(closestIdx, entry);
        }
      }

      if (influences.size === 0) return;

      let addedThisStep = 0;
      for (const [nodeIdx, inf] of influences.entries()) {
        if (sim.nodes.length >= MAX_NODES || addedThisStep >= 3) break;
        const parent = sim.nodes[nodeIdx];
        const mag = Math.hypot(inf.x, inf.y) || 1;
        const nx = parent.x + (inf.x / mag) * STEP_LEN;
        const ny = parent.y + (inf.y / mag) * STEP_LEN;

        if (nx < 16 || nx > sim.width - 16 || ny < 16 || ny > sim.height - 16) continue;

        const newIdx = sim.nodes.length;
        parent.children += 1;
        sim.nodes.push({
          x: nx,
          y: ny,
          parent: nodeIdx,
          depth: parent.depth + 1,
          seedId: parent.seedId,
          isOrigin: false,
          dirX: inf.x / mag,
          dirY: inf.y / mag,
          children: 0,
        });
        addedThisStep += 1;

        // Mend gaps: when a growing tip approaches a separate branch or colony, weave a vermilion cross-bridge
        for (let otherIdx = 0; otherIdx < newIdx; otherIdx++) {
          const other = sim.nodes[otherIdx];
          if (otherIdx === nodeIdx || otherIdx === parent.parent) continue;
          const dist = Math.hypot(nx - other.x, ny - other.y);
          if (dist < BRIDGE_RADIUS && (other.seedId !== parent.seedId || Math.abs(other.depth - parent.depth) > 5)) {
            if (sim.bridges.length < 90) {
              sim.bridges.push({ a: newIdx, b: otherIdx });
            }
            break;
          }
        }
      }
    };

    initSize();
    const ro = new ResizeObserver(initSize);
    ro.observe(wrap);

    let rafId = 0;
    let frame = 0;

    const render = () => {
      const sim = simRef.current;
      frame += 1;

      if (!sim.paused && frame % 3 === 0) {
        growStep(sim);
      }

      const { width, height } = sim;
      ctx.fillStyle = '#FAF8F3';
      ctx.fillRect(0, 0, width, height);

      // Subtle architectural cross-grid dots
      ctx.fillStyle = '#DED8CA';
      for (let x = 32; x < width; x += 48) {
        for (let y = 32; y < height; y += 48) {
          ctx.fillRect(x, y, 1.5, 1.5);
        }
      }

      // Draw active nutrient beacons
      ctx.strokeStyle = '#C9C1B0';
      ctx.lineWidth = 1;
      for (let i = 0; i < sim.attractors.length; i++) {
        const a = sim.attractors[i];
        if (!a.active) continue;
        ctx.beginPath();
        ctx.arc(a.x, a.y, 2.3, 0, Math.PI * 2);
        ctx.stroke();
      }

      // Draw cursor pull reticle when active
      if (sim.cursorPull && sim.pointer.inside) {
        ctx.strokeStyle = 'rgba(184, 53, 20, 0.35)';
        ctx.lineWidth = 1;
        ctx.setLineDash([4, 4]);
        ctx.beginPath();
        ctx.arc(sim.pointer.x, sim.pointer.y, 26, 0, Math.PI * 2);
        ctx.stroke();
        ctx.setLineDash([]);
      }

      // Draw structural filaments in carbon ink
      ctx.strokeStyle = '#161616';
      ctx.lineCap = 'round';
      for (let i = 0; i < sim.nodes.length; i++) {
        const n = sim.nodes[i];
        if (n.parent === -1) continue;
        const p = sim.nodes[n.parent];
        ctx.lineWidth = Math.max(0.85, 2.2 - n.depth * 0.08);
        ctx.beginPath();
        ctx.moveTo(p.x, p.y);
        ctx.lineTo(n.x, n.y);
        ctx.stroke();
      }

      // Draw mended cross-bridges in Industrial Vermilion
      ctx.strokeStyle = '#B83514';
      ctx.lineWidth = 1.25;
      for (let i = 0; i < sim.bridges.length; i++) {
        const br = sim.bridges[i];
        const a = sim.nodes[br.a];
        const b = sim.nodes[br.b];
        if (!a || !b) continue;
        ctx.beginPath();
        ctx.moveTo(a.x, a.y);
        ctx.lineTo(b.x, b.y);
        ctx.stroke();
      }

      // Draw origin seed rings
      for (let i = 0; i < sim.nodes.length; i++) {
        const n = sim.nodes[i];
        if (!n.isOrigin) continue;
        ctx.fillStyle = '#FAF8F3';
        ctx.strokeStyle = '#B83514';
        ctx.lineWidth = 1.6;
        ctx.beginPath();
        ctx.arc(n.x, n.y, 4.5, 0, Math.PI * 2);
        ctx.fill();
        ctx.stroke();
      }

      if (frame % 10 === 0) {
        let activeBeacons = 0;
        for (let i = 0; i < sim.attractors.length; i++) {
          if (sim.attractors[i].active) activeBeacons += 1;
        }
        setStats({
          nodes: sim.nodes.length,
          bridges: sim.bridges.length,
          beacons: activeBeacons,
        });
      }

      rafId = window.requestAnimationFrame(render);
    };

    rafId = window.requestAnimationFrame(render);

    return () => {
      window.cancelAnimationFrame(rafId);
      ro.disconnect();
    };
  }, []);

  const plantSeedAt = (event) => {
    const canvas = canvasRef.current;
    const sim = simRef.current;
    if (!canvas) return;
    const rect = canvas.getBoundingClientRect();
    const x = Math.max(18, Math.min(sim.width - 18, event.clientX - rect.left));
    const y = Math.max(18, Math.min(sim.height - 18, event.clientY - rect.top));

    if (sim.paused) {
      sim.paused = false;
      setPaused(false);
    }

    if (sim.nodes.length < MAX_NODES - 4) {
      sim.nodes.push({
        x,
        y,
        parent: -1,
        depth: 0,
        seedId: sim.seedCounter++,
        isOrigin: true,
        dirX: 0,
        dirY: -1,
        children: 0,
      });
    }

    // Ring of local beacons around newly planted seed so it sprouts immediately
    for (let k = 0; k < 6; k++) {
      const ang = (k / 6) * Math.PI * 2 + Math.random() * 0.5;
      const dist = 34 + Math.random() * 52;
      const bx = Math.max(20, Math.min(sim.width - 20, x + Math.cos(ang) * dist));
      const by = Math.max(20, Math.min(sim.height - 20, y + Math.sin(ang) * dist));
      sim.attractors.push({ x: bx, y: by, active: true });
    }
  };

  const scatterBeacons = () => {
    const sim = simRef.current;
    if (sim.paused) {
      sim.paused = false;
      setPaused(false);
    }
    for (let i = 0; i < 24; i++) {
      sim.attractors.push({
        x: 24 + Math.random() * (sim.width - 48),
        y: 24 + Math.random() * (sim.height - 48),
        active: true,
      });
    }
  };

  const resetLoom = () => {
    const sim = simRef.current;
    const init = createInitialGarden(sim.width, sim.height);
    sim.nodes = init.nodes;
    sim.attractors = init.attractors;
    sim.bridges = init.bridges;
    sim.seedCounter = 3;
    setStats({ nodes: init.nodes.length, bridges: 0, beacons: init.attractors.length });
  };

  const toggleCursorPull = () => {
    const next = !cursorPull;
    simRef.current.cursorPull = next;
    setCursorPull(next);
  };

  const togglePause = () => {
    const next = !paused;
    simRef.current.paused = next;
    setPaused(next);
  };

  return (
    <article className="instrument-block" aria-labelledby="instrument-loom-heading">
      <div className="instrument-block__info">
        <h3 id="instrument-loom-heading">Filament Growth Loom</h3>
        <p>
          Click anywhere on the sheet to plant a vermilion seed. Carbon-ink filaments steer toward
          open beacons and your pointer, split along tension paths, and knit vermilion cross-bridges
          where separate branches meet.
        </p>
        <dl className="instrument-specs">
          <div className="instrument-specs__row">
            <dt>Active nodes</dt>
            <dd>{stats.nodes} / {MAX_NODES}</dd>
          </div>
          <div className="instrument-specs__row">
            <dt>Cross-bridges</dt>
            <dd>{stats.bridges}</dd>
          </div>
          <div className="instrument-specs__row">
            <dt>Open beacons</dt>
            <dd>{stats.beacons}</dd>
          </div>
        </dl>
      </div>

      <div className="plate">
        <div className="plate__bar">
          <span className="plate__title">
            <span
              className={`live-dot ${paused ? 'live-dot--idle' : ''}`}
              aria-hidden="true"
            />
            Differential Lattice
          </span>
          <div className="plate__metrics">
            <span>NODES {stats.nodes}</span>
            <span>BRIDGES {stats.bridges}</span>
            <span>BEACONS {stats.beacons}</span>
          </div>
        </div>

        <div className="plate__canvas-wrap" ref={wrapRef}>
          <canvas
            ref={canvasRef}
            className="plate__canvas"
            aria-label="Filament growth loom. Click to plant new seed nodes and move your pointer to guide branching growth."
            onPointerDown={plantSeedAt}
            onPointerMove={(e) => {
              const rect = e.currentTarget.getBoundingClientRect();
              simRef.current.pointer = {
                x: e.clientX - rect.left,
                y: e.clientY - rect.top,
                inside: true,
              };
            }}
            onPointerLeave={() => {
              simRef.current.pointer.inside = false;
            }}
          />
        </div>

        <div className="plate__bar plate__bar--bottom">
          <span className="plate__hint">
            Click to plant a seed ring; hover to steer live filament tips.
          </span>
          <div className="plate__controls">
            <button
              type="button"
              className="btn btn--secondary btn--compact"
              onClick={scatterBeacons}
            >
              Scatter beacons
            </button>
            <button
              type="button"
              className={`btn btn--compact ${cursorPull ? 'btn--active' : 'btn--secondary'}`}
              onClick={toggleCursorPull}
              aria-pressed={cursorPull}
            >
              {cursorPull ? 'Cursor pull: on' : 'Cursor pull: off'}
            </button>
            <button
              type="button"
              className="btn btn--secondary btn--compact"
              onClick={resetLoom}
            >
              Reseed loom
            </button>
            <button
              type="button"
              className="btn btn--secondary btn--compact"
              onClick={togglePause}
              aria-pressed={paused}
            >
              <IconPause paused={paused} />
              <span>{paused ? 'Resume' : 'Pause'}</span>
            </button>
          </div>
        </div>
      </div>
    </article>
  );
}
