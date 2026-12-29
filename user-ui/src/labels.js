// Turns codes from the API into readable words: HAIR_FALL -> "Hair fall", PREFER_NOT_TO_SAY -> "Prefer not to say"
const SPECIAL = { XS: 'XS', S: 'S', M: 'M', L: 'L', XL: 'XL', XXL: 'XXL', INR: '₹ INR', USD: '$ USD' }

export function label(code) {
  if (code == null) return ''
  if (SPECIAL[code]) return SPECIAL[code]
  const words = String(code).toLowerCase().replace(/_/g, ' ')
  return words.charAt(0).toUpperCase() + words.slice(1)
}

export const LANGUAGES = [
  { code: 'en', name: 'English' }, { code: 'hi', name: 'हिन्दी (Hindi)' }, { code: 'te', name: 'తెలుగు (Telugu)' },
  { code: 'ta', name: 'தமிழ் (Tamil)' }, { code: 'kn', name: 'ಕನ್ನಡ (Kannada)' },
]

export const CATEGORIES = ['MEN_FASHION', 'WOMEN_FASHION', 'KIDS', 'BEAUTY', 'ELECTRONICS', 'HOME', 'SPORTS', 'BOOKS']

export const GENDERS = ['MALE', 'FEMALE', 'OTHER', 'PREFER_NOT_TO_SAY']
