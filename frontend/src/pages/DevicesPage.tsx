import { useCallback, useEffect, useState, type FormEvent } from 'react';
import { Icon } from '../components/Icon';
import { EmptyState, Form, LoadingState, Modal, PageHeading, SearchInput, StatusBadge } from '../components/Ui';
import { useApp } from '../context/AppContext';
import { formatDate } from '../lib/format';
import type { Device, Poste } from '../types';

export function DevicesPage() {
  const { api, token, notify } = useApp();
  const [devices, setDevices] = useState<Device[]>([]);
  const [postes, setPostes] = useState<Poste[]>([]);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState('');
  const [editing, setEditing] = useState<Device | null | 'new'>(null);
  const load = useCallback(async () => {
    setLoading(true);
    try { const [deviceRows, posteRows] = await Promise.all([api<Device[]>('/devices', { token }), api<Poste[]>('/postes', { token })]); setDevices(deviceRows || []); setPostes(posteRows || []); }
    catch (cause) { notify(cause instanceof Error ? cause.message : 'Impossible de charger les appareils.', 'error'); }
    finally { setLoading(false); }
  }, [api, token, notify]);
  useEffect(() => { void load(); }, [load]);
  async function save(data: Record<string, unknown>) {
    try { if (editing === 'new') await api('/devices', { method: 'POST', token, body: data }); else if (editing) await api(`/devices/${editing.id}`, { method: 'PUT', token, body: data }); notify(editing === 'new' ? 'L’appareil a été ajouté.' : 'L’appareil a été mis à jour.'); setEditing(null); await load(); }
    catch (cause) { notify(cause instanceof Error ? cause.message : 'L’appareil n’a pas pu être enregistré.', 'error'); }
  }
  async function remove(device: Device) {
    if (!window.confirm(`Supprimer l’appareil « ${device.deviceCode} » ?`)) return;
    try { await api(`/devices/${device.id}`, { method: 'DELETE', token }); notify('L’appareil a été supprimé.'); await load(); }
    catch (cause) { notify(cause instanceof Error ? cause.message : 'L’appareil ne peut pas être supprimé.', 'error'); }
  }
  const filtered = devices.filter((device) => `${device.deviceCode} ${device.poste?.nom || ''} ${device.poste?.code || ''} ${device.mqttClientId || ''}`.toLowerCase().includes(search.toLowerCase()));
  return <div className="page-stack">
    <PageHeading eyebrow="CONNEXION DES STATIONS" title="Appareils" description="Reliez les contrôleurs ESP32 aux postes et surveillez leur présence MQTT." action={<button className="button button-primary" onClick={() => setEditing('new')}><Icon name="plus" size={17} />Ajouter un appareil</button>} />
    <div className="device-info-banner"><span className="device-info-icon"><Icon name="info" size={18} /></span><div><b>Transport MQTT</b><p>Les appareils publient leurs états sur <code>gras/devices/&#123;deviceCode&#125;/status</code>. Configurez les identifiants du broker côté backend avant la première connexion.</p></div><span className="device-protocol">MQTT 3.1.1</span></div>
    <div className="resource-summary-row"><div className="resource-summary"><span className="resource-summary-icon resource-lilac"><Icon name="devices" /></span><span><b>{devices.length}</b><small>Appareils configurés</small></span></div><div className="resource-summary"><span className="resource-summary-icon resource-green"><Icon name="trend" /></span><span><b>{devices.filter((device) => device.statut === 'ONLINE').length}</b><small>Connectés</small></span></div><div className="resource-summary"><span className="resource-summary-icon resource-amber"><Icon name="clock" /></span><span><b>{devices.filter((device) => device.statut !== 'ONLINE').length}</b><small>À vérifier</small></span></div><div className="resource-summary resource-summary-search"><SearchInput value={search} onChange={setSearch} placeholder="Code ou poste" /></div></div>
    <section className="panel table-panel"><div className="panel-heading table-panel-heading"><div><div className="eyebrow">SUPERVISION MATÉRIELLE</div><h2>Contrôleurs ESP32 <span className="heading-count">{devices.length}</span></h2></div><button className="icon-button subtle" onClick={() => void load()} title="Actualiser"><Icon name="refresh" size={16} /></button></div>
      {loading ? <LoadingState /> : filtered.length === 0 ? <EmptyState title={devices.length ? 'Aucun appareil trouvé' : 'Aucun appareil enregistré'} detail={devices.length ? 'Essayez un autre terme.' : 'Ajoutez un contrôleur puis associez-le à un poste de jeu.'} action={!devices.length ? <button className="button button-soft" onClick={() => setEditing('new')}><Icon name="plus" size={15} />Ajouter un appareil</button> : undefined} /> : <div className="table-wrap"><table><thead><tr><th>APPAREIL</th><th>POSTE ASSOCIÉ</th><th>CLIENT MQTT</th><th>STATUT</th><th>DERNIER SIGNAL</th><th className="align-right">ACTIONS</th></tr></thead><tbody>{filtered.map((device) => <tr key={device.id}><td><span className="station-name"><span className={`device-avatar ${device.statut === 'ONLINE' ? 'device-avatar-online' : ''}`}><Icon name="devices" size={16} /></span><span><b>{device.deviceCode}</b><small>Contrôleur #{device.id}</small></span></span></td><td>{device.poste?.nom || device.poste?.code || <span className="muted-copy">Non associé</span>}</td><td><code className="inline-code">{device.mqttClientId || '—'}</code></td><td><StatusBadge value={device.statut} /></td><td>{device.lastSeenAt ? <span className="last-seen"><span className="status-dot status-dot-green" />{formatDate(device.lastSeenAt)}</span> : <span className="muted-copy">Aucun signal reçu</span>}</td><td className="align-right"><div className="row-actions"><button className="icon-button action-detail" title="Modifier" onClick={() => setEditing(device)}><Icon name="edit" size={15} /></button><button className="icon-button action-stop" title="Supprimer" onClick={() => void remove(device)}><Icon name="trash" size={15} /></button></div></td></tr>)}</tbody></table></div>}
      <div className="table-footer"><span>{filtered.length} appareil{filtered.length === 1 ? '' : 's'}</span><span>Dernière présence signalée par le firmware.</span></div>
    </section>
    {editing && <DeviceModal device={editing === 'new' ? null : editing} postes={postes} onClose={() => setEditing(null)} onSubmit={save} />}
  </div>;
}

function DeviceModal({ device, postes, onClose, onSubmit }: { device: Device | null; postes: Poste[]; onClose: () => void; onSubmit: (data: Record<string, unknown>) => void }) {
  const [deviceCode, setDeviceCode] = useState(device?.deviceCode || '');
  const [posteId, setPosteId] = useState(String(device?.poste?.id || postes[0]?.id || ''));
  const [mqttClientId, setMqttClientId] = useState(device?.mqttClientId || '');
  const [statut, setStatut] = useState(device?.statut || 'OFFLINE');
  function submit(event: FormEvent<HTMLFormElement>) { event.preventDefault(); onSubmit({ deviceCode: deviceCode.trim(), poste: posteId ? { id: Number(posteId) } : null, mqttClientId: mqttClientId.trim() || null, statut }); }
  return <Modal title={device ? 'Modifier l’appareil' : 'Ajouter un appareil'} description="Le code appareil doit correspondre au segment MQTT utilisé par l’ESP32." onClose={onClose}>
    <Form onSubmit={submit} className="form-stack"><label className="field"><span>Code appareil</span><input value={deviceCode} onChange={(event) => setDeviceCode(event.target.value)} placeholder="Ex. ESP32-POSTE-01" pattern="[A-Za-z0-9._-]{1,100}" required maxLength={100} /><small>Utilisé dans gras/devices/{'{deviceCode}'}/commands.</small></label>
      <label className="field"><span>Poste associé</span><select value={posteId} onChange={(event) => setPosteId(event.target.value)} required><option value="">Choisir un poste</option>{postes.map((poste) => <option key={poste.id} value={poste.id}>{poste.nom || poste.code} · {poste.code}</option>)}</select></label>
      <label className="field"><span>Identifiant client MQTT <i>Facultatif</i></span><input value={mqttClientId} onChange={(event) => setMqttClientId(event.target.value)} placeholder="Ex. esp32-poste-01" maxLength={150} /></label>
      {device && <label className="field"><span>Statut affiché</span><select value={statut} onChange={(event) => setStatut(event.target.value)}><option value="OFFLINE">Hors ligne</option><option value="ONLINE">En ligne</option><option value="ERREUR">Erreur</option></select><small>Le statut sera ensuite actualisé par les messages de l’appareil.</small></label>}
      <div className="modal-actions"><button className="button button-secondary" type="button" onClick={onClose}>Annuler</button><button className="button button-primary" type="submit" disabled={!postes.length}><Icon name="check" size={16} />{device ? 'Enregistrer' : 'Ajouter l’appareil'}</button></div>
    </Form>
  </Modal>;
}
