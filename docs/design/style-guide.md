# SIGL style guide

Shared visual references for the SIGL platform: colour palette, light and dark schemes, and usage
rules. Mock-ups and the React client must use these values and nothing else.

**Source of truth**: `frontend/src/theme/theme.ts` (MUI theme). This page documents it for
everyone who does not read TypeScript. If a value differs between this page and `theme.ts`,
`theme.ts` wins and this page must be fixed in the same pull request.

## Principles

- **One meaning, one hue.** No two meanings share a colour: primary indigo, secondary teal,
  info blue, success green, warning amber, error red, and three distinct hues for visibility
  levels (slate, violet, magenta). A "Confidential" badge must never read as an error.
- **Colour is never the only signal.** Every visibility badge and every status carries an icon
  and a text label as well as its colour (WCAG 1.4.1).
- **Contrast: WCAG 2.1 AA in both schemes** for text pairs, status colours, calendar accents
  and control borders: at least 4.5:1 for text and 3:1 for non-text indicators (calendar accent
  bars, borders that identify a control, WCAG 1.4.11). `npm run check:contrast` (in `frontend/`)
  fails if any of these pairs drops below its threshold.
  Disabled text and controls (`text.disabled`) and decorative dividers (`divider`) are exempt
  and fall below these ratios.
- **Light and dark schemes** are both mandatory: every mock-up and screen must work in both.

## Main and status colours

`light` and `dark` are the hover / pressed variants; `contrastText` is the text colour on `main`.

| Role | Light `main` | Light `light` / `dark` | Light `contrastText` | Dark `main` | Dark `light` / `dark` | Dark `contrastText` |
|---|---|---|---|---|---|---|
| `primary` | `#3046A5` | `#5B70CC` / `#223380` | `#FFFFFF` | `#9DB0FF` | `#C3CEFF` / `#7C92F0` | `#0E1A4D` |
| `secondary` | `#0B6E66` | `#2E948B` / `#084F49` | `#FFFFFF` | `#5CD1C4` | `#A2E5DC` / `#3DB5A8` | `#00302C` |
| `success` | `#1E7B3C` | `#3F9A5B` / `#14572A` | `#FFFFFF` | `#6FD08A` | `#A5E6B6` / `#4DB56B` | `#06310F` |
| `warning` | `#9A5B00` | `#C07A12` / `#6E4100` | `#FFFFFF` | `#F2B544` | `#F8D48B` / `#D99A26` | `#3A2500` |
| `error` | `#C0282D` | `#D9534F` / `#8E1B20` | `#FFFFFF` | `#FF8A85` | `#FFB6B2` / `#F0696A` | `#4A0A0C` |
| `info` | `#0B6AA8` | `#3A8FCB` / `#084C7A` | `#FFFFFF` | `#6CC0F5` | `#A6DAFA` / `#4AA6E0` | `#04293F` |

## Neutrals

| Token | Light | Dark |
|---|---|---|
| `background.default` | `#F5F6F9` | `#10141C` |
| `background.paper` | `#FFFFFF` | `#181D28` |
| `text.primary` | `#1A2130` | `#E8EBF2` |
| `text.secondary` | `#525C6E` | `#A7B0C0` |
| `text.disabled` | `#9BA4B4` | `#6F7A8E` |
| `divider` | `#DDE1E9` | `#2E3646` |
| `controlBorder` | `#7A8496` | `#6F7A8E` |

Grey scale (shared by both schemes, slightly blue to sit well next to the indigo primary):

| 50 | 100 | 200 | 300 | 400 | 500 | 600 | 700 | 800 | 900 |
|---|---|---|---|---|---|---|---|---|---|
| `#F5F6F9` | `#ECEEF3` | `#DDE1E9` | `#C5CBD6` | `#9BA4B4` | `#7A8496` | `#525C6E` | `#3B4454` | `#262D3A` | `#1A2130` |

## Alerts and banners

Soft background with dark text in light mode, dark background with light text in dark mode.

| Severity | Light text / background | Dark text / background |
|---|---|---|
| `success` | `#14572A` / `#E3F4E8` | `#A5E6B6` / `#15301E` |
| `warning` | `#6E4100` / `#FDF0D5` | `#F8D48B` / `#33270F` |
| `error` | `#8E1B20` / `#FCE8E8` | `#FFB6B2` / `#3A1A1B` |
| `info` | `#084C7A` / `#E1F0FA` | `#A6DAFA` / `#112B3D` |

## Visibility levels

Values of the `VisibilityLevel` enumeration from the specification glossary.

- **Solid** (`main` + `contrastText`): strong badge, e.g. on a project header.
- **Soft** (`container` + `onContainer`): chip or banner background.

