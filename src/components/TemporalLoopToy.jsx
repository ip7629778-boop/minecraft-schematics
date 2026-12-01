import React, { useEffect, useRef, useState } from 'react';
import { IconPause } from './Icons';

const LOOP_MS = 5000;
const MAX_LAYERS = 6;

function buildCalibrationLayers() {
  const first = [];
  const second = [];
  const steps = 160;
  for (let i = 0; i <= steps; i++) {
    const u = i / steps;
    const t = u * LOOP_MS;
    const angle = u * Math.PI * 2;
    first.push({
      x: 0.5 + Math.sin(angle * 2) * 0.3,
      y: 0.5 + Math.sin(angle * 3 + Math.PI / 4) * 0.28,
      t,
      breakBefore: i === 0,
    });
    second.push({
      x: 0.5 + Math.cos(angle * 1) * 0.24,
      y: 0.5 + Math.sin(angle * 2) * 0.18,
      t,
      breakBefore: i === 0,
    });
  }
  return [
    { id: 'seed-1', points: first },
    { id: 'seed-2', points: second },
  ];
}

export default function TemporalLoopToy() {
  const canvasRef = useRef(null);
  const wrapRef = useRef(null);
  const barRef = useRef(null);

  const stateRef = useRef({
    layers: buildCalibrationLayers(),
    activePoints: [],
    drawing: false,
    recording: true,
    paused: false,
    loopTime: 3250,
    lastFrame: 0,
  });

  const [paused, setPaused] = useState(false);
  const [layerCount, setLayerCount] = useState(2);
  const [clockSec, setClockSec] = useState('3.25');
  const [isDrawing, setIsDrawing] = useState(false);

  useEffect(() => {
    const reduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    if (reduced) {
      stateRef.current.paused = true;
      setPaused(true);
    }

    const canvas = canvasRef.current;
    const wrap = wrapRef.current;
    if (!canvas || !wrap) return undefined;

    const ctx = canvas.getContext('2d');
    let width = 760;
    let height = 380;

    const resize = () => {
      const rect = wrap.getBoundingClientRect();
      width = Math.max(260, Math.round(rect.width));
      height = Math.max(300, Math.min(410, Math.round(width * 0.48)));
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
    let tick = 0;

    const drawStrokePath = (points, upToTime, color, lineWidth, drawHead, headColor) => {
      if (!points.length) return;
      ctx.strokeStyle = color;
      ctx.lineWidth = lineWidth;
      ctx.lineCap = 'round';
      ctx.lineJoin = 'round';

      let lastVisible = null;
      ctx.beginPath();
      let open = false;

      for (let i = 0; i < points.length; i++) {
        const pt = points[i];
        if (upToTime !== null && pt.t > upToTime) break;
        const px = pt.x * width;
        const py = pt.y * height;
        if (pt.breakBefore || !open) {
          ctx.moveTo(px, py);
          open = true;
        } else {
          ctx.lineTo(px, py);
        }
        lastVisible = { px, py };
      }
      ctx.stroke();

      if (drawHead && lastVisible) {
        ctx.fillStyle = headColor;
        ctx.beginPath();
        ctx.arc(lastVisible.px, lastVisible.py, 4.2, 0, Math.PI * 2);
        ctx.fill();
      }
    };

    const render = (now) => {
      const st = stateRef.current;
      if (!st.lastFrame) st.lastFrame = now;
      const dt = Math.min(60, now - st.lastFrame);
      st.lastFrame = now;

      if (!st.paused) {
        st.loopTime = (st.loopTime + dt) % LOOP_MS;
      }

      if (barRef.current) {
        barRef.current.style.transform = `scaleX(${st.loopTime / LOOP_MS})`;
      }

      // Archival sheet + subtle drafting subdivisions
      ctx.fillStyle = '#FAF8F3';
      ctx.fillRect(0, 0, width, height);

      ctx.strokeStyle = '#EAE4D8';
      ctx.lineWidth = 1;
      ctx.beginPath();
      const cols = 10;
      const rows = 5;
      for (let c = 1; c < cols; c++) {
        const x = (width / cols) * c;
        ctx.moveTo(x, 0);
        ctx.lineTo(x, height);
      }
      for (let r = 1; r < rows; r++) {
        const y = (height / rows) * r;
        ctx.moveTo(0, y);
        ctx.lineTo(width, y);
      }
      ctx.stroke();

      // Render stored layers: older passes in softer warm graphite, newest in carbon ink & vermilion head
      const total = st.layers.length;
      st.layers.forEach((layer, idx) => {
        const isNewest = idx === total - 1;
        const ageRatio = total <= 1 ? 1 : (idx + 1) / total;
        const ghostAlpha = 0.14 + ageRatio * 0.14;
        const liveAlpha = 0.35 + ageRatio * 0.65;

        // Full ghost silhouette of loop path
        drawStrokePath(
          layer.points,
          null,
          `rgba(82, 78, 70, ${ghostAlpha.toFixed(2)})`,
          1,
          false,
          '#524E46'
        );

        // Live temporal replay up to current playhead
        drawStrokePath(
          layer.points,
          st.loopTime,
          isNewest ? `rgba(22, 22, 22, ${liveAlpha.toFixed(2)})` : `rgba(82, 78, 70, ${liveAlpha.toFixed(2)})`,
          isNewest ? 2.2 : 1.5,
          true,
          isNewest ? '#B83514' : '#524E46'
        );
      });

      // Active stroke being recorded right now
      if (st.activePoints.length > 0) {
        drawStrokePath(st.activePoints, null, '#B83514', 2.4, true, '#B83514');
      }

      tick += 1;
      if (tick % 4 === 0) {
        setClockSec((st.loopTime / 1000).toFixed(2));
      }

      rafId = window.requestAnimationFrame(render);
    };

    rafId = window.requestAnimationFrame(render);

    return () => {
      window.cancelAnimationFrame(rafId);
      ro.disconnect();
    };
  }, []);

  const getCoords = (event) => {
    const rect = canvasRef.current.getBoundingClientRect();
    return {
      x: Math.max(0.01, Math.min(0.99, (event.clientX - rect.left) / rect.width)),
      y: Math.max(0.01, Math.min(0.99, (event.clientY - rect.top) / rect.height)),
    };
  };

  const commitActiveStroke = () => {
    const st = stateRef.current;
    if (!st.drawing) return;
    st.drawing = false;
    setIsDrawing(false);

    if (st.activePoints.length >= 2) {
      const sorted = [...st.activePoints].sort((a, b) => a.t - b.t);
      const next = [...st.layers, { id: `layer-${Date.now()}`, points: sorted }].slice(-MAX_LAYERS);
      st.layers = next;
      setLayerCount(next.length);
    }
    st.activePoints = [];
  };

  const handleUndo = () => {
    const st = stateRef.current;
    if (st.layers.length === 0) return;
    st.layers = st.layers.slice(0, -1);
    setLayerCount(st.layers.length);
  };

  const handleClear = () => {
    const st = stateRef.current;
    st.layers = [];
    st.activePoints = [];
    setLayerCount(0);
  };

  const handleResetSample = () => {
    const st = stateRef.current;
    st.layers = buildCalibrationLayers();
    st.activePoints = [];
    st.loopTime = 3250;
    setLayerCount(2);
    setClockSec('3.25');
  };

  const togglePause = () => {
    const st = stateRef.current;
    st.paused = !st.paused;
    setPaused(st.paused);
  };

  return (
    <article className="instrument-block" aria-labelledby="instrument-temporal-heading">
      <div className="instrument-block__info">
        <h3 id="instrument-temporal-heading">Temporal Loop Instrument</h3>
        <p>
          Draw directly on the drafting sheet while the five-second playhead sweeps across. Every
          stroke binds to the exact millisecond you drew it and replays alongside new passes in
          layered ink and vermilion.
        </p>
        <dl className="instrument-specs">
          <div className="instrument-specs__row">
            <dt>Cycle length</dt>
            <dd>5.00 s</dd>
          </div>
          <div className="instrument-specs__row">
            <dt>Echo capacity</dt>
            <dd>{layerCount} / {MAX_LAYERS} layers</dd>
          </div>
          <div className="instrument-specs__row">
            <dt>Input</dt>
            <dd>Mouse, touch, or pen</dd>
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
            {isDrawing ? 'Recording pass' : paused ? 'Loop paused' : 'Looping replay'}
          </span>
          <div className="plate__metrics">
            <span>{clockSec}s / 5.00s</span>
            <span>LAYERS {layerCount}</span>
          </div>
        </div>

        <div className="loop-ruler" aria-hidden="true">
          <div ref={barRef} className="loop-ruler__bar" style={{ width: '100%', transform: 'scaleX(0)' }} />
        </div>

        <div className="plate__canvas-wrap" ref={wrapRef}>
          <canvas
            ref={canvasRef}
            className="plate__canvas"
            aria-label="Temporal loop drawing plate. Press and drag to record strokes into a 5-second repeating loop."
            onPointerDown={(e) => {
              const st = stateRef.current;
              if (st.paused) {
                st.paused = false;
                setPaused(false);
              }
              st.drawing = true;
              setIsDrawing(true);
              e.currentTarget.setPointerCapture(e.pointerId);
              const { x, y } = getCoords(e);
              st.activePoints = [{ x, y, t: st.loopTime, breakBefore: true }];
            }}
            onPointerMove={(e) => {
              const st = stateRef.current;
              if (!st.drawing) return;
              const { x, y } = getCoords(e);
              const last = st.activePoints[st.activePoints.length - 1];
              if (!last || Math.hypot(x - last.x, y - last.y) > 0.004) {
                const wrapped = last && st.loopTime < last.t;
                st.activePoints.push({ x, y, t: st.loopTime, breakBefore: wrapped });
              }
            }}
            onPointerUp={commitActiveStroke}
            onPointerCancel={commitActiveStroke}
          />
        </div>

        <div className="plate__bar plate__bar--bottom">
          <span className="plate__hint">
            Drag anywhere on the sheet to overdub a new echo layer.
          </span>
          <div className="plate__controls">
            <button
              type="button"
              className="btn btn--secondary btn--compact"
              onClick={handleUndo}
              disabled={layerCount === 0}
            >
              Undo layer
            </button>
            <button
              type="button"
              className="btn btn--secondary btn--compact"
              onClick={handleClear}
              disabled={layerCount === 0}
            >
              Clear plate
            </button>
            <button
              type="button"
              className="btn btn--secondary btn--compact"
              onClick={handleResetSample}
            >
              Load calibration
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
