/**
 * Reglas de contraseña, para mostrar qué falta mientras se escribe.
 * Es una copia de PasswordPolicy.java del backend, que es quien decide de verdad: si cambias una regla, cambia las dos.
 * Las cuentas del panel (Administrador y Super administrador) tienen reglas más estrictas que las clientas.
 */

export interface PasswordCheck {
  label: string;
  ok: boolean;
}

const MIN_PANEL = 12;
const MIN_CUSTOMER = 8;

const COMMON = new Set([
  '12345678', '123456789', '1234567890', '0123456789', '987654321', '11111111', '00000000',
  'password', 'password1', 'contrasena', 'contraseña', 'qwertyui', 'qwerty123', 'abc12345',
  'iloveyou', 'admin123', 'lacuevita', 'lacuevita1', 'lacuevita123',
]);

const BANNED_PARTS = ['password', 'contrasena', 'contraseña', 'qwerty', 'admin', 'lacuevita', 'cuevita', '123456', 'abcdef'];

const SYMBOLS = '!#$%&*+-=?@_';
const LOWER = 'abcdefghjkmnpqrstuvwxyz';
const UPPER = 'ABCDEFGHJKMNPQRSTUVWXYZ';
const DIGITS = '23456789';

function localPart(email: string): string {
  const at = email.indexOf('@');
  return (at < 0 ? email : email.slice(0, at)).trim().toLowerCase();
}

const isUpper = (c: string) => c !== c.toLowerCase() && c === c.toUpperCase();
const isLower = (c: string) => c !== c.toUpperCase() && c === c.toLowerCase();
const isDigit = (c: string) => c >= '0' && c <= '9';

/** Cada requisito con si ya se cumple o no (para mostrar una lista con marcas). */
export function passwordChecks(password: string, email: string, panel: boolean): PasswordCheck[] {
  const chars = Array.from(password);
  const lower = password.toLowerCase();
  const local = localPart(email);
  const checks: PasswordCheck[] = [
    { label: `Al menos ${panel ? MIN_PANEL : MIN_CUSTOMER} caracteres`, ok: chars.length >= (panel ? MIN_PANEL : MIN_CUSTOMER) },
  ];
  if (panel) {
    checks.push(
      { label: 'Una letra mayúscula', ok: chars.some(isUpper) },
      { label: 'Una letra minúscula', ok: chars.some(isLower) },
      { label: 'Un número', ok: chars.some(isDigit) },
      { label: 'Un símbolo (por ejemplo ! # $ %)', ok: chars.some((c) => !/[\p{L}\p{N}]/u.test(c)) },
      { label: 'Sin palabras fáciles como «password», «admin» o «lacuevita»', ok: !BANNED_PARTS.some((p) => lower.includes(p)) },
    );
  } else {
    checks.push({ label: 'No solo números', ok: chars.length === 0 || !chars.every(isDigit) });
  }
  checks.push(
    { label: 'No es una contraseña común', ok: !COMMON.has(lower) },
    { label: 'No incluye tu correo', ok: local.length < 4 || !lower.includes(local) },
  );
  return checks;
}

export function isPasswordValid(password: string, email: string, panel: boolean): boolean {
  if (!password) {
    return false;
  }
  const repeated = password.length > 1 && new Set(Array.from(password)).size === 1;
  return !repeated && passwordChecks(password, email, panel).every((c) => c.ok);
}

/** Una contraseña aleatoria que cumple todas las reglas del panel (con símbolos, sin letras que se confunden). */
export function generatePassword(length = 16): string {
  const pools = [LOWER, UPPER, DIGITS, SYMBOLS];
  const all = pools.join('');
  const pick = (pool: string) => pool[crypto.getRandomValues(new Uint32Array(1))[0] % pool.length];

  for (let attempt = 0; attempt < 20; attempt++) {
    const out = pools.map(pick);
    while (out.length < length) {
      out.push(pick(all));
    }
    // mezcla Fisher-Yates con aleatoriedad criptográfica
    for (let i = out.length - 1; i > 0; i--) {
      const j = crypto.getRandomValues(new Uint32Array(1))[0] % (i + 1);
      [out[i], out[j]] = [out[j], out[i]];
    }
    const candidate = out.join('');
    if (isPasswordValid(candidate, '', true)) {
      return candidate;
    }
  }
  return Array.from({ length }, () => pick(all)).join('');
}
