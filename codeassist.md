# One UI Core Design Plan & Implementation Specs

## 1. Visual Hierarchy (The 60:40 Rule)
- **Top 60% (Viewing Area):** Dedicated entirely to visual comfort and high-glance reachability. Features massive text padding and minimalist branding headers so users can read layout states without looking down.
- **Bottom 40% (Interaction Area):** Re-arranges all interactive inputs, checkboxes, toggles, and buttons within absolute thumb reach to eliminate finger straining on modern long display panels.

## 2. Component Design Tokens
- **Cards/Containers:** Group identical item rows inside single, isolated blocks with consistent corner framing instead of running infinite text lines edge-to-edge.
- **Controls:** Replace raw Android checkboxes or old platform buttons with modern, rounded thumb switches (`Switch`) or capsule-shaped call-to-action blocks.
- **Color Blocks:** Pure black surfaces combined with slightly lighter muted gray blocks to represent deep material layer separation during nocturnal dark mode configurations.

## 3. Eliminating Legacy Android Elements
- Complete deprecation of the standard context Action Bar menu system.
- Structural elimination of small, cramped label headers directly overlapping plain text boxes inside input dialogue cards.