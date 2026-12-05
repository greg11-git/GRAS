type StoredPin = { version: 1; salt: string; verifier: string };

const iterations = 210_000;
const encoder = new TextEncoder();

function key(userId: number) { return `gras.localPin.${userId}`; }

function encode(bytes: Uint8Array): string {
  return Array.from(bytes, value => value.toString(16).padStart(2, '0')).join('');
}

function decode(value: string): Uint8Array {
  if (!/^(?:[0-9a-f]{2})+$/.test(value)) throw new Error('Code local invalide.');
  return new Uint8Array(value.match(/.{2}/g)!.map(part => Number.parseInt(part, 16)));
}

async function derive(pin: string, salt: Uint8Array): Promise<string> {
  const material = await crypto.subtle.importKey('raw', encoder.encode(pin), 'PBKDF2', false, ['deriveBits']);
  const bits = await crypto.subtle.deriveBits({ name: 'PBKDF2', hash: 'SHA-256', salt: salt as BufferSource, iterations }, material, 256);
  return encode(new Uint8Array(bits));
}

export function hasLocalPin(userId: number): boolean {
  return localStorage.getItem(key(userId)) !== null;
}

export async function setLocalPin(userId: number, pin: string): Promise<void> {
  if (!/^\d{6}$/.test(pin)) throw new Error('Saisissez un code de 6 chiffres.');
  const salt = crypto.getRandomValues(new Uint8Array(16));
  const verifier = await derive(pin, salt);
  localStorage.setItem(key(userId), JSON.stringify({ version: 1, salt: encode(salt), verifier } satisfies StoredPin));
}

export async function verifyLocalPin(userId: number, pin: string): Promise<boolean> {
  try {
    const stored = JSON.parse(localStorage.getItem(key(userId)) || '') as StoredPin;
    if (stored.version !== 1 || !/^\d{6}$/.test(pin)) return false;
    const verifier = await derive(pin, decode(stored.salt));
    return verifier === stored.verifier;
  } catch { return false; }
}

export function removeLocalPin(userId: number): void {
  localStorage.removeItem(key(userId));
}
