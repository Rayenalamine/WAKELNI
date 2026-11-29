import { FormControl, MenuItem, Select, type SelectChangeEvent } from '@mui/material';
import { useTranslation } from 'react-i18next';
import { useAuth } from '../contexts/AuthContext';
import { SUPPORTED_LANGUAGES, type AppLanguage } from '../i18n';
import { updateUserLanguage } from '../services/userService';

/**
 * Language selector (English / French / Arabic with RTL) persisted in localStorage
 * and synced to users/{uid}.language when signed in.
 */
export function LanguageSwitcher() {
  const { i18n, t } = useTranslation();
  const { user } = useAuth();

  const currentLang = (SUPPORTED_LANGUAGES.some((l) => l.code === i18n.language)
    ? i18n.language
    : 'en') as AppLanguage;

  const handleChange = async (event: SelectChangeEvent<AppLanguage>) => {
    const nextLang = event.target.value as AppLanguage;
    await i18n.changeLanguage(nextLang);
    if (user?.uid) {
      await updateUserLanguage(user.uid, nextLang).catch(() => undefined);
    }
  };

  return (
    <FormControl size="small" sx={{ minWidth: 112 }}>
      <Select
        aria-label={t('common.language')}
        value={currentLang}
        onChange={handleChange}
        sx={{ minHeight: 44 }}
      >
        {SUPPORTED_LANGUAGES.map((lang) => (
          <MenuItem key={lang.code} value={lang.code}>
            {lang.label}
          </MenuItem>
        ))}
      </Select>
    </FormControl>
  );
}

