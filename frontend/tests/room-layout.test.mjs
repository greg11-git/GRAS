import test from 'node:test';
import assert from 'node:assert/strict';
import { reconcileLayout, moveStation, readLayout } from '../src/lib/room-layout.ts';

test('a changed inventory keeps existing positions and places new stations without overlaps', () => {
  const first = reconcileLayout([1, 2, 3]);
  const moved = moveStation(first, 1, 5, 3);
  const next = reconcileLayout([1, 3, 4], moved);
  assert.deepEqual(next.positions['1'], { column: 5, row: 3, rotation: 0 });
  assert.equal(next.positions['2'], undefined);
  assert.equal(new Set(Object.values(next.positions).map(p => `${p.column}:${p.row}`)).size, 3);
});

test('moving onto a station swaps positions and out of bounds moves are ignored', () => {
  const layout = reconcileLayout([1, 2]);
  const target = layout.positions['2'];
  const swapped = moveStation(layout, 1, target.column, target.row);
  assert.deepEqual(swapped.positions['2'], layout.positions['1']);
  assert.equal(moveStation(layout, 1, -1, 0), layout);
  assert.equal(moveStation(layout, 1, 999, 0), layout);
});

test('corrupt or unsupported saved layouts recover safely', () => {
  assert.equal(readLayout('{broken'), undefined);
  assert.equal(readLayout('{"version":99}'), undefined);
  const layout = reconcileLayout([1, 2]);
  const corrupt = { ...layout, columns: 1e8, positions: { 1: { column: -1, row: 0, rotation: 3 } } };
  const repaired = reconcileLayout([1, 2, 3], corrupt);
  assert.ok(repaired.columns <= 10);
  assert.ok(Object.values(repaired.positions).every(p => p.column >= 0 && p.row >= 0));
});

test('large inventories fit completely without duplicate cells', () => {
  const ids = Array.from({length: 143}, (_, i) => i + 1);
  const layout = reconcileLayout(ids);
  assert.equal(Object.keys(layout.positions).length, 143);
  assert.ok(layout.rows * layout.columns >= 143);
  assert.equal(new Set(Object.values(layout.positions).map(p => `${p.column}:${p.row}`)).size, 143);
});
