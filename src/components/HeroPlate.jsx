import React, { useEffect, useRef, useState } from 'react';
import { IconArrowUpRight, IconPause } from './Icons';
import { STUDIO_REPO_URL } from '../data/mods';

function LetterPressWord({ text }) {
  const [hoveredIdx, setHoveredIdx] = useState(-1);

  return (
    <span
      className="ink-word"
      onMouseLeave={() => setHoveredIdx(-1)}
    >
      {text.split('').map((char, idx) => {
        const dist = hoveredIdx === -1 ? 99 : Math.abs(idx - hoveredIdx);
        const lift = dist === 0 ? -4 : dist === 1 ? -2 : 0;
        return (
          <span
            key={`${char}-${idx}`}
            className="ink-word__char"
            onMouseEnter={() => setHoveredIdx(idx)}
            style={{ transform: lift ? `translateY(${lift}px)` : undefined }}
          >
            {char}
          </span>
        );
      })}
    </span>
  );
}

const COLS = 17;
const ROWS = 11;

export default function HeroPlate() {
  const canvasRef = useRef(null);
  const wrapRef = useRef(null);
  const simRef = useRef(null);
  const pausedRef = useRef(false);

  const [paused, setPaused] = useState(false);
  const [readout, setReadout] = useState({ x: 50, y: 50, peak: 0 });

  useEffect(() => {
    const reduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    if (reduced) {
      pausedRef.current = true;
      setPaused(true);
    }

    const count = COLS * ROWS;
    const nodes = new Array(count);
    for (let r = 0; r < ROWS; r++) {
      for (let c = 0; c < COLS; c++) {
        nodes[r * COLS + c] = {
          c,
          r,
          ox: 0,
          oy: 0,
          vx: 0,
          vy: 0,
        };
      }
    }

    const pluckAt = (nx, ny, strength = 22) => {
      const targetC = nx * (COLS - 1);
      const targetR = ny * (ROWS - 1);
      for (let i = 0; i < count; i++) {
        const n = nodes[i];
        const dx = n.c - targetC;
        const dy = n.r - targetR;
        const dist = Math.hypot(dx, dy);
        if (dist < 4.2) {
          const falloff = Math.cos((dist / 4.2) * (Math.PI / 2));
          const angle = Math.atan2(dy, dx);
          if (dist < 0.15) {
            n.vy -= strength * 0.45;
          } else {
            n.vx += Math.cos(angle) * strength * falloff * 0.38;
            n.vy += Math.sin(angle) * strength * falloff * 0.38;
          }
        }
      }
    };

    const resetField = () => {
      for (let i = 0; i < count; i++) {
        nodes[i].ox = 0;
        nodes[i].oy = 0;
        nodes[i].vx = 0;
        nodes[i].vy = 0;
      }
    };

    // Sculpt an initial harmonic displacement directly into node offsets so the sheet
    // reads as a tactile tension field immediately on load (including reduced-motion renders)
    const sculptStaticRipple = (cx, cy, amp) => {
      const targetC = cx * (COLS - 1);
      const targetR = cy * (ROWS - 1);
      for (let i = 0; i < count; i++) {
        const n = nodes[i];
        if (n.c === 0 || n.c === COLS - 1 || n.r === 0 || n.r === ROWS - 1) continue;
        const dx = n.c - targetC;
        const dy = n.r - targetR;
        const dist = Math.hypot(dx, dy);
        if (dist > 0.1 && dist < 5.0) {
          const env = Math.cos((dist / 5.0) * (Math.PI / 2));
          const wave = Math.sin(dist * 1.15) * env * amp;
          n.ox += (dx / dist) * wave;
          n.oy += (dy / dist) * wave;
        }
      }
    };

    sculptStaticRipple(0.58, 0.46, 13);
    sculptStaticRipple(0.32, 0.62, 8);
    pluckAt(0.58, 0.46, 14);

    simRef.current = { nodes, pluckAt, resetField, pointerDown: false, lastX: 0.58, lastY: 0.46 };

    const canvas = canvasRef.current;
    const wrap = wrapRef.current;
    if (!canvas || !wrap) return undefined;

    const ctx = canvas.getContext('2d');
    let width = 560;
    let height = 390;

    const resize = () => {
      const rect = wrap.getBoundingClientRect();
      width = Math.max(260, Math.round(rect.width));
      height = Math.max(300, Math.min(430, Math.round(width * 0.7)));
      const dpr = Math.min(window.devicePixelRatio || 1, 2);
      canvas.width = Math.round(width * dpr);
      canvas.height = Math.round(height * dpr);
      canvas.style.height = `${height}px`;
      ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    };

    resize();
    const ro = new ResizeObserver(resize);
    ro.observe(wrap);

    let rafId = 0;
    let frameCount = 0;

    const draw = () => {
      const padX = 28;
      const padY = 28;
      const stepX = (width - padX * 2) / (COLS - 1);
      const stepY = (height - padY * 2) / (ROWS - 1);

      let maxDisp = 0;

      if (!pausedRef.current) {
        // Spring coupling between orthogonal neighbors + anchor restoration
        const kAnchor = 0.045;
        const kNeighbor = 0.085;
        const damping = 0.915;

        for (let r = 0; r < ROWS; r++) {
          for (let c = 0; c < COLS; c++) {
            const idx = r * COLS + c;
            const n = nodes[idx];

            let fx = -n.ox * kAnchor;
            let fy = -n.oy * kAnchor;

            if (c > 0) {
              const l = nodes[idx - 1];
              fx += (l.ox - n.ox) * kNeighbor;
              fy += (l.oy - n.oy) * kNeighbor;
            }
            if (c < COLS - 1) {
              const ri = nodes[idx + 1];
              fx += (ri.ox - n.ox) * kNeighbor;
              fy += (ri.oy - n.oy) * kNeighbor;
            }
            if (r > 0) {
              const u = nodes[idx - COLS];
              fx += (u.ox - n.ox) * kNeighbor;
              fy += (u.oy - n.oy) * kNeighbor;
            }
            if (r < ROWS - 1) {
              const d = nodes[idx + COLS];
              fx += (d.ox - n.ox) * kNeighbor;
              fy += (d.oy - n.oy) * kNeighbor;
            }

            n.vx = (n.vx + fx) * damping;
            n.vy = (n.vy + fy) * damping;
          }
        }

        for (let i = 0; i < count; i++) {
          const n = nodes[i];
          // Pin outer perimeter slightly tighter so edges stay framed cleanly
          const edgePin =
            n.c === 0 || n.c === COLS - 1 || n.r === 0 || n.r === ROWS - 1 ? 0.35 : 1;
          n.ox = Math.max(-28, Math.min(28, n.ox + n.vx * edgePin));
          n.oy = Math.max(-28, Math.min(28, n.oy + n.vy * edgePin));
          const disp = Math.hypot(n.ox, n.oy);
          if (disp > maxDisp) maxDisp = disp;
        }
      } else {
        for (let i = 0; i < count; i++) {
          const disp = Math.hypot(nodes[i].ox, nodes[i].oy);
          if (disp > maxDisp) maxDisp = disp;
        }
      }

      // Archival drafting surface
      ctx.fillStyle = '#FAF8F3';
      ctx.fillRect(0, 0, width, height);

      // Subtle static registration ruler marks along top and left edges
      ctx.strokeStyle = '#DFD9CC';
      ctx.lineWidth = 1;
      ctx.beginPath();
      for (let c = 0; c < COLS; c++) {
        const x = padX + c * stepX;
        ctx.moveTo(x, 0);
        ctx.lineTo(x, c % 4 === 0 ? 9 : 5);
      }
      for (let r = 0; r < ROWS; r++) {
        const y = padY + r * stepY;
        ctx.moveTo(0, y);
        ctx.lineTo(r % 2 === 0 ? 9 : 5, y);
      }
      ctx.stroke();

      // Draw spring lattice links; high-tension links shift to Industrial Vermilion
      for (let r = 0; r < ROWS; r++) {
        for (let c = 0; c < COLS; c++) {
          const idx = r * COLS + c;
          const a = nodes[idx];
          const ax = padX + c * stepX + a.ox;
          const ay = padY + r * stepY + a.oy;

          if (c < COLS - 1) {
            const b = nodes[idx + 1];
            const bx = padX + (c + 1) * stepX + b.ox;
            const by = padY + r * stepY + b.oy;
            const strain = Math.hypot(a.ox - b.ox, a.oy - b.oy);
            ctx.beginPath();
            ctx.moveTo(ax, ay);
            ctx.lineTo(bx, by);
            if (strain > 2.4) {
              ctx.strokeStyle = '#B83514';
              ctx.lineWidth = Math.min(2, 0.9 + strain * 0.12);
            } else {
              ctx.strokeStyle = '#CFC8B8';
              ctx.lineWidth = 0.85;
            }
            ctx.stroke();
          }

          if (r < ROWS - 1) {
            const b = nodes[idx + COLS];
            const bx = padX + c * stepX + b.ox;
            const by = padY + (r + 1) * stepY + b.oy;
            const strain = Math.hypot(a.ox - b.ox, a.oy - b.oy);
            ctx.beginPath();
            ctx.moveTo(ax, ay);
            ctx.lineTo(bx, by);
            if (strain > 2.4) {
              ctx.strokeStyle = '#B83514';
              ctx.lineWidth = Math.min(2, 0.9 + strain * 0.12);
            } else {
              ctx.strokeStyle = '#CFC8B8';
              ctx.lineWidth = 0.85;
            }
            ctx.stroke();
          }
        }
      }

      // Draw crisp drafting intersections
      for (let i = 0; i < count; i++) {
        const n = nodes[i];
        const x = padX + n.c * stepX + n.ox;
        const y = padY + n.r * stepY + n.oy;
        const disp = Math.hypot(n.ox, n.oy);

        if (disp > 3.2) {
          ctx.fillStyle = '#B83514';
          ctx.beginPath();
          ctx.arc(x, y, Math.min(3.5, 1.8 + disp * 0.12), 0, Math.PI * 2);
          ctx.fill();
        } else {
          ctx.fillStyle = '#161616';
          ctx.fillRect(x - 1, y - 1, 2, 2);
        }
      }

      frameCount += 1;
      if (frameCount % 8 === 0) {
        setReadout({
          x: Math.round((simRef.current?.lastX ?? 0.5) * 100),
          y: Math.round((simRef.current?.lastY ?? 0.5) * 100),
          peak: Number(maxDisp.toFixed(1)),
        });
      }

      rafId = window.requestAnimationFrame(draw);
    };

    rafId = window.requestAnimationFrame(draw);

    return () => {
      window.cancelAnimationFrame(rafId);
      ro.disconnect();
    };
  }, []);

  const handlePointer = (event, strength) => {
    const canvas = canvasRef.current;
    const sim = simRef.current;
    if (!canvas || !sim) return;
    const rect = canvas.getBoundingClientRect();
    const nx = Math.max(0, Math.min(1, (event.clientX - rect.left) / rect.width));
    const ny = Math.max(0, Math.min(1, (event.clientY - rect.top) / rect.height));
    sim.lastX = nx;
    sim.lastY = ny;
    if (pausedRef.current) {
      pausedRef.current = false;
      setPaused(false);
    }
    sim.pluckAt(nx, ny, strength);
  };

  const togglePause = () => {
    pausedRef.current = !pausedRef.current;
    setPaused(pausedRef.current);
  };

  return (
    <section id="top" className="hero">
      <div className="container hero__grid hero-enter">
        <div className="hero__copy">
          <h1>
            Interactive instruments and <LetterPressWord text="original" /> Minecraft mods.
          </h1>
          <p className="hero__lead">
            ip762 Studio builds tactile browser toys anyone can play with immediately alongside
            open-source, multi-loader mods crafted from scratch for Fabric, NeoForge, and Forge.
          </p>
          <div className="hero__actions">
            <a className="btn btn--primary" href="#lab">
              Open the lab
            </a>
            <a
              className="btn btn--secondary"
              href={STUDIO_REPO_URL}
              target="_blank"
              rel="noopener noreferrer"
            >
              <span>Browse source</span>
              <IconArrowUpRight />
            </a>
          </div>

          <dl className="hero__facts" aria-label="Studio specifications">
            <div className="fact-item">
              <dt>Browser lab</dt>
              <dd>2 live instruments</dd>
            </div>
            <div className="fact-item">
              <dt>Target loaders</dt>
              <dd>Fabric · NeoForge · Forge</dd>
            </div>
            <div className="fact-item">
              <dt>Source license</dt>
              <dd>MIT Open Source</dd>
            </div>
          </dl>
        </div>

        <div className="plate" aria-label="Interactive harmonic drafting sheet">
          <div className="plate__bar">
            <span className="plate__title">
              <span className={`live-dot ${paused ? 'live-dot--idle' : ''}`} aria-hidden="true" />
              Harmonic Drafting Sheet
            </span>
            <div className="plate__metrics">
              <span>X {String(readout.x).padStart(2, '0')}</span>
              <span>Y {String(readout.y).padStart(2, '0')}</span>
              <span>DISP {readout.peak.toFixed(1)}px</span>
            </div>
          </div>

          <div className="plate__canvas-wrap" ref={wrapRef}>
            <canvas
              ref={canvasRef}
              className="plate__canvas"
              aria-label="Interactive spring lattice. Click or drag across the grid to pluck ripples."
              onPointerDown={(e) => {
                if (simRef.current) simRef.current.pointerDown = true;
                e.currentTarget.setPointerCapture(e.pointerId);
                handlePointer(e, 26);
              }}
              onPointerMove={(e) => {
                if (!simRef.current) return;
                handlePointer(e, simRef.current.pointerDown ? 14 : 6);
              }}
              onPointerUp={() => {
                if (simRef.current) simRef.current.pointerDown = false;
              }}
              onPointerCancel={() => {
                if (simRef.current) simRef.current.pointerDown = false;
              }}
            />
          </div>

          <div className="plate__bar plate__bar--bottom">
            <span className="plate__hint">Drag or click to pluck.</span>
            <div className="plate__controls">
              <button
                type="button"
                className="btn btn--secondary btn--compact"
                onClick={() => {
                  if (pausedRef.current) {
                    pausedRef.current = false;
                    setPaused(false);
                  }
                  simRef.current?.pluckAt(0.5, 0.5, 28);
                }}
              >
                Pluck center
              </button>
              <button
                type="button"
                className="btn btn--secondary btn--compact"
                onClick={() => simRef.current?.resetField()}
              >
                Calm sheet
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
      </div>
    </section>
  );
}
