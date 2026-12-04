import type { SVGProps } from 'react';

const paths: Record<string, string> = {
  dashboard: 'M3 3h8v8H3z M13 3h8v5h-8z M13 10h8v11h-8z M3 13h8v8H3z',
  sessions: 'M4 6h16M4 12h16M4 18h10 M8 3v6M16 9v6M8 15v6',
  postes: 'M4 21V5l8-3 8 3v16 M8 21v-6h8v6 M8 8h.01M16 8h.01M8 11h.01M16 11h.01',
  tarifs: 'M20 12V7l-8-4-8 4v10l8 4 4-2 M4.5 7.5 12 12l7.5-4.5 M12 12v9 M16 16h5M18.5 13.5v5',
  devices: 'M7 2h10v20H7z M10 5h4M11 18h2 M3 6H1M3 12H1M3 18H1M23 6h-2M23 12h-2M23 18h-2',
  transactions: 'M3 5h18v14H3z M3 10h18M7 15h4',
  users: 'M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2 M9 11a4 4 0 1 0 0-8 4 4 0 0 0 0 8 M20 8v6 M23 11h-6',
  commands: 'M8 9 4 12l4 3 M16 9l4 3-4 3 M14 5l-4 14',
  plus: 'M12 5v14M5 12h14',
  search: 'M11 19a8 8 0 1 1 0-16 8 8 0 0 1 0 16 M21 21l-4.35-4.35',
  bell: 'M18 8a6 6 0 0 0-12 0c0 7-3 7-3 9h18c0-2-3-2-3-9 M10 21h4',
  logout: 'M10 17l5-5-5-5 M15 12H3 M21 19V5a2 2 0 0 0-2-2h-5',
  chevron: 'm9 18 6-6-6-6',
  down: 'm6 9 6 6 6-6',
  close: 'm18 6-12 12M6 6l12 12',
  check: 'm5 12 4 4L19 6',
  clock: 'M12 8v4l3 2 M22 12a10 10 0 1 1-20 0 10 10 0 0 1 20 0',
  play: 'm8 5 12 7-12 7z',
  pause: 'M8 5v14M16 5v14',
  stop: 'M6 6h12v12H6z',
  edit: 'M12 20h9 M16.5 3.5a2.12 2.12 0 0 1 3 3L8 18l-4 1 1-4Z',
  trash: 'M3 6h18 M8 6V4h8v2 M19 6l-1 14H6L5 6 M10 11v5M14 11v5',
  more: 'M5 12h.01M12 12h.01M19 12h.01',
  filter: 'M4 5h16M7 12h10M10 19h4',
  download: 'M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4 M7 10l5 5 5-5 M12 15V3',
  calendar: 'M8 2v4M16 2v4M3 10h18 M5 4h14a2 2 0 0 1 2 2v14H3V6a2 2 0 0 1 2-2',
  arrowUp: 'M7 14l5-5 5 5 M12 9v12 M5 3h14',
  wallet: 'M3 5.5A2.5 2.5 0 0 1 5.5 3H20v18H5.5A2.5 2.5 0 0 1 3 18.5z M3 6h17 M16 13h4 M16 13a1 1 0 1 0 2 0 1 1 0 0 0-2 0',
  trend: 'M3 17l6-6 4 4 8-9 M15 6h6v6',
  refresh: 'M20 7v5h-5 M4 17v-5h5 M5.6 9A7 7 0 0 1 17.4 6L20 12 M4 12l2.6 6A7 7 0 0 0 18.4 15',
  info: 'M12 16v-4 M12 8h.01 M22 12a10 10 0 1 1-20 0 10 10 0 0 1 20 0',
  menu: 'M4 6h16M4 12h16M4 18h16',
  eye: 'M2 12s3.5-7 10-7 10 7 10 7-3.5 7-10 7S2 12 2 12 M12 15a3 3 0 1 0 0-6 3 3 0 0 0 0 6',
  copy: 'M8 8V4h12v12h-4 M4 8h12v12H4z',
  spark: 'm12 3 1.9 5.8L20 11l-6.1 2.2L12 19l-1.9-5.8L4 11l6.1-2.2L12 3z M19 14l1 3 3 1-3 1-1 3-1-3-3-1 3-1z',
};

type IconName = keyof typeof paths;
type Props = SVGProps<SVGSVGElement> & { name: IconName; size?: number };

export function Icon({ name, size = 18, ...props }: Props) {
  return (
    <svg width={size} height={size} viewBox="0 0 24 24" fill="none" stroke="currentColor"
      strokeWidth="1.7" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true" {...props}>
      <path d={paths[name]} />
    </svg>
  );
}
