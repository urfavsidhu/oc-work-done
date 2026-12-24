# Dashboard Design System

## Visual direction

The Dashboard V2 uses a premium monochrome identity: white and soft-gray surfaces, near-black text, restrained borders, rounded cards, generous whitespace, and black primary actions. Semantic warning and error colors remain available to real processing states. Uploaded photographs and generated previews are not filtered or recolored by the theme.

## Tokens

Tokens are centralized in `frontend/src/styles.css` under `:root`.

| Token | Value | Use |
| --- | --- | --- |
| Main background | `#FFFFFF` | Page surface |
| Secondary background | `#F7F7F7` | Hero and benefit surfaces |
| Primary text | `#111111` | Headings and primary actions |
| Secondary text | `#737373` | Supporting copy |
| Muted text | `#A3A3A3` | De-emphasized detail |
| Border | `#E5E5E5` | Card and section boundaries |
| Icon background | `#F2F2F2` | Monochromatic icon circles |
| Featured card | `#111111` | Highlighted service cards |

Typography uses the local system sans-serif stack with Inter/Geist/Manrope preferred when already installed. No remote font request is added. Heading sizes use responsive `clamp()` values. Cards use roughly 16–20 px corner radii; pill actions use full rounding. Focus rings are visible, and reduced-motion preferences disable decorative movement.

## Reusable presentation

- `AppLayout` provides horizontal navigation, responsive menu, connection indicator, and footer.
- `ToolIcon` renders local monochrome SVG icons in consistent circular containers.
- `ToolCard` displays the service name, description, category, availability, and a route only when one is registered.
- Hero, search, category, featured, steps, and benefits sections are independent components under the dashboard feature.

Keep spacing, borders, focus treatment, and status labels consistent. Avoid invented metrics, release dates, gradients, and decorative content that suggests processing is happening.
