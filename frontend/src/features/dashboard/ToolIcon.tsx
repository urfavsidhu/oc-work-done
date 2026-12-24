import type { ReactNode } from 'react';
import type { ToolIconName } from './toolCatalog';

const paths: Record<ToolIconName, ReactNode> = {
  image: (
    <>
      <rect x="3.5" y="4" width="17" height="16" rx="3" />
      <circle cx="9" cy="10" r="1.6" />
      <path d="m5.5 17 4.2-4 2.8 2.3 2.1-2 3.9 3.7" />
    </>
  ),
  document: (
    <>
      <path d="M7 3.8h7l4.5 4.5v12H7a2 2 0 0 1-2-2v-12a2 2 0 0 1 2-2Z" />
      <path d="M14 4v5h4.5M8.5 13h7M8.5 16.5h7" />
    </>
  ),
  student: (
    <>
      <path d="m2.8 9 9.2-5 9.2 5-9.2 5-9.2-5Z" />
      <path d="M6.5 11v4.2c3.1 2.7 7.9 2.7 11 0V11M21.2 9v6" />
    </>
  ),
  office: (
    <>
      <rect x="4" y="6" width="16" height="14" rx="2" />
      <path d="M9 6V4h6v2M4 11h16M10 11v2h4v-2" />
    </>
  ),
  creator: (
    <>
      <path d="m12 3 1.4 5.6L19 10l-5.6 1.4L12 17l-1.4-5.6L5 10l5.6-1.4L12 3Z" />
      <path d="m19 15 .7 2.3L22 18l-2.3.7L19 21l-.7-2.3L16 18l2.3-.7L19 15ZM5 3l.5 1.5L7 5l-1.5.5L5 7l-.5-1.5L3 5l1.5-.5L5 3Z" />
    </>
  ),
};

export function ToolIcon({ name, className = '' }: { name: ToolIconName; className?: string }) {
  return (
    <span aria-hidden="true" className={`tool-icon ${className}`}>
      <svg
        fill="none"
        stroke="currentColor"
        strokeLinecap="round"
        strokeLinejoin="round"
        strokeWidth="1.5"
        viewBox="0 0 24 24"
      >
        {paths[name]}
      </svg>
    </span>
  );
}
