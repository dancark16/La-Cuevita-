import { generatePassword, isPasswordValid, passwordChecks } from './password-policy';

const EMAIL = 'persona@lacuevita.test';

describe('Política de contraseñas', () => {
  describe('cuentas del panel', () => {
    it('acepta una contraseña larga y mezclada', () => {
      expect(isPasswordValid('Rosa-Azul#2026!', EMAIL, true)).toBeTrue();
      expect(isPasswordValid('vK9$mQ2#xLp7wR', EMAIL, true)).toBeTrue();
    });

    it('rechaza lo corto, lo sin mezcla y lo obvio', () => {
      const weak = [
        'Aa1!aaaa', // corta
        'abcdefghijkl', // solo minúsculas
        'ABCDEFGHIJKL1!', // sin minúscula
        'abcdefghijkl1!', // sin mayúscula
        'Abcdefghijkl!', // sin número
        'Abcdefghijkl1', // sin símbolo
        'Password123!xyz', // palabra fácil
        'LaCuevita#2026Ok', // nombre de la tienda
        'Persona#Segura2026', // incluye su correo
      ];
      for (const password of weak) {
        expect(isPasswordValid(password, EMAIL, true)).withContext(password).toBeFalse();
      }
    });

    it('marca qué requisito falta', () => {
      const checks = passwordChecks('abc', EMAIL, true);
      expect(checks.find((c) => c.label.includes('12 caracteres'))?.ok).toBeFalse();
      expect(checks.find((c) => c.label.includes('mayúscula'))?.ok).toBeFalse();
      expect(checks.find((c) => c.label.includes('minúscula'))?.ok).toBeTrue();
    });
  });

  describe('clientas', () => {
    it('piden menos pero no aceptan lo obvio', () => {
      expect(isPasswordValid('ClientaPrueba123', EMAIL, false)).toBeTrue();
      expect(isPasswordValid('mi casita azul', EMAIL, false)).toBeTrue();
      for (const password of ['abc123', '12345678', 'password', 'aaaaaaaaaa', 'persona2026']) {
        expect(isPasswordValid(password, EMAIL, false)).withContext(password).toBeFalse();
      }
    });
  });

  describe('generador', () => {
    it('siempre crea contraseñas que cumplen las reglas del panel', () => {
      for (let i = 0; i < 200; i++) {
        const password = generatePassword();
        expect(password.length).toBe(16);
        expect(isPasswordValid(password, EMAIL, true)).withContext(password).toBeTrue();
      }
    });

    it('no repite contraseñas', () => {
      const set = new Set(Array.from({ length: 50 }, () => generatePassword()));
      expect(set.size).toBe(50);
    });
  });
});
