export type Position = { column: number; row: number; rotation: number };
export type RoomLayout = {
  version: 1;
  columns: number;
  rows: number;
  atmosphere: 'violet' | 'mint' | 'amber';
  positions: Record<string, Position>;
};

export function readLayout(raw: string | null): RoomLayout | undefined {
  try {
    const value = JSON.parse(raw || 'null');
    if (value?.version === 1 && value.positions && typeof value.positions === 'object') return value;
  } catch { /* A damaged local preference must not prevent opening the application. */ }
  return undefined;
}

const integer = (value: unknown, fallback: number, min: number, max: number) =>
  typeof value === 'number' && Number.isFinite(value) ? Math.min(max, Math.max(min, Math.round(value))) : fallback;

export function reconcileLayout(ids: number[], saved?: RoomLayout): RoomLayout {
  const columns = integer(saved?.columns, 6, 2, 10);
  const rows = Math.max(integer(saved?.rows, 4, 2, 30), Math.ceil(ids.length / columns));
  const positions: Record<string, Position> = {};
  const occupied = new Set<string>();
  for (const id of ids) {
    const p = saved?.positions?.[id];
    if (!p || !Number.isInteger(p.column) || !Number.isInteger(p.row)
      || p.column < 0 || p.column >= columns || p.row < 0 || p.row >= rows
      || occupied.has(`${p.column}:${p.row}`)) continue;
    positions[id] = { column: p.column, row: p.row, rotation: [0, 90, 180, 270].includes(p.rotation) ? p.rotation : 0 };
    occupied.add(`${p.column}:${p.row}`);
  }
  for (const id of ids) {
    if (positions[id]) continue;
    for (let cell = 0; cell < rows * columns; cell++) {
      const column = cell % columns;
      const row = Math.floor(cell / columns);
      if (!occupied.has(`${column}:${row}`)) {
        positions[id] = { column, row, rotation: 0 };
        occupied.add(`${column}:${row}`);
        break;
      }
    }
  }
  return { version: 1, columns, rows, atmosphere: saved && ['violet', 'mint', 'amber'].includes(saved.atmosphere) ? saved.atmosphere : 'violet', positions };
}

export function moveStation(layout: RoomLayout, id: number, column: number, row: number): RoomLayout {
  const current = layout.positions[id];
  if (!current || !Number.isInteger(column) || !Number.isInteger(row)
    || column < 0 || row < 0 || column >= layout.columns || row >= layout.rows) return layout;
  const occupant = Object.entries(layout.positions).find(([key, p]) => Number(key) !== id && p.column === column && p.row === row);
  return { ...layout, positions: {
    ...layout.positions,
    ...(occupant ? { [occupant[0]]: { ...occupant[1], column: current.column, row: current.row } } : {}),
    [id]: { ...current, column, row },
  } };
}
