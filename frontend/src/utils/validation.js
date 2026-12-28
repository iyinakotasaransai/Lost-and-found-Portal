export const FULL_NAME_PATTERN = /^[A-Za-z]+(?: [A-Za-z]+)*$/;
export const ROLL_NUMBER_PATTERN = /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)[A-Za-z0-9]+$/;
export const COM_EMAIL_PATTERN = /^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.com$/i;
export const TEN_DIGIT_PHONE_PATTERN = /^\d{10}$/;

export function sanitizeFullName(value) {
  return (value || '').replace(/[^A-Za-z ]/g, '');
}

export function isValidFullName(value) {
  return FULL_NAME_PATTERN.test((value || '').trim());
}

export function sanitizeRollNumber(value) {
  return (value || '').replace(/[^A-Za-z0-9]/g, '');
}

export function isValidRollNumber(value) {
  return ROLL_NUMBER_PATTERN.test((value || '').trim());
}

export function isValidComEmail(value) {
  return COM_EMAIL_PATTERN.test((value || '').trim());
}

export function sanitizePhoneDigits(value) {
  return (value || '').replace(/\D/g, '').slice(0, 10);
}

export function isValidPhoneDigits(value) {
  return TEN_DIGIT_PHONE_PATTERN.test(value || '');
}

export function formatPhoneNumber(dialCode, digits) {
  return `${dialCode} ${digits}`;
}
