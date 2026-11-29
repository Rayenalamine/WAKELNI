import i18n from 'i18next';
import { initReactI18next } from 'react-i18next';
import ar from './locales/ar.json';
import en from './locales/en.json';
import fr from './locales/fr.json';

export type AppLanguage = 'en' | 'fr' | 'ar';

export const LANGUAGE_STORAGE_KEY = 'wakelni-language';

export const SUPPORTED_LANGUAGES: { code: AppLanguage; label: string; dir: 'ltr' | 'rtl' }[] = [
  { code: 'en', label: 'English', dir: 'ltr' },
  { code: 'fr', label: 'Français', dir: 'ltr' },
  { code: 'ar', label: 'العربية', dir: 'rtl' },
];

function getInitialLanguage(): AppLanguage {
  const saved = typeof window !== 'undefined' ? localStorage.getItem(LANGUAGE_STORAGE_KEY) : null;
  if (saved === 'en' || saved === 'fr' || saved === 'ar') {
    return saved;
  }
  return 'en';
}

export function isRtlLanguage(lang: string): boolean {
  return lang === 'ar';
}

export function applyDocumentDirection(lang: string): void {
  if (typeof document === 'undefined') return;
  const dir = isRtlLanguage(lang) ? 'rtl' : 'ltr';
  document.documentElement.dir = dir;
  document.documentElement.lang = lang;
}

const initialLang = getInitialLanguage();
applyDocumentDirection(initialLang);

void i18n.use(initReactI18next).init({
  resources: {
    en: { translation: en },
    fr: { translation: fr },
    ar: { translation: ar },
  },
  lng: initialLang,
  fallbackLng: 'en',
  interpolation: {
    escapeValue: false,
  },
});

i18n.on('languageChanged', (lng) => {
  if (typeof window !== 'undefined') {
    localStorage.setItem(LANGUAGE_STORAGE_KEY, lng);
  }
  applyDocumentDirection(lng);
});

export default i18n;

