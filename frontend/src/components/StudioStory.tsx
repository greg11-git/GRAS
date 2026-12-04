import { useEffect, useRef, useState } from 'react';
import { RoomScene, demoStations } from './RoomScene';
import { reconcileLayout } from '../lib/room-layout';

const chapters = [
  { title: 'Dessinez votre espace.', text: 'Une salle à votre image. Placez les postes, choisissez leur orientation et trouvez la disposition qui vous convient.', tag: 'L’ESPACE', tone: 'violet' },
  { title: 'Donnez le rythme.', text: 'Démarrez, mettez en pause et prolongez les sessions depuis une seule interface. Chaque poste retrouve sa place dans votre activité.', tag: 'LES SESSIONS', tone: 'mint' },
  { title: 'Gardez une vue claire.', text: 'Retrouvez les paiements et suivez les revenus de votre salle. Les détails restent accessibles, l’essentiel reste visible.', tag: 'L’ACTIVITÉ', tone: 'amber' },
] as const;
const illustration = reconcileLayout(demoStations.map(p => p.id), { ...reconcileLayout([]), columns: 3, rows: 2 });

export function StudioStory() {
  const root = useRef<HTMLElement>(null);
  const [step, setStep] = useState(0);
  useEffect(() => {
    const observer = new IntersectionObserver(entries => {
      for (const entry of entries) if (entry.isIntersecting) setStep(Number((entry.target as HTMLElement).dataset.step));
    }, { rootMargin: '-25% 0px -35% 0px', threshold: 0 });
    root.current?.querySelectorAll('[data-step]').forEach(el => observer.observe(el));
    return () => observer.disconnect();
  }, []);
  return <section className="studio-story" id="decouvrir" ref={root} aria-label="Découvrir GRAS">
    <div className="story-intro"><span className="eyebrow">UNE SALLE. TOUTES SES DIMENSIONS.</span><h2>Du premier poste<br />au dernier <em>encaissement.</em></h2></div>
    <div className="story-track"><div className="story-sticky"><div className="story-preview">
      <div className="story-preview-heading"><span>GRAS / {chapters[step].tag}</span><span>0{step + 1} — 03</span></div>
      <RoomScene postes={demoStations} layout={{ ...illustration, atmosphere: chapters[step].tone }} angle={-28 + step * 22} decorative />
      <div className="story-caption"><span className="story-dots">{chapters.map((_, i) => <i key={i} className={step === i ? 'active' : ''} />)}</span><span>Salle illustrative · aperçu 3D</span></div>
    </div></div><div className="story-chapters">{chapters.map((chapter, i) => <article className={`story-chapter ${step === i ? 'chapter-active' : ''}`} data-step={i} key={chapter.tag}><span className="chapter-number">0{i + 1}</span><span className="eyebrow">{chapter.tag}</span><h3>{chapter.title}</h3><p>{chapter.text}</p></article>)}</div></div>
    <div className="story-end"><span>Votre prochaine session commence ici.</span><a className="button button-primary" href="#connexion">Ouvrir mon espace <span aria-hidden="true">↗</span></a></div>
  </section>;
}
