import type { CSSProperties } from 'react';
import type { Poste } from '../types';
import type { RoomLayout } from '../lib/room-layout';

export const demoStations: Poste[] = Array.from({ length: 6 }, (_, i) => ({
  id: -(i + 1), code: `D-${String(i + 1).padStart(2, '0')}`, nom: `Poste démo ${i + 1}`,
  statut: 'DISPONIBLE', actif: 1, tarifs: [],
}));

export function RoomScene({ postes, layout, selected, onSelect, angle = -26, zoom = 1, flat = false, decorative = false }: {
  postes: Poste[]; layout: RoomLayout; selected?: number; onSelect?: (id: number) => void;
  angle?: number; zoom?: number; flat?: boolean; decorative?: boolean;
}) {
  const width = Math.min(480, Math.max(280, layout.columns * 70));
  const depth = Math.min(420, Math.max(240, layout.rows * 70));
  const style = {
    '--room-width': `${width}px`, '--room-depth': `${depth}px`, '--room-angle': `${angle}deg`,
    '--room-zoom': zoom, '--room-tilt': flat ? '0deg' : '55deg',
  } as CSSProperties;
  return <div className={`room-scene atmosphere-${layout.atmosphere} ${flat ? 'room-flat' : ''}`} style={style} aria-hidden={decorative || undefined}>
    <div className="scene-aura" />
    <div className="room-model">
      <div className="room-floor" />
      <div className="room-wall wall-back"><span>GRAS / STUDIO</span></div>
      <div className="room-wall wall-left" />
      <div className="room-edge" />
      <div className="room-entry">ENTRÉE</div>
      {postes.map(poste => {
        const p = layout.positions[poste.id];
        if (!p) return null;
        const style = { left: `${(p.column + .5) / layout.columns * 100}%`, top: `${(p.row + .5) / layout.rows * 100}%`,
          '--station-turn': `${p.rotation}deg`, '--station-size': `${Math.min(width / layout.columns * .72, depth / layout.rows * .7, 58)}px` } as CSSProperties;
        const parts = <><span className="desk-shadow" /><span className="desk-top" /><span className="desk-front" /><span className="desk-screen"><i /></span><span className="desk-chair" /><span className="desk-label">{poste.code}</span></>;
        return decorative ? <div className="room-station" key={poste.id} style={style}>{parts}</div>
          : <button key={poste.id} className={`room-station ${selected === poste.id ? 'station-selected' : ''} ${poste.statut === 'OCCUPE' ? 'station-occupied' : ''} ${poste.actif === 0 || poste.statut === 'MAINTENANCE' ? 'station-offline' : ''}`}
            style={style} aria-label={`Sélectionner ${poste.nom || poste.code}`} aria-pressed={selected === poste.id} onClick={() => onSelect?.(poste.id)}>{parts}</button>;
      })}
    </div>
  </div>;
}