| Level (enum) | Token | Light `main` / `contrastText` | Light `container` / `onContainer` | Dark `main` / `contrastText` | Dark `container` / `onContainer` |
|---|---|---|---|---|---|
| `INTERNAL_PUBLIC` | `visibility.internalPublic` | `#44607A` / `#FFFFFF` | `#E6EDF3` / `#2F4558` | `#9FB8CF` / `#14232F` | `#1E2B37` / `#C3D5E4` |
| `RESTRICTED` | `visibility.restricted` | `#6B3FB8` / `#FFFFFF` | `#EFE8FA` / `#4B2A86` | `#C1A3F7` / `#2A1458` | `#2A2044` / `#D8C6FA` |
| `CONFIDENTIAL` | `visibility.confidential` | `#A81B62` / `#FFFFFF` | `#FBE6F0` / `#7A1146` | `#F58BBE` / `#4D0A2B` | `#3D1529` / `#F9B7D6` |

## Calendar events

`accent` is the left bar or dot of an event; `container` / `onContainer` is the event body.
The colours follow user story C06: blue for school classes, red-orange for exams, grey for
company periods.

| Event kind (enum) | Token | Light `accent` | Light `container` / `onContainer` | Dark `accent` | Dark `container` / `onContainer` |
|---|---|---|---|---|---|
| `CLASS` | `calendar.class` | `#1769C2` | `#DCEBFA` / `#0B4F8A` | `#5AA2EE` | `#12304F` / `#A9D0FA` |
| `EXAM` | `calendar.exam` | `#C2410C` | `#FDE5DC` / `#8A2A0B` | `#F27A45` | `#47200F` / `#FFC0A6` |
| `COMPANY_PERIOD` | `calendar.companyPeriod` | `#7A8496` | `#E6E9EF` / `#3B4454` | `#8894A8` | `#2A3140` / `#CBD2DE` |
| `UNAVAILABILITY` | `calendar.unavailability` | `#8D6B3A` | `#F3E9DA` / `#5A3E1B` | `#C29A5E` | `#3A2D18` / `#E6CFA8` |
| `MEETING` | `calendar.meeting` | `#3046A5` | `#E4E8F8` / `#223380` | `#9DB0FF` | `#1E2A5C` / `#C3CEFF` |
| `MILESTONE` | `calendar.milestone` | `#0B6E66` | `#DDF2EF` / `#084F49` | `#5CD1C4` | `#0F3632` / `#A2E5DC` |

## Control borders

A border that shows where a control is must reach 3:1 against `background.default` and
`background.paper` (WCAG 1.4.11). MUI's defaults are lighter, so the theme overrides them:

- **Outlined inputs** (`TextField`, `Select`, `Autocomplete` in the outlined variant): the
  resting border uses `controlBorder`. Hover (`text.primary`), focus (2 px, `primary.main`),
  error (`error.main`) and disabled keep MUI's colours.
- **Outlined buttons**: the border uses the full button colour (`currentColor`, i.e. the label
  colour) instead of MUI's 50 % opacity.
- **Checkboxes and radio buttons**: the unchecked icon is drawn in `text.secondary`, which
  already reaches 4.5:1; nothing to override.

Never use `divider` for the border of a control: it is decorative and stays below 3:1.

Not covered yet: `ToggleButton`, `ButtonGroup` and the outlined `Chip` draw their border from
`divider`, and the unchecked `Switch` track is also light. Do not rely on these as the only
visible boundary of a control until a token and a check cover them.

## Shape and typography

- **Corner radius**: 8 px (`shape.borderRadius`).
- **Font**: Roboto, MUI's default font stack (the theme does not override typography). MUI does
  not ship the font files: the client self-hosts them with `@fontsource/roboto` (weights 300,
  400, 500 and 700, imported in `src/main.tsx`).

## Using the theme in code

- `src/main.tsx` already wraps the application in MUI's `ThemeProvider` with the exported
  `theme` and `defaultMode="system"` (follows the operating system's light or dark setting).
- The theme uses **CSS variables** (prefix `--sigl-`, scheme selected through a `data-*`
  attribute on the root element). Read colours through `theme.vars.palette.*`, not
  `theme.palette.*`, so that switching between light and dark needs no re-render.
- Map business enumerations to tokens with `VISIBILITY_PALETTE_KEY` and
  `CALENDAR_PALETTE_KEY`, exported by `theme.ts`, rather than hard-coding the mapping.
- Never write a hex value in a component: add or change a token in `theme.ts`, then run
  `npm run check:contrast`.

## Changing a colour

1. Change the value in `frontend/src/theme/theme.ts`.
2. Run `npm run check:contrast` in `frontend/` and make sure it reports `0 failure(s)`.
3. Update the matching table on this page in the same pull request.
