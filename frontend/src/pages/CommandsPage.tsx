import { useCallback, useEffect, useState, type FormEvent } from 'react';
import { Icon } from '../components/Icon';
import { EmptyState, Form, LoadingState, Modal, PageHeading, SearchInput, StatusBadge } from '../components/Ui';
import { useApp } from '../context/AppContext';
import { formatDate, parseDetails } from '../lib/format';
import type { Device, DeviceCommand, Session } from '../types';

export function CommandsPage() {
  const { api, token, notify, navigate } = useApp();
  const [commands, setCommands] = useState<DeviceCommand[]>([]);
  const [devices, setDevices] = useState<Device[]>([]);
  const [sessions, setSessions] = useState<Session[]>([]);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState('');
  const [createOpen, setCreateOpen] = useState(false);
  const [payloadCommand, setPayloadCommand] = useState<DeviceCommand | null>(null);
  const load = useCallback(async () => {
    setLoading(true);
    try { const [commandRows, deviceRows, sessionRows] = await Promise.all([api<DeviceCommand[]>('/device-commands', { token }), api<Device[]>('/devices', { token }), api<Session[]>('/sessions', { token })]); setCommands(commandRows || []); setDevices(deviceRows || []); setSessions(sessionRows || []); }
    catch (cause) { notify(cause instanceof Error ? cause.message : 'Impossible de charger les commandes.', 'error'); }
    finally { setLoading(false); }
  }, [api, token, notify]);
  useEffect(() => { void load(); }, [load]);
  async function create(data: Record<string, unknown>) {
    try { await api('/device-commands', { method: 'POST', token, body: data }); notify('La commande est ajoutée à la file d’envoi.'); setCreateOpen(false); await load(); }
    catch (cause) { notify(cause instanceof Error ? cause.message : 'La commande n’a pas pu être créée.', 'error'); }
  }
  async function remove(command: DeviceCommand) {
    if (!window.confirm(`Supprimer la commande ${command.commandId || `#${command.id}`} ?`)) return;
    try { await api(`/device-commands/${command.id}`, { method: 'DELETE', token }); notify('La commande a été supprimée.'); await load(); }
    catch (cause) { notify(cause instanceof Error ? cause.message : 'La commande n’a pas pu être supprimée.', 'error'); }
  }
  const filtered = [...commands].sort((a, b) => b.id - a.id).filter((command) => `${command.commandId} ${command.commandType} ${command.device?.deviceCode || ''} ${command.status}`.toLowerCase().includes(search.toLowerCase()));
  const queueCount = commands.filter((command) => command.status === 'EN_ATTENTE' || command.status === 'ENVOYEE').length;
  return <div className="page-stack">
    <PageHeading eyebrow="LIAISON ESP32" title="Commandes MQTT" description="Suivez les commandes envoyées et celles qui attendent leur confirmation." action={<button className="button button-primary" onClick={() => setCreateOpen(true)}><Icon name="plus" size={17} />Nouvelle commande</button>} />
    <div className="command-hero"><div className="command-hero-icon"><Icon name="commands" size={22} /></div><div className="command-hero-copy"><div className="eyebrow">FILE D’ATTENTE PERSISTANTE</div><h2>{queueCount} commande{queueCount === 1 ? '' : 's'} à suivre</h2><p>Le backend publie les commandes sur <code>gras/devices/&#123;deviceCode&#125;/commands</code> et réessaie celles qui n’ont pas reçu d’accusé.</p></div><div className="command-hero-badge"><span className="live-dot" /> QoS 1 <span>·</span> MQTT 3.1.1</div></div>
    <div className="resource-summary-row command-summary-row"><div className="resource-summary"><span className="resource-summary-icon resource-lilac"><Icon name="commands" /></span><span><b>{commands.length}</b><small>Total des commandes</small></span></div><div className="resource-summary"><span className="resource-summary-icon resource-amber"><Icon name="clock" /></span><span><b>{queueCount}</b><small>En attente / envoyées</small></span></div><div className="resource-summary"><span className="resource-summary-icon resource-green"><Icon name="check" /></span><span><b>{commands.filter((command) => command.status === 'EXECUTEE').length}</b><small>Exécutées</small></span></div><div className="resource-summary"><span className="resource-summary-icon resource-red"><Icon name="info" /></span><span><b>{commands.filter((command) => command.status === 'ERREUR').length}</b><small>En erreur</small></span></div></div>
    <section className="panel table-panel"><div className="panel-heading table-panel-heading"><div><div className="eyebrow">JOURNAL DES APPAREILS</div><h2>Historique des commandes <span className="heading-count">{commands.length}</span></h2></div><div className="table-tools"><SearchInput value={search} onChange={setSearch} placeholder="ID, appareil ou type" /><button className="icon-button subtle" onClick={() => void load()} title="Actualiser"><Icon name="refresh" size={16} /></button></div></div>
      {loading ? <LoadingState /> : filtered.length === 0 ? <EmptyState title={commands.length ? 'Aucune commande trouvée' : 'Aucune commande envoyée'} detail={commands.length ? 'Essayez une autre recherche.' : 'Les actions de session créeront automatiquement des commandes. Vous pouvez aussi en envoyer une manuellement.'} action={!commands.length ? <button className="button button-soft" onClick={() => setCreateOpen(true)}><Icon name="plus" size={15} />Envoyer une commande</button> : undefined} /> : <div className="table-wrap"><table><thead><tr><th>COMMANDE</th><th>APPAREIL</th><th>TYPE</th><th>SESSION</th><th>STATUT</th><th>DERNIÈRE ÉTAPE</th><th className="align-right">ACTIONS</th></tr></thead><tbody>{filtered.map((command) => <tr key={command.id}><td><span className="command-id"><code>{command.commandId}</code></span><span className="table-sub">#{command.id}</span></td><td><span className="table-main">{command.device?.deviceCode || 'Appareil inconnu'}</span><span className="table-sub">{command.poste?.code || command.device?.poste?.code || '—'}</span></td><td><span className="command-type"><Icon name="commands" size={14} />{command.commandType}</span></td><td>{command.session ? <button className="text-button" onClick={() => navigate('sessions')}>{`Session #${command.session.id}`}</button> : <span className="muted-copy">—</span>}</td><td><StatusBadge value={command.status} />{command.errorMessage && <span className="table-sub error-sub">{command.errorMessage}</span>}</td><td>{formatDate(command.executedAt || command.acknowledgedAt || command.sentAt)}</td><td className="align-right"><div className="row-actions"><button className="icon-button action-detail" title="Voir le contenu" onClick={() => setPayloadCommand(command)}><Icon name="eye" size={15} /></button><button className="icon-button action-stop" title="Supprimer" onClick={() => void remove(command)}><Icon name="trash" size={15} /></button></div></td></tr>)}</tbody></table></div>}
      <div className="table-footer"><span>{filtered.length} commande{filtered.length === 1 ? '' : 's'}</span><span>Un accusé ESP32 confirme la réception et l’exécution.</span></div>
    </section>
    {createOpen && <CommandModal devices={devices} sessions={sessions} onClose={() => setCreateOpen(false)} onSubmit={create} />}
    {payloadCommand && <Modal title={`Commande ${payloadCommand.commandId}`} description={`Type ${payloadCommand.commandType} · ${payloadCommand.device?.deviceCode || 'Appareil'}`} onClose={() => setPayloadCommand(null)}><pre className="payload-viewer">{parseDetails(payloadCommand.payload)}</pre><div className="modal-actions"><button className="button button-secondary" onClick={() => setPayloadCommand(null)}>Fermer</button></div></Modal>}
  </div>;
}

function CommandModal({ devices, sessions, onClose, onSubmit }: { devices: Device[]; sessions: Session[]; onClose: () => void; onSubmit: (data: Record<string, unknown>) => void }) {
  const [deviceId, setDeviceId] = useState(String(devices[0]?.id || ''));
  const selectedDevice = devices.find((device) => device.id === Number(deviceId));
  const [commandType, setCommandType] = useState('STATUS');
  const [sessionId, setSessionId] = useState('');
  const [payload, setPayload] = useState('{}');
  const [error, setError] = useState('');
  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    let parsedPayload: unknown;
    try { parsedPayload = JSON.parse(payload || '{}'); } catch { setError('Le contenu doit être un JSON valide.'); return; }
    const data: Record<string, unknown> = { device: { id: Number(deviceId) }, commandType: commandType.trim().toUpperCase(), payload: JSON.stringify(parsedPayload) };
    if (selectedDevice?.poste?.id) data.poste = { id: selectedDevice.poste.id };
    if (sessionId) data.session = { id: Number(sessionId) };
    onSubmit(data);
  }
  return <Modal title="Nouvelle commande MQTT" description="La commande sera publiée dès que le broker est disponible." onClose={onClose}>
    {devices.length === 0 ? <><EmptyState title="Aucun appareil configuré" detail="Ajoutez un contrôleur ESP32 dans la rubrique Appareils avant d’envoyer une commande." /><div className="modal-actions"><button className="button button-secondary" onClick={onClose}>Fermer</button></div></> : <Form onSubmit={submit} className="form-stack"><label className="field"><span>Appareil cible</span><select value={deviceId} onChange={(event) => setDeviceId(event.target.value)} required>{devices.map((device) => <option key={device.id} value={device.id}>{device.deviceCode} · {device.poste?.code || 'Sans poste'}</option>)}</select></label><label className="field"><span>Type de commande</span><input list="command-types" value={commandType} onChange={(event) => setCommandType(event.target.value)} required maxLength={50} /><datalist id="command-types"><option value="START" /><option value="PAUSE" /><option value="RESUME" /><option value="ADD_TIME" /><option value="STOP" /><option value="STATUS" /></datalist></label><label className="field"><span>Session associée <i>Facultatif</i></span><select value={sessionId} onChange={(event) => setSessionId(event.target.value)}><option value="">Aucune</option>{sessions.map((session) => <option value={session.id} key={session.id}>Session #{session.id} · {session.poste?.code || session.poste?.nom || 'Poste'}</option>)}</select></label><label className="field"><span>Contenu JSON</span><textarea className="json-editor" value={payload} onChange={(event) => { setPayload(event.target.value); setError(''); }} rows={5} spellCheck={false} /></label>{error && <div className="inline-error"><span>!</span>{error}</div>}<div className="form-hint"><Icon name="info" size={15} />L’ESP32 doit traiter chaque commandId une seule fois : QoS 1 peut répéter un message.</div><div className="modal-actions"><button className="button button-secondary" type="button" onClick={onClose}>Annuler</button><button className="button button-primary" type="submit"><Icon name="commands" size={16} />Mettre en file</button></div></Form>}
  </Modal>;
}
