# ScrollEd design system: "Ink & Signal"

Warm paper and ink, one confident accent. The accent is **Signal** vermilion, the colour of *stop*,
because pausing the feed is the product. Moss marks earned time, ochre marks points. Typography does the
heavy lifting instead of gradients.

## Colour

| Token | Light | Dark | Use |
| --- | --- | --- | --- |
| background / surface | `#F3EFE6` paper | `#12110E` night | Screen background |
| surfaceContainer | `#FBF8F2` | `#1C1A16` | Cards (with 1dp `outlineVariant` hairline, no shadow) |
| onBackground | `#1A1814` ink | `#EDE7DC` chalk | Primary text |
| onSurfaceVariant | `#6B655A` | `#A59E90` | Secondary text, eyebrows |
| primary (Signal) | `#D13F25` | `#FF6B4E` | Primary actions, stop/pause states |
| secondary (Moss) | `#2F6E50` | `#86C7A3` | Unlocked / passed |
| tertiary (Ochre) | `#A8701A` | `#E5B45E` | Points, highlights |
| inverseSurface | ink | chalk | Home hero block |

Study Reels use five dark moods (ember, moss, slate, ochre, plum): ink fading into one muted hue.

## Type

- **Fraunces** (serif, SemiBold/Medium): display, headlines, big numbers, countdown (tabular figures).
- **Figtree** (sans, 400–700): everything else.
- Eyebrows are small caps (`labelSmall`, +0.8 tracking) above headings, replacing icon-heavy headers.
- Both fonts are SIL Open Font License, see `/licenses`.

## Shape & surface

Radii 6 / 10 / 14 / 20 / 28dp. Buttons 14dp radius, 54dp tall, no elevation. Cards are flat raised paper
with a hairline. Icons come from one outlined family, sitting in a hairline circle rather than a tinted blob.

## Voice

Short, warm, a little dry. Headlines end with a full stop ("Reels can wait.", "Time well earned.",
"So close."). Never shaming.
