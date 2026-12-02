import React from 'react';

export function StudioMark({ className = '' }) {
  return (
    <svg className={className} viewBox="0 0 24 24" fill="none" aria-hidden="true">
      <rect x="2" y="2" width="20" height="20" stroke="var(--border-strong)" strokeWidth="1.5" />
      <rect x="5" y="5" width="6" height="6" fill="var(--accent)" />
      <rect x="13" y="5" width="6" height="6" fill="var(--border)" />
      <rect x="5" y="13" width="6" height="6" fill="var(--border)" />
      <rect x="13" y="13" width="6" height="6" fill="var(--ink)" />
    </svg>
  );
}

export function IconArrowUpRight() {
  return (
    <svg width="14" height="14" viewBox="0 0 16 16" fill="none" aria-hidden="true">
      <path
        d="M4.5 11.5L11.5 4.5M11.5 4.5H6M11.5 4.5V10"
        stroke="currentColor"
        strokeWidth="1.5"
        strokeLinecap="square"
      />
    </svg>
  );
}

export function IconMenu({ open }) {
  return open ? (
    <svg width="18" height="18" viewBox="0 0 18 18" fill="none" aria-hidden="true">
      <path d="M4 4L14 14M14 4L4 14" stroke="currentColor" strokeWidth="1.5" strokeLinecap="square" />
    </svg>
  ) : (
    <svg width="18" height="18" viewBox="0 0 18 18" fill="none" aria-hidden="true">
      <path d="M2.5 5.5H15.5M2.5 12.5H15.5" stroke="currentColor" strokeWidth="1.5" strokeLinecap="square" />
    </svg>
  );
}

export function IconCopy({ copied }) {
  return copied ? (
    <svg width="14" height="14" viewBox="0 0 16 16" fill="none" aria-hidden="true">
      <path d="M3.5 8.5L6.5 11.5L12.5 4.5" stroke="currentColor" strokeWidth="1.6" strokeLinecap="square" />
    </svg>
  ) : (
    <svg width="14" height="14" viewBox="0 0 16 16" fill="none" aria-hidden="true">
      <rect x="5.5" y="5.5" width="7.5" height="7.5" stroke="currentColor" strokeWidth="1.4" />
      <path d="M10.5 5.5V3H3V10.5H5.5" stroke="currentColor" strokeWidth="1.4" />
    </svg>
  );
}
