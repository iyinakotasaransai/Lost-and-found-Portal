import { COUNTRY_CODES } from '../data/countryCodes';
import { sanitizePhoneDigits } from '../utils/validation';

export default function PhoneInputGroup({
  countryIso,
  phoneDigits,
  onCountryChange,
  onDigitsChange,
  required = true,
  placeholder = '10-digit mobile number',
  ariaLabelPrefix = 'Phone',
}) {
  return (
    <div className="phone-input-group">
      <select
        className="form-select phone-code-select"
        aria-label={`${ariaLabelPrefix} country code`}
        value={countryIso}
        onChange={(e) => onCountryChange(e.target.value)}
      >
        {COUNTRY_CODES.map((country) => (
          <option key={country.iso} value={country.iso}>
            {country.name} ({country.code})
          </option>
        ))}
      </select>

      <input
        type="tel"
        inputMode="numeric"
        pattern="[0-9]{10}"
        maxLength={10}
        required={required}
        aria-label={`${ariaLabelPrefix} 10-digit number`}
        className="form-input phone-digits-input"
        placeholder={placeholder}
        value={phoneDigits}
        onChange={(e) => onDigitsChange(sanitizePhoneDigits(e.target.value))}
      />
    </div>
  );
}
