import { createTheme, type Theme } from '@mui/material';
import tokens from '../../../design/tokens.json';
import type { OrderStatus } from '../types/models';

export type ThemeMode = 'light' | 'dark';

export const designTokens = tokens;

/**
 * Returns the WCAG AA background and text colors for an OrderStatus chip.
 */
export function getOrderStatusToken(mode: ThemeMode, status: OrderStatus) {
  return tokens.orderStatus[mode][status];
}

/**
 * Generates the MUI Theme from design/tokens.json (single source of truth).
 */
export function createWakelniTheme(mode: ThemeMode, direction: 'ltr' | 'rtl' = 'ltr'): Theme {
  const c = tokens.colors[mode];
  const elev = tokens.elevation[mode];
  const t = tokens.typography;
  const r = tokens.radius;

  return createTheme({
    direction,
    palette: {
      mode,
      primary: {
        main: c.primary,
        contrastText: c.onPrimary,
      },
      secondary: {
        main: c.secondary,
        contrastText: c.onSecondary,
      },
      warning: {
        main: c.accent,
        contrastText: c.onAccent,
      },
      error: {
        main: c.error,
      },
      success: {
        main: c.success,
      },
      background: {
        default: c.background,
        paper: c.surface,
      },
      text: {
        primary: c.textPrimary,
        secondary: c.textSecondary,
      },
      divider: c.divider,
      action: {
        hover: c.surfaceVariant,
      },
    },
    spacing: tokens.spacing[0], // 4px base grid (4, 8, 12, 16, 24, 32, 48)
    shape: {
      borderRadius: r.medium,
    },
    typography: {
      fontFamily: `"${t.fontFamilyLatin}", "${t.fontFamilyArabic}", sans-serif`,
      h1: {
        fontSize: t.scale.h1.fontSize,
        fontWeight: t.scale.h1.fontWeight,
        lineHeight: t.scale.h1.lineHeight,
      },
      h2: {
        fontSize: t.scale.h2.fontSize,
        fontWeight: t.scale.h2.fontWeight,
        lineHeight: t.scale.h2.lineHeight,
      },
      h3: {
        fontSize: t.scale.h3.fontSize,
        fontWeight: t.scale.h3.fontWeight,
        lineHeight: t.scale.h3.lineHeight,
      },
      body1: {
        fontSize: t.scale.body.fontSize,
        fontWeight: t.scale.body.fontWeight,
        lineHeight: t.scale.body.lineHeight,
      },
      caption: {
        fontSize: t.scale.caption.fontSize,
        fontWeight: t.scale.caption.fontWeight,
        lineHeight: t.scale.caption.lineHeight,
      },
      button: {
        fontSize: t.scale.button.fontSize,
        fontWeight: t.scale.button.fontWeight,
        lineHeight: t.scale.button.lineHeight,
        textTransform: 'none',
      },
    },
    components: {
      MuiButton: {
        styleOverrides: {
          root: {
            minHeight: 44,
            borderRadius: r.medium,
            paddingInline: 20,
            transition: 'transform 140ms ease, background-color 140ms ease, box-shadow 140ms ease',
            '&:active': {
              transform: 'scale(0.98)',
            },
          },
        },
      },
      MuiIconButton: {
        styleOverrides: {
          root: {
            minWidth: 44,
            minHeight: 44,
          },
        },
      },
      MuiCard: {
        styleOverrides: {
          root: {
            borderRadius: r.large,
            boxShadow: elev.sm,
            border: `1px solid ${c.divider}`,
            backgroundImage: 'none',
            transition: 'box-shadow 180ms ease, transform 180ms ease',
            '&:hover': {
              boxShadow: elev.md,
            },
          },
        },
      },
      MuiPaper: {
        styleOverrides: {
          root: {
            backgroundImage: 'none',
          },
        },
      },
      MuiTextField: {
        defaultProps: {
          variant: 'outlined',
        },
      },
      MuiOutlinedInput: {
        styleOverrides: {
          root: {
            borderRadius: r.small,
          },
        },
      },
      MuiChip: {
        styleOverrides: {
          root: {
            borderRadius: r.pill,
            fontWeight: 600,
          },
        },
      },
      MuiDialog: {
        styleOverrides: {
          paper: {
            borderRadius: r.large,
            boxShadow: elev.lg,
          },
        },
      },
      MuiAppBar: {
        styleOverrides: {
          root: {
            backgroundColor: mode === 'light' ? 'rgba(255, 248, 241, 0.86)' : 'rgba(24, 21, 19, 0.86)',
            backdropFilter: 'blur(12px)',
            color: c.textPrimary,
            boxShadow: 'none',
            borderBottom: `1px solid ${c.divider}`,
          },
        },
      },
      MuiDrawer: {
        styleOverrides: {
          paper: {
            backgroundColor: c.surface,
            borderColor: c.divider,
          },
        },
      },
      MuiTableCell: {
        styleOverrides: {
          head: {
            fontWeight: 700,
            backgroundColor: c.surfaceVariant,
          },
        },
      },
    },
  });
}

