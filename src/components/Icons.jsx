import React from 'react';

export function StudioMark({ className = '' }) {
  return (
    <svg
      className={className}
      viewBox="0 0 24 24"
      fill="none"
      aria-hidden="true"
    >
      <rect x="2" y="2" width="20" height="20" stroke="currentColor" strokeWidth="1.5" />
      <line x1="12" y1="2" x2="12" y2="22" stroke="var(--rule-strong)" strokeWidth="1" />
      <line x1="2" y1="12" x2="22" y2="12" stroke="var(--rule-strong)" strokeWidth="1" />
      <circle cx="12" cy="12" r="3" fill="var(--accent)" />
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

export function IconPause({ paused }) {
  return paused ? (
    <svg width="13" height="13" viewBox="0 0 14 14" fill="none" aria-hidden="true">
      <path d="M4 2.5L11.5 7L4 11.5V2.5Z" fill="currentColor" />
    </svg>
  ) : (
    <svg width="13" height="13" viewBox="0 0 14 14" fill="none" aria-hidden="true">
      <rect x="3" y="2.5" width="2.75" height="9" fill="currentColor" />
      <rect x="8.25" y="2.5" width="2.75" height="9" fill="currentColor" />
    </svg>
  );
}
